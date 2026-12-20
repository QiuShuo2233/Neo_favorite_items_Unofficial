# Neo Favorite Items — Forge 1.12.2 非官方移植

Minecraft 1.12.2 · Forge · GPL-3.0

**当前版本：** `1.12.2-1.5.2`（Nova Engineering 兼容维护，2026-12-20）

[下载 JAR](neo_favorite_items-1.12.2-forge-1.5.2.jar) · [下载源码 ZIP](neo_favorite_items-1.12.2-forge-1.5.2-sources.zip)

本项目是 [Yuyears/NeoFavoriteItems](https://github.com/Yuyears/NeoFavoriteItems) 的非官方 Forge 1.12.2 移植，参考了 [beipuo 的 1.12.2-clr 分支](https://github.com/beipuo/NeoFavoriteItems-Nova/tree/1.12.2-clr)，当前由 QiuShuo 维护。本项目与原作者无隶属关系。

## 当前构建

2026-12-20 的 Nova Engineering 兼容维护：

- BogoSorter 1.6.4 排序候选格解析与快捷栏交换保护
- BogoSorter 配对快捷键
- AE2 Supergiant（AE2S）区域操作一次性转移
- 包含此前的 Forestry 拾取修复与 AE2 Supergiant 空格转移修复

## 安装

1. 退出游戏，备份存档和 `config/NFI`。
2. 从 `mods` 中移除旧版 NFI，只保留一份 `neo_favorite_items-1.12.2-forge-1.5.2.jar`。
3. 使用 Forge 1.12.2 启动游戏。
4. 联机时客户端和服务端需要使用同一份 JAR。
5. 源码 ZIP、测试代码和本 README 不要放进 `mods`。

## 文件校验

| 文件 | SHA-256 |
|---|---|
| `neo_favorite_items-1.12.2-forge-1.5.2.jar` | `CC3617187A324C8121320A1091508EBEF5609AFA2852BCF779FACC644B84C5E6` |
| `neo_favorite_items-1.12.2-forge-1.5.2-sources.zip` | `4FBE727F743BB5445190D9312A8B8FE191FF0C72DFE23461EB8D6021D6952D6E` |

## 测试摘要

- 环境：Cleanroom 0.6.13-alpha、BogoSorter 1.6.4、AE2 Supergiant 1.1.3、Mouse Tweaks 3.2.1、ModularUI 3.3.0
- Nova 最终 46 项检查：`failures=0`
- AE2 Supergiant 1.2.5 的 35 项回归检查通过
- 测试在隔离的新世界中进行，未修改原实例和存档
- 未验证完整整合包与远程专用服务器

完整测试日志位于源码 ZIP 的 `tests/nova-maintenance-results.txt`。

## 许可与致谢

- 许可：GPL-3.0，详见 [LICENSE](LICENSE)
- 原作：Yuyears — [NeoFavoriteItems](https://github.com/Yuyears/NeoFavoriteItems)
- Nova CLR 分支：beipuo — [NeoFavoriteItems-Nova 1.12.2-clr](https://github.com/beipuo/NeoFavoriteItems-Nova/tree/1.12.2-clr)
- 非官方 Forge 1.12.2 移植：QiuShuo

> 源码 ZIP 内的历史说明文档可能对应较早构建；请以本 README、Release 说明和实际文件 SHA-256 为准。
