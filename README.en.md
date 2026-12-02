# OnePortal

<p align="center">
  <img src="src/main/resources/assets/oneportal/icon.png" width="128" alt="OnePortal icon">
</p>

[![Build](https://github.com/ZBCX-magic/one-portal/actions/workflows/build.yml/badge.svg)](https://github.com/ZBCX-magic/one-portal/actions/workflows/build.yml)
[![License: GPL v3](https://img.shields.io/badge/License-GPLv3-blue.svg)](https://www.gnu.org/licenses/gpl-3.0)
![Minecraft 1.21](https://img.shields.io/badge/Minecraft-1.21-green)
![Fabric](https://img.shields.io/badge/Fabric-0.20.1%2B-orange)

[中文](README.md) | English

A Fabric mod for Minecraft **1.21** that plans Nether portal links.

Select an area, then ask:

- **Where should I build one portal so every portal in this area links to it?**
- **Do all portals in this area already link to the same portal on the other side?**

The first question is answered fully client-side. The second needs the mod on both the client and
the server, and never force-loads chunks.

## Requirements

| Item | Version |
| --- | --- |
| Minecraft | 1.21 |
| Fabric Loader | 0.20.1+ |
| Fabric API | 0.102.0+1.21 |
| Java | 21+ |

> Gradle must run on JDK 25 (Fabric Loom 1.19); the mod targets Java 21.

## Installation

1. Install Fabric Loader for Minecraft 1.21.
2. Put [Fabric API](https://modrinth.com/mod/fabric-api) and `oneportal-<version>.jar` into `mods/`.
3. For `/oneportal check`, install the mod on the server as well. `/oneportal where` works
   with only the client mod.

## Usage

Hold the **tool** (a blaze rod by default; change it with `/oneportal tool`):

- Right click a block: corner 1 (a **yellow single-block outline** appears immediately)
- Left click a block: corner 2 (the complete selection turns **orange**)
- `[` / `]`: corner 1 / corner 2 (rebindable)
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
| `/oneportal check` | Ask the server which destination portal each selected portal currently uses. Works across dimensions when the mod is on both sides. |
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
  it. Y is a suggestion based on the source portals' Y, clamped to the destination build height;
  Y does not affect link eligibility.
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
- Chat/UI text is currently Chinese.

## Building

Gradle needs JDK **25** (Fabric Loom 1.19); the mod is compiled for Java 21.

```bash
./gradlew build      # build/libs/oneportal-<version>.jar
./gradlew runClient
./gradlew runServer  # put eula=true in run/eula.txt first
```

The Gradle wrapper points at the official Gradle distribution; swap it for a mirror if needed.

## Contributing

See [CONTRIBUTING.md](CONTRIBUTING.md). Bug reports and pull requests are welcome.

## License

GPL-3.0-only. See [LICENSE](LICENSE).
