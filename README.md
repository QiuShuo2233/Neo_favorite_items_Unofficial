# Neo Favorite Items · Neo 物品收藏

**Minecraft 1.12.2 · Forge / Cleanroom · 2.0.0 · `neo_favorite_items`**

下矿回来，想把一背包矿石送进 ME 网络，又怕把镐子、饭盒和无线终端一起存进去？按住 **左 Alt**，用鼠标左键点一下想留下的物品所在的格子。下次批量转移时，受保护的格子会留在背包里，其他物品照常转移。

收藏的是**槽位**。你可以给工具留一个固定位置，也可以收藏一个空格，留给下一次出门要带的装备。每种操作都能单独设规则，比如允许吃掉快捷栏里的食物，同时禁止按 Q 把整组食物丢出去。

[下载 2.0.0](https://github.com/QiuShuo2233/Neo_favorite_items_Unofficial/releases/tag/v1.12.2-2.0.0) · [默认按键](#controls) · [模组兼容](#compatibility) · [设置与联机](#settings) · [反馈问题](https://github.com/QiuShuo2233/Neo_favorite_items_Unofficial/issues)

**English** — An unofficial Forge 1.12.2 port of Neo Favorite Items. Mark inventory slots with **Left Alt + left-click** to keep tools, food and equipment in place during sorting and bulk transfers. Press **F8** to configure individual actions, visual markers and server rules. Install the same runtime JAR on both sides for synchronized protection.

## 安装与上手 · Getting started

1. 从发布页下载 `neo_favorite_items-1.12.2-forge-2.0.0.jar`，放进游戏目录的 `mods` 文件夹。升级时移出旧版 JAR，源码 ZIP 无需安装。
2. 打开背包，按住左 Alt，依次划过想保留的工具和补给。再次点击已收藏的格子可以取消收藏。
3. 打开箱子，试着用 Shift 点击受保护的工具，再点击旁边的材料。按 F8 可以分别调整这两类物品的操作权限。

<a id="controls"></a>

## 默认按键 · Controls

| 想做什么 | 默认操作 |
| --- | --- |
| 收藏或取消收藏 | 左 Alt + 鼠标左键 |
| 连续标记多个格子 | 按住左 Alt 和鼠标左键拖过槽位 |
| 调整一个玩家背包格的规则 | 清空鼠标上的物品，左 Alt + 右击已收藏的格子 |
| 临时绕过个人锁定 | 在规则允许时按住 Tab |
| 打开模组设置 | F8 |

按键可以在 Minecraft 的「选项 → 控制」中修改。旧配置或整合包可能保留不同绑定，发生冲突时以控制列表为准。

![背包与快捷栏中的收藏标记](docs/images/inventory-locking.png)

> 本页图片来自此前版本的实机记录，用于说明操作效果。2.0.0 的默认按键和选项以当前游戏界面为准。

## 可以保护哪些操作？ · Features

| 你的需求 | 可以怎样设置 |
| --- | --- |
| 工具照用，整理时留在原位 | 允许主动使用，限制丢弃、Shift 快移和数字键换位 |
| 火把可以自动补充，不想手动塞入 | 分别设置地面拾取和手动同类叠加 |
| 给装备预留空格 | 单独决定能否填入空槽，以及能否通过右键穿戴 |
| 双击收集材料，留下一组备用 | 限制从收藏格提取，继续收集其他允许的物品堆 |
| 配方书不要拿走备用材料 | 调整配方取材规则，也可以为特定玩家格单独设置 |
| 想一眼看到锁了哪些格子 | 调整标记样式、颜色、透明度、图层、快捷栏显示和提示音 |

**单槽规则**有继承、允许和禁止三种选择。比如全局禁止 Shift 快移，但经常需要把某一格的建筑材料存进箱子，就可以只给那一格放行。联机时仍须遵守服务器的强制限制。

| 全局锁定规则 | 单槽设置 |
| --- | --- |
| ![全局锁定规则](docs/images/lock-rules.png) | ![单槽配置](docs/images/slot-settings.png) |

### 饰品栏与自定义槽位 · Accessories

戒指、腰带、护符都按实际佩戴位置识别。整合包扩充 Baubles 槽位后，新增位置也能按槽位收藏，无需逐个登记饰品名称。原有 22 格沿用旧记录，新增格按库存来源和槽位编号分别保存。

例如，两个独立饰品栏都存在第 1 格，收藏其中一格不会同时锁住另一栏的第 1 格。扩展格使用全局动作规则，每名玩家最多可同时收藏 256 个扩展格。

独立饰品栏需要在双端注册实际库存。自行发包或直接扣除物品的穿戴逻辑还需要在扣物前检查权限。整合包和模组作者请参阅[第三方接入说明](docs/refactor/ACCESSORY_SLOTS.md)。

<a id="compatibility"></a>

## 整理与批量转移 · Compatibility

在支持的容器里，模组会分别判断物品能否从来源取走、能否放进目标格。遇到受保护的格子，批量操作会继续寻找其他可用位置。

| 模组或场景 | 保护范围 |
| --- | --- |
| 原版背包、箱子与通用容器 | Shift 快移、拖拽、双击收集、数字键交换、丢弃 |
| 创造模式物品目录 | 单独判断快捷栏目标能否被模板替换，普通背包换位仍检查交换双方 |
| Quark、Inventory Tweaks、Inventory Bogo Sorter | 整理时跳过受保护的玩家格，处理已适配的批量移动和快捷栏交换 |
| Mouse Tweaks | 滚轮转移和拖动时过滤受保护的格子 |
| AE2 UEL、AE2 Supergiant | 终端玩家背包区域的批量存入与转移 |
| 匠魂与 Mantle | 使用共享容器合并逻辑的机器槽位转移 |
| Ender Utilities | Handy Bag 包内槽位、存储卡及相关整理操作 |
| Forge Item Handler | 对可识别的插入和提取执行权限检查，区分容量模拟与实际移动 |

**AE2 便携存储示例**　对照下图的玩家背包区域，普通物品已转入存储，带标记的物品仍留在原位。

| 批量存入前 | 批量存入后 |
| --- | --- |
| ![转移前的玩家背包](docs/images/ae-transfer-before.png) | ![转移后的玩家背包](docs/images/ae-transfer-after.png) |

<a id="settings"></a>

## 设置与联机 · Configuration

- **单人游戏**中，客户端和集成服务器共同处理收藏操作。
- **仅客户端安装**时，提供本地操作保护。服务器或其他模组直接修改库存时，客户端无法保证拦截。
- **客户端和服务器都安装**时，建议使用相同版本，以同步收藏状态和规则。旧端没有协商扩展能力时，不能新增扩展锁。

日常调整优先使用 **F8**。需要分发整合包配置时，可在游戏目录的 `config/NFI/` 下找到这些文件。

| 文件 | 用途 |
| --- | --- |
| `client/rendering.toml` | 收藏标记与渲染样式 |
| `client/logic.toml` | 客户端操作反馈和界面设置 |
| `server/server-rules.toml` | 服务器规则和限制 |

升级前请备份存档与配置。迁移扩展饰品收藏记录时，请一并保留 `.accessories` 及其 `.bak` 备份。特殊死亡流程、私有网络操作和直接修改库存的模组可能需要额外适配。

## 构建与反馈 · Development

使用 JDK 8，在工程根目录执行 `gradlew.bat clean test reobfJar verifyJar`。依赖、映射和产物说明见[构建指南](BUILD.md)。

[提交问题](https://github.com/QiuShuo2233/Neo_favorite_items_Unofficial/issues)时，请写明模组版本、客户端和服务端安装情况、打开的容器、操作按键，以及操作前后物品的位置和数量。涉及物品消失或重复时，请在存档副本中复现。

## 许可与致谢 · Credits

本项目采用 [GNU GPL-3.0](LICENSE) 许可证。

- **Yuyears** · [NeoFavoriteItems 原作](https://github.com/Yuyears/NeoFavoriteItems)
- **beipuo（北坡）** · [NeoFavoriteItems-Nova 的 1.12.2-clr 分支](https://github.com/beipuo/NeoFavoriteItems-Nova/tree/1.12.2-clr)，为界面和配置设计提供参考
- **QiuShuo** · Forge 1.12.2 非官方移植与维护
