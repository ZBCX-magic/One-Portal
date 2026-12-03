# Changelog

All notable changes to this project are documented here.

## 1.0.22

全量版本：Minecraft 1.21–26.3，共 17 个精确版本 jar。

### `check`

- 删除 `/oneportal check all` 和逐门 `#1..#N` 条目；`check` 现在固定只输出摘要、保留目标门、
  需要拆除的多余目标门、结论和可选提示。
- 保留门不再按“最多源门选中”简单选择。只有**拆掉其他目标门后，所有源门仍会连到它**的
  目标门才是候选；多个候选时选离 `where` 理想位置最近的那个。
- 没有任何候选时，只隐藏“保留目标门”这一行；所有目标门仍会列入“多余目标门（需要拆除）”。
- `check` 内部条目上限提高到 4096；源门超过上限时头部标记截断。

### 提示

- 提示改为：由于传送门搜索的起点是进门实体的实体坐标，而不是方块坐标，所以从边缘进入
  仍可能串门。
- 新增 `/oneportal no-note`，隐藏/恢复 `where` 和 `check` 结尾提示；状态持久化到
  `config/oneportal.json`。

### 其它变更

- `where`/`check` 的提示跟随客户端语言（en_us / zh_cn）。
- 选区仍为鼠标操作，不提供任何快捷键。
- 33×33 下界门按方块中心计算，可覆盖；服务端大门分组边距为 512。
- 修复 1.21.2+ 高度/区块方法变体，1.21.2–1.21.7 可正常构建。
- 全量构建 17 个版本；1.21.9–1.21.10 与 26.x 使用粒子轮廓，26.3 使用 SDL3 输入。

## 1.0.21

- Raised the `check` entry cap from 256 to **4096**; `check all` now shows every portal returned
  for large selections. Default `check` still omits the per-portal entries.
- Changed the edge-entry note to talk about the entering entity's position and added
  `/oneportal no-note` to hide/show the note in `where` and `check`.
- `check` now keeps a target only if every source portal would still resolve to it after all other
  target portals are removed. Multiple valid targets pick the one closest to the ideal position;
  if none qualify, only the keep line is hidden, and all target portals are listed for removal.
- If you only see 4 entries, you are likely on 1.0.19; 1.0.20+ requires `/oneportal check all`.

## 1.0.20

- `check` no longer prints the `#1..#4` entry lines by default.
- Added `/oneportal check all` (alias `/plink check all`) to print every entry returned by the server.
- Full 17-version build requested for this release.

## 1.0.19

- Fixed `check` grouping of portals larger than 21 blocks: the server used a 21-block margin,
  so a 33x33/257x257 target could be cut into a smaller box and appear as several targets.
- The target grouping cache now maps every portal block found in the search area to its group.

## 1.0.18

- removed everything in the `where` Y-line parentheses except `Y轴就近连接` / `nearest by Y axis`.
  The build-height/clamped details and the separate clamped translation are gone.

## 1.0.17

- Changed the hint to compare portal search ranges only and to treat mobs as the reference;
  removed the "entry positions" wording.
- The same hint is now also printed at the end of `where`.

## 1.0.16

- Added a `check` hint: players and mobs use different portal search ranges/entry positions, so a
  block-sampled check can still differ from what a player experiences. Verify with a player.

## 1.0.15

- Removed the "source portals to remove/rebuild" line from `check`.
- The extra destination portal line now says "must be removed" instead of "optional".

## 1.0.14

- `check` now recommends which source portals to remove/rebuild: it keeps the destination portal
  used by the most selected portals and lists every source portal that links elsewhere, has no
  target, or is internally ambiguous.
- It also lists the extra destination portals and the coordinates of the target to keep.

## 1.0.13

- Fixed `where` printing `Y: 2147483647..-2147483648`: the source min/max Y loop was removed
  together with the old orientation block. The loop is restored.

## 1.0.12

- Vanilla portal linking does not test orientation. Removed the orientation warning/verdict from
  `check` and the mixed-axis warning from `where`; orientation/plane grouping is still used only to
  keep physically distinct portals apart.
- Entry footprint now uses block centres instead of block edges. A 33x33 Nether portal spans 256
  blocks and is feasible; the old edge math produced 264 and falsely reported "cannot cover".

## 1.0.11

- Portal grouping now also requires the same plane coordinate: an X-axis portal must share one Z,
  a Z-axis portal must share one X. Two same-orientation portals touching front-to-back are no
  longer merged into one door.
- This makes `where`/`check` count front/back portals separately and compare the complete target
  box, not just its axis.

## 1.0.10

- Fixed `where` crashing with `No height method found on net.minecraft.class_2818` on 1.21.x.
  Height/section access is now direct per version (old names for 1.21–1.21.7, new names for
  1.21.8+), instead of reflecting on official method names that do not exist at runtime.
- 26.1/26.2 camera lookup also resolves by method descriptor to avoid the same intermediary-name
  reflection problem.

## 1.0.9

- Removed the `[` / `]` corner key bindings on every Minecraft version.
- Corner selection is now mouse-only (right click = corner 1, left click = corner 2,
  sneak + right click = clear). This also removes the Fabric key-binding API usage on 26.x.
- Removed the `(±radius, shrunk for every entry block)` suffix from the `where` range line.
- The Y line now says "nearest by Y axis" instead of "not used for linking".

## 1.0.8

- Portal grouping now splits perpendicular portals by `HORIZONTAL_AXIS` instead of merging any
  6-neighbour-connected portal blocks.
- `check` now reports the source/target portal axes and warns when the destination portal is
  perpendicular to the source. The link still exists in vanilla, but the exit position is rotated
  or offset; the check no longer reports such a setup as fully correct.
- `where` reports the selection's portal axis and warns when the selection mixes X and Z portals,
  because one target portal cannot match both orientations.

## 1.0.7

- All user-facing text is localized through Minecraft language files.
- Added English (`en_us`) and Chinese (`zh_cn`) translations; English is the fallback.
- Multi-version branch: one jar per exact Minecraft version from 1.21 through 1.21.11,
  with shared sources, per-version compatibility variants, and a CI build matrix.
- 1.21.9/1.21.10 use a particle outline because their Fabric API no longer provides world-render events.

## Unreleased

- Added 26.1, 26.1.1, 26.1.2, 26.2 and 26.3 builds.
- 26.1/26.2 use raw GLFW input; 26.3 uses raw SDL3 input because Fabric no longer provides a
  key-binding API. `[` / `]` are fixed on 26.x and the selection outline is a particle line
  (Fabric's world-render events were removed).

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
