# CurseForge project page

How to set up the page. Files are uploaded by the [publish workflow](../.github/workflows/publish.yml), not by hand.

**Summary** (the field allows 250 characters):

> A Farmer's Delight addon about cooking for the ones you have lost. Learn what your pets and villagers love, keep a memento, and serve their favorite dish at night to bring their ghost to dinner.

**Description:** open the editor's source view (`<>`) and paste [`description.html`](description.html). Its images load from the `main` branch on GitHub, so the repository has to be public and pushed first.

| Field | Value |
|---|---|
| Name | Departed Delight |
| Logo | `branding/logo.gif`, or `branding/logo.png` if animated logos are refused |
| Main category | Food |
| Other categories | Magic, Mobs, Adventure and RPG |
| License | MIT |
| Source | https://github.com/ISenseHostility/departed-delight |
| Issues | https://github.com/ISenseHostility/departed-delight/issues |

**Relations** are set for each file by the workflow:

| Files | Relation |
|---|---|
| Forge and NeoForge | `farmers-delight`, required (optional on NeoForge 26.x) |
| Fabric | `farmers-delight-refabricated` and `fabric-api`, required |

When Farmer's Delight arrives for NeoForge 26.x, add `deps.farmersdelight` to those versions in `stonecutter.properties.toml`. The dependency then becomes required by itself.

Once the project exists, save its numeric ID as the repository variable `CURSEFORGE_PROJECT_ID`.
