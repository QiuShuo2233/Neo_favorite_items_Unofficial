# Neo Favorite Items — Neo 物品收藏

**面向 Minecraft 1.12.2 的收藏槽位与物品保护模组**

Neo Favorite Items 可以为玩家的背包槽位添加收藏标记。将珍贵工具、常用装备或关键材料锁定后，模组会根据配置拦截可能移动、丢弃或消耗这些物品的操作，并提供可自定义的视觉提示与音效。它也针对经典科技整合包的整理和批量转移进行了适配，让普通物品的管理依然方便。

本项目由 **QiuShuo** 维护，是 Yuyears 原项目的 Forge 1.12.2 非官方移植，界面及配置设计参考了 beipuo 的 Nova CLR 分支，针对旧版 Forge、Cleanroom 和 1.12.2 整合包重新实现了交互保护、批量转移及双端同步。

> **English overview:** An unofficial Minecraft 1.12.2 Forge port of Neo Favorite Items, with configurable inventory slot locks, in-game settings, client/server synchronization and compatibility for common legacy modpack inventory operations.

| 项目 | 信息 |
| --- | --- |
| Minecraft | 1.12.2 |
| 加载器 | Forge 14.23.5.2860 / Cleanroom |
| 当前版本 | 1.12.2-1.5.3 |
| Mod ID | `neo_favorite_items` |
| Java | Java 8 目标字节码，兼容相应 Cleanroom Java 环境 |
| 许可证 | GPL-3.0 |

## 下载与安装

**[获取最新发行版](https://github.com/QiuShuo2233/Neo_favorite_items_Unofficial/releases/latest)**

- [模组 JAR](neo_favorite_items-1.12.2-forge-1.5.3.jar)
- [对应源码 ZIP](neo_favorite_items-1.12.2-forge-1.5.3-sources.zip)

退出游戏，备份存档及 `config/NFI`，将旧版 NFI 从 `mods` 移出，再把新 JAR 放入其中。服务器已安装 NFI 时，建议两端使用同一构建，并核对文件哈希。联机时建议客户端与服务端均升级至 1.5.3。

## 功能概览

### 槽位收藏与交互保护

- 支持快捷栏、主背包、护甲栏和副手的收藏标记。
- 按住收藏键点击或拖动槽位，快速添加、移除或批量设置锁定。
- 独立控制普通点击、双击收集、拖拽、数字键换位、丢弃、Shift 快移等操作。
- 可保护空槽、限制补入物品，并在物品耗尽后记忆其特征。
- 提供兼容、增强、极限三档保护，以及普通绕过、长按防误触、强制死锁三种旁路策略。

![背包收藏标记](https://cdn.jsdelivr.net/gh/QiuShuo2233/Neo_favorite_items_Unofficial@4d18be47a756ad732d92cea5e4a6999624f14d44/docs/images/inventory-locking.png)

### 游戏内配置与个性化

按 F8 打开设置界面，可调整渲染样式、客户端反馈、锁定规则、服务端规则和诊断兼容选项。

- 设置提示样式、颜色、透明度、位置和图层组合。
- 自定义提示音、动画反馈及快捷栏 HUD 显示。
- 悬停选项查看用途，左键向后循环、右键反向循环；应用配置后可以继续调整。
- 对单个锁定槽位独立设置继承、允许或禁止，明确选择优先于个人全局配置，并遵守服务端强制规则。
- F8 → 服务端规则 → 收藏状态移动方式：默认固定槽位，也可选择跟随物品，在允许且能明确识别的背包内整组移动中携带收藏标记与单槽配置。拆分时保留原标记。

| 全局锁定规则 | 单槽配置 |
| --- | --- |
| ![锁定规则](https://cdn.jsdelivr.net/gh/QiuShuo2233/Neo_favorite_items_Unofficial@4d18be47a756ad732d92cea5e4a6999624f14d44/docs/images/lock-rules.png) | ![单槽拾取规则](https://cdn.jsdelivr.net/gh/QiuShuo2233/Neo_favorite_items_Unofficial@4d18be47a756ad732d92cea5e4a6999624f14d44/docs/images/slot-settings.png) |

### 物品使用、拾取与自动化

收藏后仍可以按需要使用工具、武器、食物和科技物品。默认允许常规主动使用，同时提供耐久、自动抽取、配方书取材、充电、被动供电、流体操作等独立选项。

手动同类叠加与地面拾取是两套独立规则。默认禁止手动向锁定物品堆补入同类物品，允许地面同类物品按规则拾取。可在全局或单槽配置中修改。

### 整理与批量转移兼容

| 模组或场景 | 兼容功能 |
| --- | --- |
| 原版及通用容器 | 双向 Shift 快移，过滤受保护的来源及合并候选槽位 |
| Quark / Inventory Tweaks | 整理保护与库存移动过滤 |
| Mouse Tweaks Unofficial | 收藏拖动期间暂停鼠标增强处理 |
| Inventory Bogo Sorter | 整理跳过锁格、批量转移、快捷栏换位保护 |
| Applied Energistics 2 UEL | 玩家背包区域的空格 + 左键转移 |
| Applied Energistics 2 Supergiant | 双向批量转移、插入与提取候选过滤，保留锁定物品 |
| Ender Utilities 0.7.15 | Handy Bag 包内槽位、存储卡及相关整理和转移 |
| Forestry 5.8.2.427 | 地面物品拾取合并候选过滤 |
| Forge Item Handler 及标准科技接口 | 依保护规则处理可识别的提取、插入和部分物品状态变更 |

下面是 AE2S 便携存储的历史隔离实测截图。未锁定物品完成转移，带收藏标记的槽位保持原样。

| 转移前 | 转移后 |
| --- | --- |
| ![AE2S 转移前](https://cdn.jsdelivr.net/gh/QiuShuo2233/Neo_favorite_items_Unofficial@4d18be47a756ad732d92cea5e4a6999624f14d44/docs/images/ae-transfer-before.png) | ![AE2S 转移后](https://cdn.jsdelivr.net/gh/QiuShuo2233/Neo_favorite_items_Unofficial@4d18be47a756ad732d92cea5e4a6999624f14d44/docs/images/ae-transfer-after.png) |

### 单人、联机与数据保存

- 单人游戏由本地客户端及集成服务器参与保护。
- 仅客户端安装时使用本地防护，可为确定安全的批量操作选择智能逐格转移，也可启用严格保护策略。
- 双端安装后可同步锁槽、规则与单槽配置，服务器管理员能够设置基础约束及保存方式。
- 死亡处理可选择遵循游戏规则、保留收藏状态或保留受支持的锁定物品。
- 支持按世界或服务器区分收藏记录，兼容旧版记录迁移；异常日志可自动生成或手动导出。

模组用于降低误操作风险。第三方模组私有协议、直接写入库存及特殊死亡流程的保护取决于实际兼容实现，重要存档请定期备份。

## 默认按键

| 操作 | 普通环境 | 安装 BogoSorter 时 |
| --- | --- | --- |
| 收藏 / 解锁 | 左 Alt + 左键 | 分号键 + 左键 |
| 批量设置收藏 | 按住收藏键并拖动 | 按住收藏键并拖动 |
| 单槽设置 | 收藏键 + 右击已锁定玩家格 | 收藏键 + 右击已锁定玩家格 |
| 临时绕过 | 左 Ctrl | 右 Ctrl |
| 打开配置 | F8 | F8 |

按键可在 Minecraft 控制设置中修改。单槽设置需在鼠标光标没有持有物品时使用。

## 配置与数据

主要配置位于游戏目录下的 `config/NFI/`。

| 路径 | 用途 |
| --- | --- |
| `client/rendering.toml` | 收藏标记、渲染及样式 |
| `client/logic.toml` | 客户端反馈和界面主题 |
| `server/server-rules.toml` | 服务端基础保护规则 |
| `server/protection.properties` | 服务端持久化与死亡模式 |
| `slots/` | 本地收藏、单槽配置及备份 |
| `diagnostics/` | 异常报告及诊断记录 |

双端持久化模式下，服务器玩家数据保存于对应世界的 `data/nfi/`。

## 当前维护版本

**1.5.3 — 通用库存保护、批量转移及收藏跟随**

- 修复有锁定物品时，普通及第三方容器 Shift 双向转移被误拦截的问题。
- 修复 AE2 Supergiant 空格 + 左键/右键批量取出受阻，提升双向转移兼容。
- 区分手动交互与自动化库存操作，先检查保护规则和候选槽位。
- 增强 Forge 与 AE2 库存接口保护，以及 BogoSorter、Quark、Inventory Tweaks 整理兼容。
- 收藏拖动期间暂停 Mouse Tweaks 处理，操作结束后恢复。
- 新增可选收藏跟随模式，保留默认固定槽位行为及单槽配置。
- 参考 beipuo 的 1.12.2-clr 分支（d4ebd19），保留 GPL-3.0 与完整作者署名。

| 隔离测试环境 | 通过 |
| --- | ---: |
| Forge 2860 / Quark / Inventory Tweaks | 50/50 |
| Cleanroom 0.6.13-alpha / AE2S 1.1.3 / BogoSorter / Mouse Tweaks 等 | 122/122 |
| 旧版 Cleanroom / AE2S 1.2.5 | 35/35 |
| 合计 | 207/207 |

上述回归针对升版前相同的维护代码。1.5.3 独立构建的 201 个 JAR 条目均一致，与前一维护构建仅三个条目的版本字符串不同。完整整合包及远端专用服务器尚待实测。

详见 [本次回归记录](tests/blend-results.txt)、[容器与终端测试记录](tests/inbound-results.txt) 和 [1.5.3 构建校验](tests/release-1.5.3-verification.txt)。

## 项目结构

```text
.
├── src/               Java 源码（保护、配置、渲染、网络及兼容）
├── resources/         模组元数据、语言、纹理及资源
├── tests/             隔离环境测试代码和验证记录
├── docs/              项目截图及历史实测说明
├── build.py           构建脚本
├── Srg.java           旧版映射处理
├── manifest.mf        JAR 清单
└── BUILD.txt          构建和测试说明
```

源码中的核心模块包括 `ClickGuard`、`ClickTransformer`、`InventoryHooks`、`InventoryOperation`（操作保护），`FavoriteMove`（收藏跟随），`Policy`、`ServerLocks`、`Vault`（规则、同步及保存），`Sorting`、`Transfer`、`Batch`、`HandyView`（模组兼容），以及配置界面和 Overlay 渲染相关代码。

构建需要支持 Java 8 目标版本的较新 JDK、Python 3 及本地 Minecraft/Forge 依赖。请参照 [BUILD.txt](BUILD.txt) 设置依赖路径和构建参数。游戏及其运行库不随项目分发。

测试源码仅用于独立测试环境，请勿将测试模组加载到正式存档。

## 文件校验

| 文件 | SHA-256 |
| --- | --- |
| 1.5.3 JAR | `0737526372090A84AF4180CC9E3E3BB96788E292FAEF3BA56EEDFFABFCD127FE` |
| 1.5.3 源码 ZIP | `9BB50705A802F5FC3744C6EFD94A9942E0056C6993D2BC662F5344E45FC440C5` |

## 反馈与贡献

欢迎在 [Issues](https://github.com/QiuShuo2233/Neo_favorite_items_Unofficial/issues) 提交 Bug 和兼容反馈。请尽量附上 Minecraft、加载器、相关模组版本、复现操作、单双端安装情况及 NFI 诊断日志。

## 许可与致谢

本项目使用 [GNU GPL-3.0](LICENSE) 许可证。

- **Yuyears** — [NeoFavoriteItems 原项目](https://github.com/Yuyears/NeoFavoriteItems)
- **beipuo** — [NeoFavoriteItems-Nova 的 1.12.2-clr 分支](https://github.com/beipuo/NeoFavoriteItems-Nova/tree/1.12.2-clr)
- **QiuShuo** — 非官方 Forge 1.12.2 移植及维护

