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

Select an area and ask:

- **Where should I build one portal so every portal in this area links to it?**
- **Do all portals in this area already link to the same portal on the other side?**

The first question is answered fully client-side. The second needs the mod on both sides and never
force-loads chunks.

## Multi-version

The source supports 17 exact releases, one jar each:

| Minecraft | Outline / input |
| --- | --- |
| 1.21–1.21.1 | Line outline; GLFW mouse |
| 1.21.2–1.21.7 | Line outline; GLFW mouse |
| 1.21.8 | Manual line outline; GLFW mouse |
| 1.21.9–1.21.10 | Particle line (Fabric removed world-render events); GLFW mouse |
| 1.21.11 | Line outline (new `Identifier`/Camera/Fabric world-render API); GLFW mouse |
| 26.1–26.2 | Particle line; raw GLFW mouse |
| 26.3 | Particle line; raw SDL3 mouse |

**Normal changes build 1.21 only**:

```bash
./scripts/build-1.21.sh
# current artifact: build/releases/oneportal-1.21-1.0.21.jar
```

Run `./scripts/build-all.sh`, or manually trigger the **build-all** GitHub Actions workflow, only
when the full matrix is explicitly requested. Push/PR builds run 1.21 only. The Fabric API version
for each Minecraft version is listed in `versions/versions.json`.

> This change builds only **1.21** at `1.0.21`. The source for the other versions is updated; their
> current full set is `1.0.20`. Normal changes build only 1.21; a full rebuild needs an explicit request.

### Shortcuts

**No version provides keyboard shortcuts.** Selection is mouse-only:

- Right click: corner 1
- Left click: corner 2
- Sneak + right click: clear

## Requirements

| Item | Version |
| --- | --- |
| Minecraft | 1.21–26.3, one jar per version |
| Fabric Loader | 0.20.1+ |
| Fabric API | Matching version from `versions/versions.json` |
| Java | 21+ for 1.21.x; 25+ for 26.x |

> Gradle must run on JDK 25 (Fabric Loom 1.19); the 1.21.x mod targets Java 21.

## Installation

1. Install Fabric Loader for the Minecraft version matching your jar.
2. Put the matching [Fabric API](https://modrinth.com/mod/fabric-api) and the jar into `mods/`:
   use `oneportal-1.21-1.0.21.jar` for 1.21, and the current `1.0.20` jars for the other versions
   until a full 1.0.21 build is made.
3. For `/oneportal check`, install the mod on the server too. `/oneportal where` works with only
   the client mod.

## Usage

Hold the **tool** (a blaze rod by default; change it with `/oneportal tool`):

- Right click a block: corner 1 (a **yellow single-block outline** appears)
- Left click a block: corner 2 (the complete selection turns **orange**)
- Sneak + right click: clear

The tool state and custom tool are stored in `config/oneportal.json` and persist across restarts.
All in-game messages follow the client language; **en_us** and **zh_cn** are included.

While the selection tool is held, right/left click do not trigger normal block interaction or
breaking.

The selection ray is cast from the **camera**, not the player's hand. It reaches 512 blocks and
works with free-camera mods; it only hits chunks the client has already loaded.

Commands (`/plink` is an alias):

| Command | Description |
| --- | --- |
| `/oneportal where` | Find the recommended destination portal position. The player must be in the selection dimension. |
| `/oneportal check [all]` | Ask the server which destination portal each selected portal uses, whether they share one target, and which **extra destination portals must be removed**. `all` also prints every portal entry. Works across dimensions with the mod on both sides. |
| `/oneportal no-note` | Hide/show the note at the end of `where` and `check`; run again to restore |
| `/oneportal clear` | Clear the selection |
| `/oneportal help` | List all commands and what they do |
| `/oneportal enable` | Enable the selection tool |
| `/oneportal disable` | Disable selection input; the current selection is kept |
| `/oneportal tool [hand\|reset\|<item id>]` | Show or change the tool; `hand` uses the held item, `reset` restores the blaze rod |

- Portal groups require the complete box, horizontal axis, and plane coordinate: an X-axis portal
  shares one Z, a Z-axis portal shares one X. Physically distinct portals touching front-to-back or
  side-to-side are not merged.
- Vanilla linking does **not** test orientation: `check` only asks whether every selected portal's
  nearest destination is the same door. A perpendicular target changes the exit position, not the
  link eligibility.
- Entry positions use **block centres**: a 33x33 Nether portal spans exactly 256 blocks and can be
  covered by one target. Block-edge math produced 264 and a false "cannot cover".
- `check` and `where` end with a note: portal search starts at the entering entity's position, not the
  block coordinate, so entering from the edge can still link differently. Use `/oneportal no-note`
  to hide or restore it.
- Selections are 3D and are kept when changing dimensions. `where` needs the selection's dimension
  loaded on the client; `check` can run from either dimension.

### `check` output

A successful check looks like:

By default the per-portal `#1..#N` entries are omitted:

```text
[OnePortal] Check: 3 portals (15 blocks) -> 2 targets
[OnePortal] Keep destination portal: (1,64,0)
[OnePortal] Extra destination portals (must be removed): (17,64,0)
[OnePortal] Portal search starts at the entering entity's position, not the block coordinate, so
  entering from the edge can still link differently.
[OnePortal] (Use /oneportal no-note to hide this note.)
```

Use `/oneportal check all` to show every entry:

```text
[OnePortal] Check: 3 portals (15 blocks) -> 2 targets
[OnePortal] #1 (0,64,0) -> (1,64,0)
[OnePortal] #2 (16,64,0) -> (17,64,0)
[OnePortal] #3 (32,64,0) -> (1,64,0)
[OnePortal] Keep destination portal: (1,64,0)
[OnePortal] Extra destination portals (must be removed): (17,64,0)
[OnePortal] Portal search starts at the entering entity's position, not the block coordinate, so
  entering from the edge can still link differently.
[OnePortal] (Use /oneportal no-note to hide this note.)
```

- A destination can be kept only if **every source portal would still resolve to it after all other destinations are removed**.
- If several destinations qualify, the one closest to the `where` ideal position is kept.
- If none qualify, only the keep line is hidden; every destination portal is still listed as **must be removed**.
- When a keep target exists, all other destinations are listed as **must be removed**.
- The old "source portals to remove/rebuild" line is gone.
- The default output omits entries. `check all` prints every entry returned by the server (up to 4096; the header marks truncation).

### `where` output

```text
[OnePortal] 2 connected portals (6 blocks) -> Nether, recommended (16, 64, 0)
[OnePortal] Allowed X[16..16] Z[0..0]
[OnePortal] Y: source 64..66 -> suggested 64 (nearest by Y axis)
[OnePortal] Note: players and mobs use different portal search ranges; a player may still link
  differently. Treat the mob result as the reference.
```

The recommendation is a geometric point only; it does not guarantee that the destination terrain
can hold a portal there. `createPortal` may place the actual portal nearby.

## How it works

From 1.21 `NetherPortalBlock#getPortalDestination` / `PortalForcer#findClosestPortalPosition`:

1. Coordinates scale by `DimensionType.getTeleportationScale`: Overworld → Nether ×1/8, Nether →
   Overworld ×8.
2. Search radius: **16** when the destination is the Nether, **128** when it is the Overworld.
3. The square is X/Z only; Y is not a filter. Candidates are ordered by `distSqr`, then lower Y.
4. Every portal block is a `PoiTypes.NETHER_PORTAL` POI; one block inside the square is enough.
5. With the 8:1 scale, centres about 257 (Overworld) / 33 (Nether) apart can share a door; because
   every block of a portal can be an entry point, the usable range shrinks as the portal grows.

OnePortal's model:

- `where` scales the centre of every portal block and intersects their search squares. A 33x33
  Nether portal spans 256 blocks.
- `check` samples up to 17x17 X/Z points × 3 Y levels per portal, then applies the vanilla nearest
  rule.
- Destination identity uses the complete box + axis + plane, not only one block coordinate.

### Differences from vanilla

- **Block centres vs entity position**: vanilla uses the entity's continuous position. With strict
  continuous positions, the outer edge of a 33-wide Nether portal can still map elsewhere. The mod
  uses a per-block-centre model, not sub-block positions.
- **No chunk loading**: vanilla calls `ensureLoadedAndValid`; this mod never does. POIs in unloaded
  chunks may be missing or stale.
- **`check` is sampled**: 17x17x3 is not exhaustive.
- **Destination grouping**: the mod uses axis + plane + connectivity; normal portals match vanilla's
  rectangle, unusual/large portals may not.
- **`where` target**: vanilla `createPortal` searches near the target; the recommended point may not
  equal the final portal block.

## Known limits

- Overworld ↔ Nether only; other dimensions are rejected.
- Client selection: at most 1024 XZ chunk columns (about 512x512 blocks); no 3D volume cap. Y can span
  the full height; empty sections are skipped.
- Server `check`: X/Z span 512, Y span 384, at most 4096 entries.
- Server portal grouping margin is 512 blocks, so 33x33 and 257x257 doors are not cut down to a
  21-block box.
- Destination terrain cannot be checked without loading chunks; the recommended Y is clamped to the
  build height but still needs a real space check.
- Existing destination portals may be closer to some entry points; use `check`.
- Server POIs are a read-only snapshot; a portal whose POI was never saved can give a stale result.

## Building

Normal changes build 1.21 only:

```bash
./scripts/build-1.21.sh
# build/releases/oneportal-1.21-1.0.21.jar
```

Full 17-version matrix only on explicit request:

```bash
./scripts/build-all.sh
```

The branch has no `runClient` / `runServer` dev runs; test in a launcher. If dependency downloads
are slow, change the Gradle distribution URL to a mirror.

## Layout

```text
src/common/resources/                  fabric.mod.json, language files, icon (shared)
src/legacy/main/java/com/oneportal/    1.21–1.21.10 common source
src/modern/main/java/com/oneportal/    1.21.11 / 26.x common source
src/legacy7|legacy2|legacy8|legacy9/client/   1.21.x version-specific client code
src/modern211|modern261|modern26/client/      1.21.11 / 26.x version-specific client code
src/*/main/java/com/oneportal/common/         PortalBox, PortalAxis, PortalMath, PortalGroups, PortalScanner
src/*/main/java/com/oneportal/server/         PortalPoiIndex, ServerPortalCheck
src/*/main/java/com/oneportal/net/            payloads
```

## Verification

- `./scripts/build-1.21.sh` builds `build/releases/oneportal-1.21-1.0.21.jar`.
- Pure-JDK `PortalMath` assertions (`tools/MathCheck.java`):

  ```bash
  javac -d /home/zbcx/mods/mathcheck \
    src/legacy/main/java/com/oneportal/common/PortalAxis.java \
    src/legacy/main/java/com/oneportal/common/PortalBox.java \
    src/legacy/main/java/com/oneportal/common/PortalMath.java \
    tools/MathCheck.java
  java -cp /home/zbcx/mods/mathcheck MathCheck
  ```

  Current output:

  ```text
  MathCheck: all assertions passed
    overworld 257 span -> 16, 64, 0
    nether 30 span    -> 8, 64, 128
    33x33 nether      -> 132, 64, 132
    giant 257 plane   -> -17, 64, 27 range X[-17..-17] Z[27..27]
  ```

- Grouping tests cover perpendicular (2 groups) and same-axis front/back (2 groups) portals.
- Client runtime cannot be tested in the sandbox (GLFW/GLX context creation fails); only per-version
  compilation and pure logic tests are verified.

## Contributing

See [CONTRIBUTING.md](CONTRIBUTING.md). Bug reports and pull requests are welcome.

## License

GPL-3.0-only. See [LICENSE](LICENSE).
