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

## 多版本

本分支为每个精确版本单独构建 jar，而不是一个 jar 声称兼容全部版本：

| Minecraft | jar |
| --- | --- |
| 1.21、1.21.1、1.21.2、1.21.3、1.21.4、1.21.5、1.21.6、1.21.7 | `oneportal-<版本>-1.0.11.jar` |
| 1.21.8 | 同上（`renderLineBox` 改为手动画线） |
| 1.21.9、1.21.10 | 同上（Fabric 移除世界渲染事件，轮廓改为粒子点线） |
| 1.21.11 | 同上（`Identifier`、新 Camera/渲染、Fabric 新世界渲染事件） |
| 26.1–26.2 | 同上（GLFW 原始输入；Fabric 按键/世界渲染事件已移除，轮廓为粒子点线） |
| 26.3 | 同上（改用 SDL3 输入；轮廓为粒子点线） |

每个版本的 Fabric API 版本见 `versions/versions.json`。

**日常改动只构建 1.21**：

```bash
./scripts/build-1.21.sh
```

只有明确要求“构建全部版本”时才运行 `./scripts/build-all.sh`，或手动触发 GitHub Actions 的 **build-all** 工作流；普通 push/PR 只跑 1.21。

> 26.x 没有 Fabric 按键 API，因此**不再提供任何快捷键**；鼠标/相机射线仍是 512 格，自由相机可用。1.21.9/10 和 26.x 的世界渲染事件被移除，选区轮廓改为**粒子点线**。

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
2. 把该版本对应的 [Fabric API](https://modrinth.com/mod/fabric-api) 和 `oneportal-<版本>-1.0.11.jar` 放进 `mods/`。
3. 只在客户端装也可以使用 `where`；要用 `check`，服务端也要装同一个 jar。

## 使用

1. 主手拿着**烈焰棒**（默认工具；可用 `/oneportal tool` 改成别的物品）。
2. **右键**一个方块 → 记录角 1；**左键**另一个方块 → 记录角 2。
   角 1 会立刻显示**黄色单格框**；两个角都选好后变成**橙色完整 3D 框**。
3. 输入命令：

| 命令 | 说明 |
| --- | --- |
| `/oneportal where`（别名 `/plink where`） | 扫描选区内的下界传送门，计算目标维度里那个“总门”的推荐建造点（需要身处选区维度） |
| `/oneportal check` | 双端检查：每个门当前实际连到哪个目标门、是否只对应一个门，并比较门朝向 X/Z（可跨维度执行） |
| `/oneportal clear` | 清除选区 |
| `/oneportal help` | 列出所有命令及说明 |
| `/oneportal enable` | 启用选区工具 |
| `/oneportal disable` | 禁用选区工具（不再响应选角，现有选区保留） |
| `/oneportal tool [hand\|reset\|<物品ID>]` | 查看或自定义选区工具；`hand` 用主手物品，`reset` 恢复烈焰棒 |

- 门分组按**完整包围盒 + 水平朝向 + 平面坐标**：轴 X 的门必须同一 Z，轴 Z 的门必须同一 X；前后贴着的同朝向门也会算两扇。
- `check` 会同时比较源门和目标门的水平朝向（X/Z）。朝向不一致时链接本身仍然存在，但出口位置会旋转/偏移，因此不会被报告为“完全正确”。
- `where` 会显示选区里门的朝向；如果同时有 X 和 Z 朝向的门，会警告“一个目标门无法同时匹配两种朝向”。
- 朝向来自已加载区块的 `HORIZONTAL_AXIS`。`check` 仍然不会为读取朝向而加载区块；目标门所在区块未加载时轴向未知，此时不会误报朝向错误。
- 潜行 + 右键 = 清除选区。
- 工具开关和自定义工具会保存到 `config/oneportal.json`，重启后保持。
- 游戏内命令、动作栏和检查结果跟随客户端语言；内置 **en_us** / **zh_cn**。
- 手持选区工具时（默认烈焰棒），右键不会触发方块交互、左键也不会破坏方块，两个键都专用于选区（和 Litematica 的工具物品类似）。
- 鼠标按键是**直接轮询原始鼠标状态**的，不依赖原版交互事件；自由相机下也可以用鼠标选。
- 选区射线从**摄像机**（`GameRenderer.getMainCamera()`）发出，范围 **512 格**，所以自由相机下也能选，
  并且不受原版约 4.5 格手长限制；射线仍然只命中已加载区块，不会强制加载。
- 选区是 3D 的，两个角的 Y 都会记录；扫描传送门时严格按选区的 Y 范围过滤。
- **跨维度不会清除选区**：在主世界选好区域后，可以去下界建门，再用 `check` 从下界检查。
  `where` 需要回到选区所在维度（客户端不会跨维度加载区块）；`check` 会把选区维度发给服务端按该维度检查。
- `where` 只扫描客户端**已经加载**的区块；选区里有未加载区块时会**直接报错**而不是给出可能漏门的错误结果
  （本模组不会强制加载区块）。如果只是选区边缘紧邻未加载区块，则给警告（门可能被截断）。
  这时可以缩小选区/靠近加载，或在双端安装时用 `check`。
- `check` 需要服务端也安装本模组，否则会提示“服务器没有安装”。

## 原理（对应 1.21 源码）

下面是本模组计算的依据，全部来自 1.21 反编译源码：

1. `NetherPortalBlock#getPortalDestination` 把实体坐标按 `DimensionType.getTeleportationScale` 缩放：

   ```text
   主世界 → 下界：坐标 × 1/8
   下界 → 主世界：坐标 × 8
   ```

   然后用 `PortalForcer#findClosestPortalPosition(blockPos, bl, worldBorder)` 查找目标门。

2. `findClosestPortalPosition` 的搜索半径是**写死**的：

   ```java
   int i = bl ? 16 : 128;   // bl = 目标维度是下界
   poiManager.ensureLoadedAndValid(level, blockPos, i);
   poiManager.getInSquare(..., blockPos, i, Occupancy.ANY)
       .min(comparingDouble(distSqr).thenComparingInt(getY));
   ```

   - 目标是**下界**：X/Z 方向 ±16 的方形；
   - 目标是**主世界**：X/Z 方向 ±128 的方形；
   - 方形范围**完全不看 Y**；Y 只参与“多个候选门时选最近的那个”的 3D 距离比较。

3. 因为坐标是 8:1 缩放，把目标维度的 ±16 / ±128 换算回源维度，就得到常说的：

   ```text
   主世界里的门：中心跨度 ≤ 256（约 257 格）→ 可共用一扇下界门
   下界里的门：  中心跨度 ≤ 32 （约 33 格） → 可共用一扇主世界门
   ```

   注意这是**方形**范围，X、Z 各自独立；不是圆形半径。

   上面的 257/33 是**按门中心/单个点**的口径。实际上一扇门里的每一格方块都可能是入口，
   所以本模组按每扇门缩放后的完整 footprint 求交：门体越宽，允许的目标范围越小。
   例如一个 257×257、每一格都是门方块的门面，缩放后 footprint 正好 32×32，
   目标门上只有**唯一一个方块**能同时覆盖所有入口（中心处），而不是“中心 ±16 随便放”。

4. 每扇传送门的每一个方块都是 `PoiTypes.NETHER_PORTAL` 的 POI。目标门只要有一个方块落在上述方形内，就会被找到；多个门时再按 3D 距离比远近。

5. **实体坐标 vs 门中心**：原版用的是玩家进入时的实体坐标，不是门的中心。本模组的 `where` 不再只看门中心，而是把每扇门缩放后的完整 XZ footprint 都纳入求交（门里每一格都算可能入口）；`check` 也会在每扇门的 scaled footprint 上取最多 17×17 的 X/Z 网格 × 3 个 Y 层（门底、底+1、门顶）来采样。所以靠近极限或门很大时能提示“站在门的不同位置可能连到不同目标”，也能发现目标门 Y 差过大的情况。

### Y 轴约定

- 选区是 3D 包围盒，扫描/分组/检查都只使用与选区 Y 范围相交的门方块。
- 原版目标门搜索的**资格判定**确实只看 X/Z；但 3D 距离会用 Y 来决定“多扇候选门里选哪一扇”。
- `where` 的目标 Y 取源门底部 Y 的平均值，并夹到目标维度可建高度内（保证 3 格门内空间 + 上下框）；
  如果夹过会提示。`check` 会对每个目标门显示 `⚠ 目标 Y 差 N`（|差| > 16 时）。

### 为什么不会加载区块

- 客户端 `where`：只对 `hasChunk(...)` 为 true 的区块调用 `getChunk`；未加载区块只计数并让命令报错，不请求、不生成。
- 服务端 `check`：
  - 不调用原版 `ensureLoadedAndValid`（它会以 `ChunkStatus.EMPTY` 向区块源要区块）；
  - 通过 `PoiManager.getInChunk` 读取已保存/已加载的 POI 记录，不会创建 `LevelChunk`；
  - 只有 `level.isLoaded(pos)` 为 true 时才调用 `getBlockState` 校验 POI；
  - 不发 portal ticket，不触发传送，不做任何强制加载。
- 读取 POI 时可能从磁盘读对应的 `poi` 区域文件，但不会把区块放进世界、更不会生成地形或 tick。

## 已知限制

- 只支持主世界 ↔ 下界；其它维度会提示不支持。
- 客户端选区限制是 **1024 个 XZ 区块列**（32×32 区块，约 512×512 格），不按 3D 体积限制；Y 方向可以跨全高，
  空 section 会被扫描器跳过（例如 257×257×264 的选区只有 17×17 个区块列，可以正常算）。
- 双端 `check` 服务端另有上限：X/Z 跨度 512、Y 跨度 384。
- `where` 已按整扇门的 footprint（每一格入口）计算，但推荐点仍是几何解；`check` 用网格采样覆盖门内不同站位，超大门的极窄 Voronoi 边界可能采样不到，需要结合 `where` 的严格范围。
- 目标维度的地形/空间无法在不加载区块的前提下检查，所以推荐点只保证**链接几何**成立，不保证那里一定能放下门；推荐 Y 已按目标维度高度和 3 格门体夹过，但仍需确认实际空间。
- 目标维度已有别的门时，新门可能不是“最近的门”；请用 `check` 验证。
- 服务端 POI 是只读快照：如果某个区块从未保存过 POI（例如门刚建好但世界还没保存就异常退出），结果可能偏差。

## 构建

日常只构建 1.21：

```bash
./scripts/build-1.21.sh
# 产物：build/releases/oneportal-1.21-1.0.11.jar
```

只有明确要求全量时才构建 17 个版本：

```bash
./scripts/build-all.sh
```

> 本分支没有配置 `runClient` / `runServer` 开发运行；请在启动器里测试。
> 如果下载依赖慢，可以按需把 `gradle/wrapper/gradle-wrapper.properties` 里的 Gradle 地址换成自己的镜像。

## 目录

```text
src/legacy/main/java/com/oneportal/   1.21–1.21.10 / 26.x 公共源码（modern 另有副本）
  OnePortalMod.java              双端入口：注册 payload + 服务端接收器
  common/PortalBox.java             纯 Java 的方块包围盒
  common/PortalMath.java            纯 Java 的链接范围/推荐点计算（可单测）
  common/PortalGroups.java          把传送门方块按 6 邻接分组成一扇门
  common/PortalScanner.java         只扫描已加载区块（客户端/服务端通用）
  net/CheckRequestPayload.java      C2S：选区 + 源维度
  net/CheckResponsePayload.java     S2C：每个门的检查结果
  server/PortalPoiIndex.java        只读 POI 索引（不加载区块）
  server/ServerPortalCheck.java     双端检查实现
src/legacy7|legacy2|legacy8|legacy9/client/java/com/oneportal/client/  按版本选择的客户端实现
  OnePortalModClient.java        客户端入口（主源码）
  Selection.java                    选区状态（跨维度保留）
  SelectionHandler.java             烈焰棒右键=角1 / 左键=角2 / 潜行右键清除
  SelectionRenderer.java            橙色线框
  OnePortalCommand.java          /oneportal where|check|help|clear|enable|disable|tool
  CheckResultDisplay.java           检查结果排版
src/common/resources/fabric.mod.json  模组元数据（processResources 展开版本）
```

## 验证

- `./scripts/build-1.21.sh` → BUILD SUCCESSFUL，产出 `build/releases/oneportal-1.21-1.0.11.jar`。
- `common/PortalMath` 有独立的纯 JDK 断言测试（`tools/MathCheck.java`），覆盖 257/33、整扇门 footprint（含 257×257 门面只剩单点）、Y 建议和推荐点：

  ```bash
  javac -d /tmp/plmathcheck \
    src/legacy/main/java/com/oneportal/common/PortalBox.java \
    src/legacy/main/java/com/oneportal/common/PortalMath.java \
    tools/MathCheck.java
  java -cp /tmp/plmathcheck MathCheck
  ```

- 专用服务器 + RCON 实测过扫描/求解/服务端检查（临时测试命令，已从交付代码移除）：
  - 1/2/3 扇门分别正确计数，跨度 24 可行、36 不可行；Y=64 与 Y=100 的门在各自 Y 选区中正确过滤，合并选区时目标 Y=82。
  - 两个主世界门分别连到 `(1,64,0)` 和 `(37,64,1)` → `distinct=2`，判定串门；
  - 只框选其中一扇门的一个方块 → 仍能恢复整扇门的包围盒并得到同一个目标门。

## 贡献

见 [CONTRIBUTING.md](CONTRIBUTING.md)。欢迎 issue 和 PR。

## 许可证

GPL-3.0-only。完整文本见 [LICENSE](LICENSE)。
