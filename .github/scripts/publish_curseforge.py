#!/usr/bin/env python3
"""Uploads the built jars to CurseForge. Needs nothing but Python 3.11 or newer.

Minecraft versions, loaders and dependencies come from stonecutter.properties.toml, the changelog is the
top section of CHANGELOG.md. Everything is checked before the first upload, so a missing jar or an unknown
version stops the release instead of leaving it half done.

Environment:
  CURSEFORGE_TOKEN        API token, from https://authors-old.curseforge.com/account/api-tokens
  CURSEFORGE_PROJECT_ID   numeric id, shown on the CurseForge project page
"""
import argparse
import json
import os
import re
import sys
import tomllib
import urllib.error
import urllib.request
import uuid
import zipfile
from dataclasses import dataclass, field
from pathlib import Path

API = "https://minecraft.curseforge.com/api"
ROOT = Path(__file__).resolve().parents[2]

LOADER_NAMES = {"forge": "Forge", "neoforge": "NeoForge", "fabric": "Fabric"}
MANIFESTS = {"forge": "META-INF/mods.toml", "neoforge": "META-INF/neoforge.mods.toml", "fabric": "fabric.mod.json"}


class PublishError(Exception):
    """Something the person running the release can fix."""


@dataclass
class Target:
    project: str
    loader: str
    jar: Path
    display_name: str
    releases: list[str]
    loaders: list[str]
    java: str
    relations: list[dict]
    version_ids: list[int] = field(default_factory=list)


# --- What to upload -------------------------------------------------------

def read_targets(properties: dict, selection: str) -> list[Target]:
    mod = properties["mod"]
    targets = {}
    for loader in LOADER_NAMES:
        for minecraft, settings in properties.get(loader, {}).items():
            project = f"{minecraft}-{loader}"
            releases = properties[minecraft]["mod"]["mc_releases"]
            version = f"{mod['version']}+{project}"
            targets[project] = Target(
                project=project,
                loader=loader,
                jar=ROOT / "versions" / project / "build" / "libs" / f"{mod['id']}-{version}.jar",
                display_name=f"{mod['name']} {mod['version']} ({LOADER_NAMES[loader]} {minecraft})",
                releases=releases,
                # NeoForge for 1.20.1 still loads Forge mods, so that one jar serves both.
                loaders=["Forge", "NeoForge"] if loader == "forge" else [LOADER_NAMES[loader]],
                java=java_for(minecraft),
                relations=relations_for(loader, settings.get("deps", {})),
            )
    if not targets:
        raise PublishError("stonecutter.properties.toml lists no targets.")

    wanted = [name.strip() for name in selection.split(",") if name.strip()]
    if not wanted:
        raise PublishError('No targets selected. Use "all" or a comma separated list.')
    if wanted == ["all"]:
        wanted = sorted(targets, key=sort_key)
    unknown = [name for name in wanted if name not in targets]
    if unknown:
        raise PublishError(f"Unknown targets: {', '.join(unknown)}. Known: {', '.join(sorted(targets, key=sort_key))}")
    return [targets[name] for name in dict.fromkeys(wanted)]


def sort_key(project: str):
    minecraft, loader = project.split("-", 1)
    return [int(part) for part in minecraft.split(".")], loader


def java_for(minecraft: str) -> str:
    version = tuple(int(part) for part in minecraft.split("."))
    if version >= (26, 1):
        return "Java 25"
    return "Java 21" if version >= (1, 20, 5) else "Java 17"


def relations_for(loader: str, dependencies: dict) -> list[dict]:
    if loader == "fabric":
        return [relation("farmers-delight-refabricated", True), relation("fabric-api", True)]
    # No Farmer's Delight in the build means that there is no release to depend on yet.
    return [relation("farmers-delight", "farmersdelight" in dependencies)]


def relation(slug: str, required: bool) -> dict:
    return {"slug": slug, "type": "requiredDependency" if required else "optionalDependency"}


def check_jars(targets: list[Target]) -> None:
    problems = []
    for target in targets:
        if not target.jar.is_file():
            problems.append(f"{target.project}: {target.jar.relative_to(ROOT)} does not exist. Run ./gradlew build first.")
            continue
        try:
            with zipfile.ZipFile(target.jar) as jar:
                if MANIFESTS[target.loader] not in jar.namelist():
                    problems.append(f"{target.project}: {target.jar.name} has no {MANIFESTS[target.loader]}.")
        except zipfile.BadZipFile:
            problems.append(f"{target.project}: {target.jar.name} is not a valid jar.")
    if problems:
        raise PublishError("\n".join(problems))


def read_changelog(version: str) -> str:
    """The newest section of CHANGELOG.md, without its heading."""
    text = (ROOT / "CHANGELOG.md").read_text(encoding="utf-8")
    sections = re.split(r"^## +(.+)$", text, flags=re.MULTILINE)
    if len(sections) < 3 or not sections[2].strip():
        raise PublishError("CHANGELOG.md has no section to publish.")
    heading = sections[1].strip()
    if version not in re.split(r"[\s\[\]()]+", heading):
        raise PublishError(f'The top section of CHANGELOG.md is "{heading}", but the mod version is {version}.')
    return sections[2].strip()


# --- CurseForge -----------------------------------------------------------

class CurseForge:
    def __init__(self, token: str):
        self.token = token

    def request(self, path: str, body: bytes | None = None, content_type: str | None = None):
        headers = {"X-Api-Token": self.token, "Accept": "application/json", "User-Agent": "curseforge-upload-script/1.0"}
        if content_type:
            headers["Content-Type"] = content_type
        request = urllib.request.Request(API + path, data=body, headers=headers)
        try:
            with urllib.request.urlopen(request, timeout=300) as response:
                return json.load(response)
        except urllib.error.HTTPError as error:
            answer = error.read(2000).decode("utf-8", "replace")
            hint = " Check CURSEFORGE_TOKEN." if error.code in (401, 403) else ""
            raise PublishError(f"CurseForge answered {error.code} to {path}.{hint}\n{answer}") from None
        except urllib.error.URLError as error:
            raise PublishError(f"Could not reach CurseForge: {error.reason}") from None

    def upload(self, project_id: str, target: Target, metadata: dict) -> int:
        boundary = uuid.uuid4().hex
        body = b"".join([
            f'--{boundary}\r\nContent-Disposition: form-data; name="metadata"\r\n'
            "Content-Type: application/json; charset=utf-8\r\n\r\n".encode(),
            json.dumps(metadata).encode(),
            f'\r\n--{boundary}\r\nContent-Disposition: form-data; name="file"; filename="{target.jar.name}"\r\n'
            "Content-Type: application/java-archive\r\n\r\n".encode(),
            target.jar.read_bytes(),
            f"\r\n--{boundary}--\r\n".encode(),
        ])
        return self.request(f"/projects/{project_id}/upload-file", body, f"multipart/form-data; boundary={boundary}")["id"]


def resolve_versions(api: CurseForge, targets: list[Target]) -> None:
    """Turns names into CurseForge ids.

    The same name can exist several times: "1.21.1" is also listed for add-ons and server plugins. Only the
    entry whose version type belongs to mods is accepted.
    """
    type_slugs = {entry["id"]: entry["slug"] for entry in api.request("/game/version-types")}
    ids = {}
    for entry in api.request("/game/versions"):
        slug = type_slugs.get(entry["gameVersionTypeID"], "")
        ids[slug, entry["name"]] = entry["id"]

    problems = []
    for target in targets:
        names = [(minecraft_type(release), release) for release in target.releases]
        names += [("modloader", loader) for loader in target.loaders]
        names += [("java", target.java), ("environment", "Client"), ("environment", "Server")]
        missing = [name for kind, name in names if (kind, name) not in ids]
        if missing:
            problems.append(f"{target.project}: CurseForge does not know {', '.join(missing)} yet. "
                            "Wait until it is added, or leave this target out.")
        target.version_ids = [ids[name] for name in names if name in ids]
    if problems:
        raise PublishError("\n".join(problems))


def minecraft_type(release: str) -> str:
    return "minecraft-" + "-".join(release.split(".")[:2])


# --- Running it -----------------------------------------------------------

def setting(name: str, hint: str) -> str:
    value = os.environ.get(name, "").strip()
    if not value:
        raise PublishError(f"{name} is not set. {hint}")
    return value


def summarize(lines: list[str]) -> None:
    print("\n".join(lines))
    summary = os.environ.get("GITHUB_STEP_SUMMARY")
    if summary:
        with open(summary, "a", encoding="utf-8") as file:
            file.write("\n".join(lines) + "\n")


def main() -> None:
    parser = argparse.ArgumentParser(description="Upload the built jars to CurseForge.")
    parser.add_argument("--targets", default="all", help='"all" or a comma separated list such as 1.21.1-neoforge,26.4-fabric')
    parser.add_argument("--release-type", default="release", choices=["release", "beta", "alpha"])
    parser.add_argument("--publish", action="store_true", help="really upload; without it, nothing is sent")
    parser.add_argument("--preflight", action="store_true", help="check settings and versions before the jars are built")
    args = parser.parse_args()

    token = setting("CURSEFORGE_TOKEN", "Add it as a repository secret.")
    project_id = setting("CURSEFORGE_PROJECT_ID", "Add it as a repository variable.")
    if not project_id.isascii() or not project_id.isdigit():
        raise PublishError("CURSEFORGE_PROJECT_ID must be the numeric project id, not the name from the URL.")

    properties = tomllib.loads((ROOT / "stonecutter.properties.toml").read_text(encoding="utf-8"))
    changelog = read_changelog(properties["mod"]["version"])
    targets = read_targets(properties, args.targets)
    api = CurseForge(token)
    resolve_versions(api, targets)
    if args.preflight:
        print(f"Ready to build {len(targets)} targets: {', '.join(target.project for target in targets)}")
        return
    check_jars(targets)

    lines = ["| File | Minecraft | Loaders | Dependencies | Result |", "|---|---|---|---|---|"]
    try:
        for target in targets:
            result = "dry run, not uploaded"
            if args.publish:
                file_id = api.upload(project_id, target, {
                    "changelog": changelog,
                    "changelogType": "markdown",
                    "displayName": target.display_name,
                    "gameVersions": target.version_ids,
                    "releaseType": args.release_type,
                    "relations": {"projects": target.relations},
                })
                result = f"uploaded as file {file_id}"
            dependencies = ", ".join(f"{entry['slug']} ({entry['type'].removesuffix('Dependency')})" for entry in target.relations)
            lines.append(f"| {target.jar.name} | {', '.join(target.releases)} | {', '.join(target.loaders)}, {target.java} "
                         f"| {dependencies} | {result} |")
    finally:
        # After a failure this still shows which files are already on CurseForge.
        summarize(lines)
    if not args.publish:
        print(f"\nDry run as {args.release_type}. Changelog:\n\n{changelog}")


if __name__ == "__main__":
    try:
        main()
    except PublishError as problem:
        for line in str(problem).splitlines():
            print(f"::error::{line}" if os.environ.get("GITHUB_ACTIONS") else f"Error: {line}", file=sys.stderr)
        sys.exit(1)
