# OnePortal

<p align="center">
  <img src="src/common/resources/assets/oneportal/icon.png" width="128" alt="OnePortal icon">
</p>

[![Build](https://github.com/ZBCX-magic/one-portal/actions/workflows/build.yml/badge.svg)](https://github.com/ZBCX-magic/one-portal/actions/workflows/build.yml)
[![License: GPL v3](https://img.shields.io/badge/License-GPLv3-blue.svg)](https://www.gnu.org/licenses/gpl-3.0)
![Minecraft 1.21–26.3](https://img.shields.io/badge/Minecraft-1.21%E2%80%9326.3-green)
![Fabric](https://img.shields.io/badge/Fabric-0.20.1%2B-orange)

中文 | [English](README.en.md)

Minecraft **1.21–26.3** / Fabric 模组。用烈焰棒框选一片区域后，计算“要让区域里所有下界传送门都连到同一个门，应该把那个门建在哪里”；如果客户端和服务端都装了本模组，还可以检查这些门现在是否已经串门。

- 纯客户端的 `where` 计算**不依赖服务端**，在单人/原版服务器都能用。
- 双端的 `check` 只读取服务端**已保存的传送门 POI 数据**，不会加载、生成或 tick 区块。
- 不需要 Mixin，不注册方块/物品，不改原版传送门逻辑。

## 多版本与构建策略

源码支持 1.21 到 26.3 的 17 个正式版，每个版本单独构建 jar：

| Minecraft | 选区轮廓 / 输入 |
| --- | --- |
| 1.21–1.21.1 | 线框；GLFW 鼠标 |
| 1.21.2–1.21.7 | 线框；GLFW 鼠标 |
| 1.21.8 | 手动画线；GLFW 鼠标 |
| 1.21.9–1.21.10 | 粒子点线（Fabric 已移除世界渲染事件）；GLFW 鼠标 |
| 1.21.11 | 线框（新 `Identifier`/Camera/Fabric 世界渲染 API）；GLFW 鼠标 |
| 26.1–26.2 | 粒子点线；GLFW 原始鼠标 |
| 26.3 | 粒子点线；SDL3 原始鼠标 |

**日常改动只构建 1.21**：

```bash
./scripts/build-1.21.sh
# 当前产物：build/releases/oneportal-1.21-1.0.21.jar
```

只有明确要求“构建全部版本”时才运行 `./scripts/build-all.sh`，或手动触发 GitHub Actions 的 **build-all** 工作流；普通 push/PR 只跑 1.21。每个版本对应的 Fabric API 版本见 `versions/versions.json`。

> 本次按约定只构建 **1.21** 的 `1.0.21`；其他版本源码已同步，当前可用的全量 jar 是 `1.0.20`。日常改动仍只构建 1.21，全量构建需明确要求。

### 快捷键

使用鼠标进行选区：

- 右键 = 角 1
- 左键 = 角 2
- 潜行 + 右键 = 清除选区


## 环境

| 项目 | 版本 |
| --- | --- |
| Minecraft | 1.21–26.3（每个版本单独 jar） |
| Fabric Loader | 0.20.1+ |
| Fabric API | 按 `versions/versions.json` 对应版本 |
| 编译目标 | 1.21.x 为 Java 21；26.x 为 Java 25 |
| 映射 | Mojang 官方映射；26.x 未混淆，无需映射 |

> Gradle 需要 JDK 25（Fabric Loom 1.19 的要求），1.21.x 模组编译目标 Java 21。

## 安装

1. 安装你下载的 jar 所对应 Minecraft 版本的 Fabric Loader。
2. 把该版本对应的 [Fabric API](https://modrinth.com/mod/fabric-api) 和 jar 放进 `mods/`：1.21 用 `oneportal-1.21-1.0.21.jar`，其他版本在全量 1.0.21 构建前使用当前的 `1.0.20` jar。
3. 只在客户端装也可以使用 `where`；要用 `check`，服务端也要装同一个 jar。

## 使用

1. 主手拿着**烈焰棒**（默认工具；可用 `/oneportal tool` 改成别的物品）。
2. **右键**一个方块 → 记录角 1；**左键**另一个方块 → 记录角 2。
   角 1 会立刻显示**黄色单格框**；两个角都选好后变成**橙色完整 3D 框**。
3. 输入命令：

| 命令 | 说明 |
| --- | --- |
| `/oneportal where`（别名 `/plink where`） | 扫描选区内的下界传送门，计算目标维度里那个“总门”的推荐建造点（需要身处选区维度） |
| `/oneportal check [all]` | 双端检查：实际目标门、是否只对应一个门、需要拆除的多余目标门；`all` 额外显示每个门的条目（可跨维度执行） |
| `/oneportal no-note` | 隐藏/显示 `where` 和 `check` 结尾提示；再次输入恢复 |
| `/oneportal clear` | 清除选区 |
| `/oneportal help` | 列出所有命令及说明 |
| `/oneportal enable` | 启用选区工具 |
| `/oneportal disable` | 禁用选区工具（不再响应选角，现有选区保留） |
| `/oneportal tool [hand\|reset\|<物品ID>]` | 查看或自定义选区工具；`hand` 用主手物品，`reset` 恢复烈焰棒 |

- 门分组按**完整包围盒 + 水平朝向 + 平面坐标**：轴 X 的门必须同一 Z，轴 Z 的门必须同一 X；前后/左右贴着但物理上不同的门不会合并。
- **原版连接不看朝向**：`check` 只判断每个门最近的目标门是否同一个；朝向不同只影响出口位置，不算链接失败。
- 入口按**方块中心**缩放：33×33 的下界门跨度正好 256，可以被一个目标门覆盖；按方块边缘算成 264 是误报。
- `check` 和 `where` 结尾会提示：由于传送门搜索的起点是进门实体的实体坐标，而不是方块坐标，所以从边缘进入仍可能串门。可用 `/oneportal no-note` 隐藏/恢复。
- 工具开关和自定义工具会保存到 `config/oneportal.json`，重启后保持。
- 游戏内命令、动作栏和检查结果跟随客户端语言；内置 **en_us** / **zh_cn**。
- 手持选区工具时（默认烈焰棒），右键不会触发方块交互、左键也不会破坏方块，两个键都专用于选区。
- 鼠标按键是**直接轮询原始鼠标状态**的，不依赖原版交互事件；自由相机下也可以用鼠标选。
- 选区射线从**摄像机**（`GameRenderer.getMainCamera()` / 26.x 的对应方法）发出，范围 **512 格**，不受原版约 4.5 格手长限制；射线仍然只命中已加载区块，不会强制加载。
- 选区是 3D 的，两个角的 Y 都会记录；扫描传送门时严格按选区的 Y 范围过滤。
- **跨维度不会清除选区**：在主世界选好区域后，可以去下界建门，再用 `check` 从下界检查。`where` 需要回到选区所在维度；`check` 会把选区维度发给服务端按该维度检查。
- `where` 只扫描客户端**已经加载**的区块；选区里有未加载区块时会**直接报错**，不会给出漏门的结果。
- `check` 需要服务端也安装本模组，否则会提示“服务器没有安装”。

### `check` 的输出

成功时大致是：

默认不显示每个门的 `#1..#N` 条目，只显示摘要：

```text
[OnePortal] 检查: 3 门（15 方块）→ 2 个目标
[OnePortal] 保留目标门: (1,64,0)
[OnePortal] 多余目标门（需要拆除）: (17,64,0)
[OnePortal] 由于传送门搜索的起点是进门实体的实体坐标，而不是方块坐标，所以从边缘进入仍可能串门
[OnePortal] （输入 /oneportal no-note 隐藏本提示）
```

需要逐个门查看时用：

```text
/oneportal check all
```

```text
[OnePortal] 检查: 3 门（15 方块）→ 2 个目标
[OnePortal] #1 (0,64,0) → (1,64,0)
[OnePortal] #2 (16,64,0) → (17,64,0)
[OnePortal] #3 (32,64,0) → (1,64,0)
[OnePortal] 保留目标门: (1,64,0)
[OnePortal] 多余目标门（需要拆除）: (17,64,0)
[OnePortal] 由于传送门搜索的起点是进门实体的实体坐标，而不是方块坐标，所以从边缘进入仍可能串门
[OnePortal] （输入 /oneportal no-note 隐藏本提示）
```

- 保留目标门只有在其**他目标门拆除后，所有源门仍会连到它**时才成立。
- 同时有多个合格目标门时，选离 `where` 理想位置最近的那个。
- 没有任何合格目标门时，只隐藏“保留目标门”那行；所有目标门仍会列入“多余目标门（需要拆除）”。
- 有合格目标门时，其余目标门全部列为“需要拆除”。
- 不再输出“需要拆掉/重建的源门”。
- 默认不显示门条目；`check all` 显示服务端返回的全部条目（服务端最多 4096 条，超过会在头部标记截断）。

### `where` 的输出

```text
[OnePortal] 2 个连通门（6 方块）→ 下界，推荐 (16, 64, 0)
[OnePortal] 允许 X[16..16] Z[0..0]
[OnePortal] Y: 源 64..66 → 建议 64（Y轴就近连接）
[OnePortal] 提示：玩家和怪物的传送门搜寻范围不同，玩家实际走仍可能串门，请以怪物为准。
```

推荐点只是**链接几何**上的目标位置，不保证目标维度那里一定放得下门；实际建门位置可能因地形偏移。

## 原理

以下来自 1.21 的 `NetherPortalBlock#getPortalDestination` / `PortalForcer#findClosestPortalPosition`：

1. 实体坐标按 `DimensionType.getTeleportationScale` 缩放：主世界 → 下界 ×1/8，下界 → 主世界 ×8。
2. 目标搜索半径：**目标是下界 16，目标是主世界 128**。
3. 搜索是 X/Z 的**方形**，Y 不参与资格过滤；候选门按 `distSqr` 排序，距离相同选 Y 更低的。
4. 每格传送门方块都是 `PoiTypes.NETHER_PORTAL` 的 POI；目标门只要有一个方块落在方形内就会被找到。
5. 由于 8:1 缩放，门中心跨度约 257（主世界）/33（下界）时可共用一扇门；但**门里每一格都可能是入口**，所以实际允许范围按整扇门的入口 footprint 求交，门越大范围越小。

本模组的模型：

- `where` 把每格方块**中心**缩放后的 XZ 坐标纳入求交；33×33 下界门的跨度是 256。
- `check` 在每扇门的 scaled footprint 上取最多 17×17 个 X/Z 点 × 3 个 Y 层，再用原版的最近门规则查找。
- 目标门身份按完整包围盒 + 轴 + 平面分组，不只看一个方块坐标。

### 与原版的差异

- **入口按方块中心**：原版用实体连续坐标；严格按连续坐标，33 格下界门的外侧仍可能有位置连到别的门。当前模型是“每格入口”，不是“每个亚方块位置”。
- **不加载区块**：原版会 `ensureLoadedAndValid`，本模组明确不加载；未加载区块的 POI 可能缺失或过期。
- **`check` 是采样**：17×17×3 不是穷举，超大门的极窄边界可能漏采样。
- **目标门分组**：本模组用轴 + 平面 + 邻接；普通门与原版的矩形一致，异形/超大门可能不同。
- **`where` 推荐点**：原版 `createPortal` 会在目标点附近找实际可放置位置，推荐点不保证等于最终门方块。

## 已知限制

- 只支持主世界 ↔ 下界；其它维度会提示不支持。
- 客户端选区限制是 **1024 个 XZ 区块列**（32×32 区块，约 512×512 格），不按 3D 体积限制；Y 方向可以跨全高，空 section 会被扫描器跳过。
- 双端 `check` 服务端上限：X/Z 跨度 512、Y 跨度 384；条目最多 4096。
- `check` 的服务端门分组边距是 512 格，覆盖 33×33 和 257×257 这类大门；不会只截取最近 21 格。
- 目标维度地形无法在不加载区块的前提下检查；推荐 Y 已按目标高度夹过，但仍需确认实际空间。
- 目标维度已有别的门时，新门可能不是“最近的门”；请用 `check` 验证。
- 服务端 POI 是只读快照：区块从未保存过 POI 时结果可能偏差。

## 构建

日常只构建 1.21：

```bash
./scripts/build-1.21.sh
# 产物：build/releases/oneportal-1.21-1.0.21.jar
```

只有明确要求全量时才构建 17 个版本：

```bash
./scripts/build-all.sh
```

> 本分支没有配置 `runClient` / `runServer` 开发运行；请在启动器里测试。
> 如果下载依赖慢，可以按需把 `gradle/wrapper/gradle-wrapper.properties` 里的 Gradle 地址换成自己的镜像。

## 目录

```text
src/common/resources/                 fabric.mod.json、语言文件、图标（共享）
src/legacy/main/java/com/oneportal/  1.21–1.21.10 公共源码
src/modern/main/java/com/oneportal/  1.21.11 / 26.x 公共源码
src/legacy7|legacy2|legacy8|legacy9/client/  1.21.x 的版本相关客户端实现
src/modern211|modern261|modern26/client/     1.21.11 / 26.x 的版本相关客户端实现
src/*/main/java/com/oneportal/common/        PortalBox、PortalAxis、PortalMath、PortalGroups、PortalScanner
src/*/main/java/com/oneportal/server/        PortalPoiIndex、ServerPortalCheck
src/*/main/java/com/oneportal/net/           payloads
```

## 验证

- `./scripts/build-1.21.sh` → BUILD SUCCESSFUL，产出 `build/releases/oneportal-1.21-1.0.21.jar`。
- `PortalMath` 的纯 JDK 断言测试（`tools/MathCheck.java`）：

  ```bash
  javac -d /home/zbcx/mods/mathcheck \
    src/legacy/main/java/com/oneportal/common/PortalAxis.java \
    src/legacy/main/java/com/oneportal/common/PortalBox.java \
    src/legacy/main/java/com/oneportal/common/PortalMath.java \
    tools/MathCheck.java
  java -cp /home/zbcx/mods/mathcheck MathCheck
  ```

  当前输出：

  ```text
  MathCheck: all assertions passed
    overworld 257 span -> 16, 64, 0
    nether 30 span    -> 8, 64, 128
    33x33 nether      -> 132, 64, 132
    giant 257 plane   -> -17, 64, 27 range X[-17..-17] Z[27..27]
  ```

- 分组测试覆盖了垂直相交（2 组）和同朝向前后相邻（2 组）的情况。
- 客户端运行在沙箱里无法实测（GLFW/GLX 创建上下文失败）；只验证了逐版本编译和纯逻辑测试。

## 贡献

见 [CONTRIBUTING.md](CONTRIBUTING.md)。欢迎 issue 和 PR。

## 许可证

GPL-3.0-only。完整文本见 [LICENSE](LICENSE)。
