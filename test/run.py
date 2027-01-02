#!/usr/bin/env python3
"""Plays the mod on real servers and clients. See test/README.md.

Nothing in test/ ends up in a release: this script adds the test code to copies of the project in build/test.
"""
import argparse
import concurrent.futures
import glob
import os
import re
import shutil
import signal
import subprocess
import sys
import time
import tomllib
import urllib.request
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
WORK = ROOT / "build/test"
RESULTS = WORK / "results"
PACKAGE = "src/main/java/com/isensehostility/departeddelight"
# The 1.20.1 Forge jar also runs on NeoForge, so it is tested on both.
FORGE_1_20_1 = "1.20.1-47.4.32"

PROPERTIES = tomllib.loads((ROOT / "stonecutter.properties.toml").read_text())
VERSION = PROPERTIES["mod"]["version"]


def read_targets():
    """Target name -> (loader, Minecraft version it is built with), from settings.gradle.kts."""
    found = {}
    for project, minecraft, loaders in re.findall(
            r'^\s*match\("([^"]+)", "([^"]+)", (.+)\)\s*$', (ROOT / "settings.gradle.kts").read_text(), re.M):
        for loader in re.findall(r'"([^"]+)"', loaders):
            found[f"{project}-{loader}"] = (loader, minecraft)
    return found


TARGETS = read_targets()


def deps(target):
    project, loader = target.rsplit("-", 1)
    return PROPERTIES[loader][project]["deps"]


def servers(targets):
    """Server name -> target whose jar it runs."""
    found = {}
    for target in targets:
        found[target] = target
        if target == "1.20.1-forge":
            found["1.20.1-neoforge"] = target
    return found


# --- Java and downloads ---

def java_for(minecraft):
    if minecraft.startswith("1.20.1"):
        return 17
    return 21 if minecraft.startswith("1.") else 25


def java_homes():
    spots = [v for k, v in os.environ.items() if k.startswith("JAVA_HOME")]
    spots += glob.glob("/usr/lib/jvm/*") + glob.glob(str(Path.home() / ".gradle/jdks/*"))
    properties = Path.home() / ".gradle/gradle.properties"
    if properties.exists():
        for line in properties.read_text().splitlines():
            if line.startswith("org.gradle.java.installations.paths="):
                spots += line.split("=", 1)[1].split(",")
    homes = {}
    for spot in spots:
        release = Path(spot.strip()) / "release"
        if release.exists() and (release.parent / "bin/javac").exists():
            number = re.search(r'JAVA_VERSION="(\d+)', release.read_text())
            if number:
                homes.setdefault(int(number[1]), str(release.parent))
    missing = [str(n) for n in (17, 21, 25) if n not in homes]
    if missing:
        sys.exit(f"Install a JDK for Java {', '.join(missing)}: the builds and servers need 17, 21 and 25.")
    return homes


def download(url, to):
    """Keeps what is already there, and never leaves half a file behind. Some servers refuse a file for a minute or so."""
    if to.exists():
        return to
    to.parent.mkdir(parents=True, exist_ok=True)
    part = to.with_name(to.name + ".part")
    for attempt in range(6):
        try:
            request = urllib.request.Request(url.replace("+", "%2B"), headers={"User-Agent": "mod-test-script"})
            with urllib.request.urlopen(request, timeout=60) as answer, open(part, "wb") as file:
                shutil.copyfileobj(answer, file)
            part.rename(to)
            return to
        except OSError as error:
            if attempt == 5:
                raise RuntimeError(f"could not download {url}: {error}") from error
            time.sleep(10 * 2 ** attempt)


def farmers_delight(target):
    """File name and address of the version that the build uses."""
    slug, number = deps(target)["farmersdelight"].split(":")
    return f"{slug}-{number}.jar", f"https://api.modrinth.com/maven/maven/modrinth/{slug}/{number}/{slug}-{number}.jar"


# --- building ---

def copy_project(name):
    """A fresh copy of the working tree, without test/. Gradle's own files in the copy stay, so it is quick."""
    project = WORK / name
    project.mkdir(parents=True, exist_ok=True)
    shutil.rmtree(project / "src", ignore_errors=True)
    files = subprocess.run(["git", "ls-files", "-co", "--exclude-standard", "-z"], cwd=ROOT, check=True,
                           capture_output=True, text=True).stdout.split("\0")
    for file in files:
        if file and not file.startswith(("test/", "branding/", ".github/")) and (ROOT / file).is_file():
            (project / file).parent.mkdir(parents=True, exist_ok=True)
            shutil.copy2(ROOT / file, project / file)
    return project


def edit(path, old, new):
    text = path.read_text()
    if text.count(old) != 1:
        sys.exit(f"test/run.py has to be updated: expected this once in {path.relative_to(WORK)}:\n{old}")
    path.write_text(text.replace(old, new))


def gradle(project, tasks, log, env=None, timeout=5400, prefix=()):
    homes = java_homes()
    command = [*prefix, "./gradlew", *tasks, "--max-workers=2",
               "-Porg.gradle.java.installations.paths=" + ",".join(homes[n] for n in (17, 21, 25))]
    log.parent.mkdir(parents=True, exist_ok=True)
    with open(log, "w") as file:
        return wait_for(subprocess.Popen(command, cwd=project, stdin=subprocess.DEVNULL, stdout=file,
                                         stderr=subprocess.STDOUT, start_new_session=True,
                                         env={**os.environ, "CI": "true", "JAVA_HOME": homes[25], **(env or {})}), timeout)


def wait_for(process, timeout):
    """Exit code, or None after stopping a process that takes too long, with everything it started."""
    try:
        return process.wait(timeout)
    except subprocess.TimeoutExpired:
        os.killpg(process.pid, signal.SIGKILL)
        process.wait()
        return None


def built_jar(project, target):
    return project / f"versions/{target}/build/libs/departeddelight-{VERSION}+{target}.jar"


def build_server_tests(targets):
    print(f"Building {len(targets)} jars with the self-test...", flush=True)
    project = copy_project("server-project")
    shutil.copy2(ROOT / "test/server/SelfTest.java", project / PACKAGE)
    edit(project / PACKAGE / "DepartedDelight.java", "public static void init() {",
         "public static void init() {\n        SelfTest.start();")
    for target in targets:
        built_jar(project, target).unlink(missing_ok=True)
    log = RESULTS / "build-server.log"
    if gradle(project, [f":{t}:build" for t in targets], log) != 0:
        sys.exit(f"The build failed, see {log}")
    return project


# --- servers ---

def install_server(name, target, homes):
    """Installs the loader once, and again when one of its versions changed."""
    loader, minecraft = TARGETS[target]
    wanted, folder = deps(target), WORK / "servers" / name
    java = homes[java_for(minecraft)]
    if name == "1.20.1-forge":
        version = FORGE_1_20_1
        url = f"https://maven.minecraftforge.net/net/minecraftforge/forge/{version}/forge-{version}-installer.jar"
    elif loader == "forge":
        version = wanted["forge"]
        url = f"https://maven.neoforged.net/releases/net/neoforged/forge/{version}/forge-{version}-installer.jar"
    elif loader == "neoforge":
        version = wanted["neoforge"]
        url = f"https://maven.neoforged.net/releases/net/neoforged/neoforge/{version}/neoforge-{version}-installer.jar"
    else:
        version = PROPERTIES["deps"]["fabric_loader"]
        url = f"https://meta.fabricmc.net/v2/versions/loader/{minecraft}/{version}/1.1.0/server/jar"

    mods = []
    if loader == "fabric":
        api = wanted["fabric_api"]
        mods.append((f"fabric-api-{api}.jar",
                     f"https://maven.fabricmc.net/net/fabricmc/fabric-api/fabric-api/{api}/fabric-api-{api}.jar"))
    if "farmersdelight" in wanted:
        mods.append(farmers_delight(target))

    marker, state = folder / "installed.txt", f"{minecraft} {loader} {version}"
    if not marker.exists() or marker.read_text() != state:
        shutil.rmtree(folder, ignore_errors=True)
        folder.mkdir(parents=True)
        if loader == "fabric":
            download(url, folder / "server.jar")
        else:
            installer = download(url, WORK / "downloads" / f"{name}-{version}-installer.jar")
            with open(folder / "installer.log", "w") as log:
                code = subprocess.run([f"{java}/bin/java", "-jar", installer, "--installServer", "."], cwd=folder,
                                      stdout=log, stderr=subprocess.STDOUT, timeout=1200).returncode
            if code != 0:
                raise RuntimeError(f"the installer failed, see {folder / 'installer.log'}")
        marker.write_text(state)
    shutil.rmtree(folder / "mods", ignore_errors=True)
    (folder / "mods").mkdir()
    for file, address in mods:
        shutil.copy2(download(address, WORK / "downloads" / file), folder / "mods")
    return folder


SERVER_PROPERTIES = r"""level-type=minecraft\:flat
online-mode=false
spawn-protection=0
view-distance=3
simulation-distance=3
max-tick-time=-1
difficulty=normal
generate-structures=false
level-seed=20270101
server-ip=127.0.0.1
enable-command-block=false
sync-chunk-writes=false
pause-when-empty-seconds=-1
"""


def run_server(name, target, jar, homes, selftest, limit):
    """One fresh world. Returns a summary and a list of problems."""
    try:
        folder = install_server(name, target, homes)
    except Exception as error:
        return "not started", [str(error)]
    for old in ("world", "logs", "crash-reports"):
        shutil.rmtree(folder / old, ignore_errors=True)
    (folder / "config/departeddelight.json").unlink(missing_ok=True)
    shutil.copy2(jar, folder / "mods")
    (folder / "eula.txt").write_text("eula=true\n")
    port = 25600 + list(servers(TARGETS)).index(name)
    (folder / "server.properties").write_text(SERVER_PROPERTIES + f"server-port={port}\n")

    command = [f"{homes[java_for(TARGETS[target][1])]}/bin/java", "-Xmx1500m", "-XX:+UseSerialGC"]
    if (folder / "server.jar").exists():
        command += ["-jar", "server.jar", "nogui"]
    else:
        arguments = next(folder.glob("libraries/net/*/*/*/unix_args.txt"))
        command += [f"@{arguments.relative_to(folder)}", "nogui"]
    path = RESULTS / f"{'server' if selftest else 'boot'}-{name}.log"
    path.parent.mkdir(parents=True, exist_ok=True)
    began = time.time()
    with open(path, "w") as log:
        process = subprocess.Popen(command, cwd=folder, stdin=subprocess.PIPE, stdout=log,
                                   stderr=subprocess.STDOUT, start_new_session=True)
        if not selftest:
            while process.poll() is None and time.time() - began < limit:
                if "Done (" in path.read_text(errors="replace"):
                    time.sleep(3)
                    process.stdin.write(b"stop\n")
                    process.stdin.flush()
                    break
                time.sleep(1)
        code = wait_for(process, max(30, limit - (time.time() - began)))
    return judge_server(path, code, selftest, limit, int(time.time() - began))


def judge_server(path, code, selftest, limit, seconds):
    text = path.read_text(errors="replace")
    problems = [line.split("SELFTEST ", 1)[1] for line in text.splitlines() if "SELFTEST FAIL" in line]
    if code is None:
        problems.append(f"still running after {limit} seconds, so it was stopped")
    elif code != 0:
        problems.append(f"the server ended with code {code}")
    if "Done (" not in text:
        problems.append("the server never started")
    for line in text.splitlines():
        # The self-test breaks the config file on purpose, and Minecraft asks for data fixers that mods can't have.
        if re.search(r"ERROR|FATAL", line) and re.search("departed ?delight", line, re.I) \
                and not re.search("selftest|No data fixer registered", line, re.I):
            problems.append("in the log: " + line[:300])
    summary = f"{seconds} seconds"
    if selftest:
        result = re.search(r"SELFTEST RESULT passed=(\d+) failed=(\d+) skipped=(\d+)", text)
        if result:
            summary = f"{result[1]} checks passed, {result[2]} failed, {result[3]} skipped, {summary}"
        else:
            problems.append("the self-test never finished")
    return summary, problems


def test_servers(targets, jobs, selftest, limit):
    homes = java_homes()
    if selftest:
        project = build_server_tests(targets)
    else:
        project = ROOT
        for target in targets:
            jar = built_jar(ROOT, target)
            if not jar.exists():
                sys.exit(f"{jar.relative_to(ROOT)} isn't there. Run ./gradlew build first.")
            with zipfile.ZipFile(jar) as archive:
                if any("SelfTest" in n or "devtest" in n or "/Dev" in n for n in archive.namelist()):
                    sys.exit(f"{jar.name} has test code in it.")
    failed = {}
    with concurrent.futures.ThreadPoolExecutor(jobs) as pool:
        waiting = {pool.submit(run_server, name, target, built_jar(project, target), homes, selftest, limit): name
                   for name, target in servers(targets).items()}
        for done in concurrent.futures.as_completed(waiting):
            report(waiting[done], *done.result(), failed)
    return failed


def report(name, summary, problems, failed):
    print(f"{'FAILED' if problems else 'ok':7}{name:17}{summary}", flush=True)
    for problem in problems:
        print(f"         {problem[:600]}", flush=True)
    if problems:
        failed[name] = problems


# --- clients ---

CLIENT_OPTIONS = """onboardAccessibility:false
tutorialStep:none
renderDistance:{distance}
simulationDistance:5
guiScale:3
pauseOnLostFocus:false
skipMultiplayerWarning:true
joinedFirstServer:true
soundCategory_master:0.0
maxFps:60
enableVsync:false
graphicsMode:1
narrator:0
mipmapLevels:0
"""


def prepare_client(gallery):
    project = copy_project("client-project")
    shutil.copytree(ROOT / "test/client", project / PACKAGE / "devtest",
                    ignore=shutil.ignore_patterns("*Mixin.java"))
    mixins = ["DevMinecraftMixin", "DevCameraMixin"] if gallery else ["DevMinecraftMixin"]
    for mixin in mixins:
        shutil.copy2(ROOT / f"test/client/{mixin}.java", project / PACKAGE / "mixin/client")
    edit(project / "src/main/resources/departeddelight.mixins.json", '"client.RenderLayerMixin"',
         "".join(f'"client.{m}", ' for m in mixins) + '"client.RenderLayerMixin"')
    size = 'System.getenv("SHOT_WIDTH"), "--height", System.getenv("SHOT_HEIGHT")'
    for loader in ("forge", "neoforge"):
        edit(project / f"build.{loader}.gradle.kts", 'client(); gameDirectory = file("run") }',
             'client(); gameDirectory = file("run"); jvmArguments.addAll("-Xmx2500m"); '
             f'programArguments.addAll("--width", {size}) }}')
    fabric = project / "build.fabric.gradle.kts"
    edit(fabric, "loom {\n", f'loom {{\n    runConfigs.named("client") {{\n        vmArg("-Xmx2500m")\n'
                             f'        programArgs("--width", {size})\n    }}\n')
    # Farmer's Delight Refabricated for 1.20.1 only loads from the mods folder, see run_client.
    edit(fabric, "    modLocalRuntime(", '    if (sc.current.parsed >= "1.21") modLocalRuntime(')
    return project


def run_client(project, target, gallery):
    run = project / f"versions/{target}/run"
    for old in ("screenshots", "saves", "crash-reports", "logs", "mods"):
        shutil.rmtree(run / old, ignore_errors=True)
    (run / "mods").mkdir(parents=True)
    if target == "1.20.1-fabric":
        file, address = farmers_delight(target)
        shutil.copy2(download(address, WORK / "downloads" / file), run / "mods")
    (run / "options.txt").write_text(CLIENT_OPTIONS.format(distance=8 if gallery else 5))
    (WORK / "xdg").mkdir(mode=0o700, parents=True, exist_ok=True)
    width, height = ("1920", "1080") if gallery else ("1280", "720")
    env = {"SHOTS": "gallery" if gallery else "tour", "SHOT_WIDTH": width, "SHOT_HEIGHT": height,
           "LIBGL_ALWAYS_SOFTWARE": "1", "LP_NUM_THREADS": "2", "ALSOFT_DRIVERS": "null",
           "SDL_OPENGL_FORCE_SRGB_FRAMEBUFFER": "skip", "XDG_RUNTIME_DIR": str(WORK / "xdg"),
           "JAVA_TOOL_OPTIONS": os.environ.get("JAVA_TOOL_OPTIONS", "") + " -XX:ActiveProcessorCount=2"}
    log = RESULTS / f"client-{target}.log"
    began = time.time()
    code = gradle(project, [f":{target}:runClient"], log, env, 2400,
                  ("xvfb-run", "-a", "-s", f"-screen 0 {width}x{height}x24"))
    text = log.read_text(errors="replace")
    shots = re.findall(r"\[SHOTS\] shot (\S+)", text)
    problems = [line.split("[SHOTS] ", 1)[1] for line in text.splitlines() if "[SHOTS] FAILED" in line]
    if code != 0:
        problems.append("the client was stopped after 40 minutes" if code is None else f"the client ended with code {code}")
    if "[SHOTS] done" not in text:
        problems.append("the tour never finished")
    for shot in shots:
        if not (run / f"screenshots/{shot}.png").exists():
            problems.append(f"no picture of {shot}")
    for pattern in ("Failed to handle packet", "Network Protocol Error", "Cannot load Villager", "Missing textures? in model departed",
                    "Unable to (?:load|resolve)[^\n]*departeddelight", "Mixin apply[^\n]*failed"):
        for line in sorted(set(re.findall(f"[^\n]*{pattern}[^\n]*", text)))[:3]:
            problems.append("in the log: " + line[:300])
    pictures = RESULTS / f"client-{target}"
    shutil.rmtree(pictures, ignore_errors=True)
    if (run / "screenshots").exists():
        shutil.copytree(run / "screenshots", pictures)
        if not gallery:
            contact_sheets(pictures, shots)
    return f"{len(shots)} pictures, {int(time.time() - began)} seconds", problems


def contact_sheets(folder, shots):
    """Twelve pictures to a sheet, in the order of the tour."""
    try:
        from PIL import Image, ImageDraw
    except ImportError:
        print("         no contact sheets: `pip install pillow` is needed for those")
        return
    shots = [s for s in dict.fromkeys(shots) if (folder / f"{s}.png").exists()]
    for start in range(0, len(shots), 12):
        sheet = Image.new("RGB", (1920, 1440))
        for index, shot in enumerate(shots[start:start + 12]):
            picture = Image.open(folder / f"{shot}.png").convert("RGB").resize((640, 360))
            ImageDraw.Draw(picture).text((4, 4), shot, fill=(255, 255, 0))
            sheet.paste(picture, (index % 3 * 640, index // 3 * 360))
        sheet.save(folder / f"sheet{start // 12 + 1}.png")


def test_clients(targets, gallery):
    if not shutil.which("xvfb-run"):
        sys.exit("Install xvfb: the clients run on a virtual screen.")
    project, failed = prepare_client(gallery), {}
    for target in targets:
        report(target, *run_client(project, target, gallery), failed)
    return failed


def main():
    parser = argparse.ArgumentParser(description="Plays the mod on real servers and clients. See test/README.md.")
    parser.add_argument("what", choices=["server", "boot", "client", "gallery"])
    parser.add_argument("targets", nargs="*", help=f"default: all of {', '.join(TARGETS)}")
    parser.add_argument("--jobs", type=int, default=2, help="servers to run at the same time (default 2)")
    parser.add_argument("--limit", type=int, default=900, help="seconds a server may take (default 900)")
    options = parser.parse_args()
    unknown = [t for t in options.targets if t not in TARGETS]
    if unknown:
        parser.error(f"unknown target {', '.join(unknown)}, choose from {', '.join(TARGETS)}")
    targets = options.targets or list(TARGETS)
    if options.what in ("server", "boot"):
        failed = test_servers(targets, options.jobs, options.what == "server", options.limit)
    else:
        failed = test_clients(["1.21.1-neoforge"] if options.what == "gallery" else targets, options.what == "gallery")
    if failed:
        sys.exit(f"Failed: {', '.join(failed)}. The logs are in {RESULTS.relative_to(ROOT)}.")
    print("Everything passed.")


if __name__ == "__main__":
    main()
