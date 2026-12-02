# Changelog

All notable changes to this project are documented here.

## 1.0.7

- All user-facing text is localized through Minecraft language files.
- Added English (`en_us`) and Chinese (`zh_cn`) translations; English is the fallback.
- Multi-version branch: one jar per exact Minecraft version from 1.21 through 1.21.11,
  with shared sources, per-version compatibility variants, and a CI build matrix.
- 1.21.9/1.21.10 use a particle outline because their Fabric API no longer provides world-render events.

## Unreleased

- 26.1–26.3 are not built yet. Minecraft 26.x moved to SDL input, removed Fabric's key-binding
  API, and replaced the world-render event/buffer API; the branch contains the unobfuscated
  build track and a particle-based outline fallback, but the client input/render port is pending.

## 1.0.6

- `help` replaces `info` and lists every command with a short description.
- `enable` / `disable` turn selection input on or off; the current selection is kept when disabled.
- `tool [hand|reset|<item id>]` changes the selection item. The enabled state and tool are saved
  in `config/oneportal.json`.

## 1.0.5

- Draw a single-block outline at corner 1 immediately after the first right click / `[` key.
  Incomplete selections are yellow; complete selections are orange.

## 1.0.4

- Select corners with a camera raycast instead of vanilla interactions, so free-camera mods work.
- The selection ray reaches 512 blocks instead of the vanilla ~4.5 block hand reach.
- `[` and `]` key bindings as a reliable alternative to mouse clicks.
- Raw GLFW mouse polling; no Mixin is required.
- Shortened `where`, `check` and `info` chat output.

## 1.0.3

- Replaced the 3D volume limit with an XZ chunk-column limit; tall but narrow selections such as
  `257 x 257 x 264` are no longer rejected.
- The client scan aborts only when selected chunks are missing; an unloaded neighbour at the
  selection border is a warning.

## 1.0.2

- Link analysis now uses the full scaled footprint of every portal (every block is an entry point)
  instead of only the portal centre. A 257 x 257 portal plane now correctly gets a single target block.
- `where` reports the number of connected portal structures and portal blocks.
- `check` samples an adaptive grid over the footprint (up to 17 x 17 x 3 Y levels).

## 1.0.1

- Litematica-style selection: right click corner 1, left click corner 2, sneak + right click clears.
- The selection is kept across dimensions; `check` uses the selection dimension and can run from
  either side.
- Y is recorded and filtered; `check` samples bottom / bottom + 1 / top Y.
- `where` refuses incomplete loaded areas instead of silently counting only the loaded portals.

## 1.0.0

- Initial release.
- `/oneportal where`: compute the single destination portal position for a selection.
- `/oneportal check`: server-assisted check of which destination portal each source portal uses.
- No non-vanilla chunk loading in the check path.
