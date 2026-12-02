# OnePortal

<p align="center">
  <img src="src/common/resources/assets/oneportal/icon.png" width="128" alt="OnePortal icon">
</p>

[![Build](https://github.com/ZBCX-magic/one-portal/actions/workflows/build.yml/badge.svg)](https://github.com/ZBCX-magic/one-portal/actions/workflows/build.yml)
[![License: GPL v3](https://img.shields.io/badge/License-GPLv3-blue.svg)](https://www.gnu.org/licenses/gpl-3.0)
![Minecraft 1.21–26.3](https://img.shields.io/badge/Minecraft-1.21%E2%80%9326.3-green)
![Fabric](https://img.shields.io/badge/Fabric-0.20.1%2B-orange)

[中文](README.md) | English

A Fabric mod for Minecraft **1.21–26.3** that plans Nether portal links.

Select an area, then ask:

- **Where should I build one portal so every portal in this area links to it?**
- **Do all portals in this area already link to the same portal on the other side?**

The first question is answered fully client-side. The second needs the mod on both the client and
the server, and never force-loads chunks.

## Multi-version

This branch builds one jar per exact Minecraft version:

| Minecraft | Jar |
| --- | --- |
| 1.21–1.21.8 | `oneportal-<version>-1.0.16.jar` (line outline) |
| 1.21.9–1.21.10 | Same jar naming; Fabric removed world-render events, so the outline is a particle line |
| 1.21.11 | Same jar naming; new `Identifier`/Camera/Fabric world-render API, line outline restored |
| 26.1–26.2 | Emitted as the same naming; GLFW raw input; Fabric key-binding/world-render APIs are gone, so the outline is a particle line |
| 26.3 | Same naming; SDL3 raw input; particle line outline |

Use the Fabric API version listed in `versions/versions.json` for your Minecraft version.

**Normal changes build 1.21 only**:

```bash
./scripts/build-1.21.sh
```

Run `./scripts/build-all.sh`, or manually trigger the **build-all** GitHub Actions workflow, only when the full matrix is explicitly requested. Push/PR builds run 1.21 only.

> On 26.x there is no Fabric key-binding API, so the mod no longer provides any keyboard shortcuts. The camera ray is still 512 blocks and works with free-camera mods. Fabric removed world-render events on 1.21.9/10 and 26.x, so those builds use a particle line outline.

## Requirements

| Item | Version |
| --- | --- |
| Minecraft | 1.21–26.3, separate jar per version |
| Fabric Loader | 0.20.1+ |
| Fabric API | Matching version from `versions/versions.json` |
| Java | 21+ for 1.21.x; 25+ for 26.x |

> Gradle must run on JDK 25 (Fabric Loom 1.19); the 1.21.x mod targets Java 21.

## Installation

1. Install Fabric Loader for the Minecraft version matching your jar.
2. Put the matching [Fabric API](https://modrinth.com/mod/fabric-api) and `oneportal-<version>-1.0.16.jar` into `mods/`.
3. For `/oneportal check`, install the mod on the server as well. `/oneportal where` works
   with only the client mod.

## Usage

Hold the **tool** (a blaze rod by default; change it with `/oneportal tool`):

- Right click a block: corner 1 (a **yellow single-block outline** appears immediately)
- Left click a block: corner 2 (the complete selection turns **orange**)
- Portal groups require the complete box, horizontal axis, and plane coordinate: an X-axis portal
  shares one Z, a Z-axis portal shares one X. Physically distinct portals touching front-to-back or
  side-to-side are not merged.
- Vanilla linking does **not** test orientation: `check` only asks whether every selected portal's
  nearest destination is the same door. A perpendicular target only changes the exit position; it
  is not a linking failure.
- Entry positions use **block centres**: a 33x33 Nether portal spans exactly 256 blocks and can be
  covered by one target. The old block-edge math counted 264 and produced a false "cannot cover".
- `check` ends with a note that players and mobs have different search ranges/entry positions; a
  block-sampled result can differ from a player's actual link, so verify with a player.
- Sneak + right click: clear

The tool state and custom tool are stored in `config/oneportal.json` and persist across restarts.
All in-game messages follow the client language; **en_us** and **zh_cn** are included.

While the selection tool is held (blaze rod by default), right/left click do not trigger the
normal block interaction/breaking.

The selection ray is cast from the **camera**, not the player's hand. It reaches 512 blocks and works
with free-camera mods; it only hits chunks the client has already loaded.

Commands (`/plink` is an alias):

| Command | Description |
| --- | --- |
| `/oneportal where` | Find the recommended destination portal position. The player must be in the selection dimension. |
| `/oneportal check` | Ask the server which destination portal each selected portal currently uses, whether they share one target, and which extra destination portals must be removed. Works across dimensions when the mod is on both sides. |
| `/oneportal clear` | Clear the selection |
| `/oneportal help` | List all commands and what they do |
| `/oneportal enable` | Enable the selection tool |
| `/oneportal disable` | Disable selection input (the current selection is kept) |
| `/oneportal tool [hand\|reset\|<item id>]` | Show or change the tool; `hand` uses the held item, `reset` restores the blaze rod |

Selections are 3D and are kept when changing dimensions. `where` needs the selection's dimension to
be loaded on the client; `check` can run from either dimension.

## How it works

Vanilla 1.21 (`PortalForcer#findClosestPortalPosition`) searches for a Nether portal POI in a square
of **16** blocks when the destination is the Nether and **128** blocks when it is the Overworld. The
square is measured in X/Z only; Y is only used to order candidates by 3D distance. With the 8:1
coordinate scale this gives the familiar **257 blocks in the Overworld / 33 blocks in the Nether**
limit for portals that can share one destination.

The important detail is that **every block of a portal is a possible entry point**. OnePortal
uses the full scaled footprint of each portal, not just its centre. A 257 x 257 portal plane, for
example, has a 32 x 32 scaled footprint and only one destination block can cover all of it.

- `where`: computes the intersection of all per-portal search squares and recommends a block inside
  it. Y is a suggestion based on the source portals' Y, clamped to the destination build height; Y also
  participates in the nearest-candidate distance ordering.
- `check`: reads portal POIs server-side, finds the nearest destination portal for a grid of entry
  points (up to 17 x 17 x 3 Y levels per portal), and reports whether they share one destination.

### No extra chunk loading

- The client scanner only calls `getChunk` for chunks where `hasChunk(...)` is already true.
- The server check does not call `ensureLoadedAndValid` (which would request chunks at
  `ChunkStatus.EMPTY`). It reads POI records via `PoiManager` and only reads block states for loaded
  chunks. It creates no portal tickets and never triggers a teleport.

## Limitations

- Only Overworld <-> Nether.
- `where` needs the selected chunks loaded on the client; otherwise it refuses instead of returning
  a partial answer.
- The destination terrain cannot be checked without loading chunks; the recommended Y is only a
  suggestion and may need adjusting.
- Existing destination portals may be closer to some entry points; use `check`.
- Chat/UI text follows the client language; `en_us` and `zh_cn` are included.

## Building

Gradle needs JDK **25** (Fabric Loom 1.19); the mod is compiled for Java 21.

Normal changes build 1.21 only:

```bash
./scripts/build-1.21.sh
# build/releases/oneportal-1.21-1.0.16.jar
```

The full 17-version matrix is built only on explicit request:

```bash
./scripts/build-all.sh
```

The branch has no `runClient` / `runServer` dev runs; test in a launcher.

The Gradle wrapper points at the official Gradle distribution; swap it for a mirror if needed.

## Contributing

See [CONTRIBUTING.md](CONTRIBUTING.md). Bug reports and pull requests are welcome.

## License

GPL-3.0-only. See [LICENSE](LICENSE).
