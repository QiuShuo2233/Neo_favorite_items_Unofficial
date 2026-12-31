# 扩展饰品槽与第三方接入

适用于 Forge / Cleanroom 1.12.2 的 2.0.0-dev 本地增量候选。本轮以七星 R19 的 016CD113… 源码为参考。BUILD.md 的构建要求和 ROUND18.md、ROUND19.md 的历史说明仍适用。新结果以本次交付验收报告为准。

## 范围

Baubles 由当前佩戴者的真实能力实例和运行时索引识别。饰品类型、物品 ID、槽位图标、屏幕位置及其显示顺序都不决定锁位。标准 SlotItemHandler、已知 Forge 范围包装和组合包装会换算至实际库存。前 22 格继续走原 41–62 锁位，新增格另存。原手提包和卡座范围不变。没有增加按饰品类型维护的白名单。

新增槽遵循既有扩展库存的固定锁和全局动作规则。普通玩家库存原有单槽覆盖不变。手持穿戴还要通过来源 RIGHT、USE 和目标 RIGHT。锁空格能否放入与是否允许执行动作分别判定。Shift 按 SHIFT 独立处理。禁止候选只跳过这一格。收藏跟随仍限原来能确认的玩家背包迁移。

## 独立饰品栏

在模组双方的 common 初始化阶段注册一次。建议通过可选依赖隔离 NFI 接口引用，未安装或旧版没有该类时不加载适配类。接口位于 mycraft.yuyears.neofavoriteitems.legacy.AccessorySlots。下面的 GearProvider 代表接入模组自己的能力查找函数。

```java
AccessorySlots.register("example:wardrobe", player -> GearProvider.inventoryOf(player));
```

- 函数返回当前玩家实际的 IItemHandler 或 IInventory。不要保留玩家、菜单、世界或临时包装。无此能力时返回 null。该函数在候选选择和绘制时调用，需要轻量、只读。
- 每个库存使用唯一且稳定的命名空间标识，最长 64 个 ASCII 字符。端间注册顺序可以不同。稳定身份由标识和底层逻辑索引组成。若模组会重排逻辑编号，应提供稳定的映射视图或另做迁移。不要将旧标识用于不同语义的库存。
- 支持最多 255 个额外注册来源，每个来源索引 0–65535。每位玩家可同时保存 256 个扩展锁，原有 22 个饰品锁不计入。达到上限会拒绝新增并记录。未安装的提供者对应数据保留，不转配其他库存。
- 任何通过标准槽和容器处理的操作仍保留原生校验。对于绕开标准槽的私有右键、私有快捷转移或自有封包，提供者需要在真正扣物之前使用下面的判定，服务端必须重新核验。注册库存本身无法拦截任意私有字段直接改写。
- canEquip 和 canQuickMove 仅用于已注册库存或 Baubles 的真实候选。canQuickMove 还支持玩家原生背包。未知身份返回 false。isLocked 表示当前实际保护状态，包含临时绕过的影响。不要用 isLocked 取代动作校验。

```java
// wearable 是真实库存，i 是其稳定逻辑号，hand 是实际来源。
// 此前仍要确认原生可穿戴、容量以及替换旧物的完整去向。
if (!AccessorySlots.canEquip(player, hand, wearable, i, incoming)) continue;
// 调用模组自身的真实装备逻辑，成功后才扣减来源。

// 示例为从玩家槽快捷移入已注册饰品栏。
if (!AccessorySlots.canQuickMove(player, player.inventory, from, incoming, false)) return;
for (int dst : nativeCandidates) {
    if (!AccessorySlots.canQuickMove(player, wearable, dst, incoming, true)) continue;
    // 原生算法按实际接受数量提交。仍需执行原生类型、容量和提取条件。
}
```

## 存储及协议

扩展数据写在原玩家记录旁的 .accessories 文件。仅含版本、来源标识、槽号和校验信息，不恢复物品。复用同目录原子替换和 .bak 回退。备份、迁移时请将相关文件一并保留。原 .v15、服务器 .bin 以及策略位布局未变。服务器存储开关沿用原规则。

新服务器在创造能力响应中附带独立能力位 8。客户端确认后才在原锁同步消息尾部加入有界扩展快照，按连接重置，服务端收到该格式后才回送扩展。未协商的旧端保持旧消息格式。连接到旧配对服务端时拒绝新建扩展锁，原有本地扩展标记不等于服务端保护。客户端单装只提供本地可识别路径保护。第三方提供者应当双端配套，NFI 能力协商只确认协议，不能代替第三方能力存在性校验。

## 复验入口

使用 JDK 8、Gradle 8.14.4、既有依赖缓存及独立许可游戏材料。测试驱动只能在全新临时目录运行。NFI_QA_PARENT 指向短路径隔离根，NFI_R19_QA_TAG 和 NFI_R19_TRIAL_TAG 每轮唯一。tools/round19_historical.py、round19_pair.py、round19_forge.py 使用历史夹具目录作为第一个参数。round19_game.py 使用 --resources、--fixtures、--prism、--java、--mode、--runtime。生产 JAR 不包含测试驱动。

- NFI_R19_EXTRA_MODS 指定本机 Botania 的 JAR 文件名。NFI_EXTRA=true 增加扩展槽、双库存、七类原生饰品、嵌套异常和重登专项。NFI_WHEEL_TRIAL=1 独立注入修饰键和滚轮输入。
- NFI_EXTRA_LINK=1 搭配 Forge creative 模式运行反向注册顺序与重连。NFI_LEGACY_SIDE=server 或 client 配合 NFI_LEGACY_JAR 指定 R17，分别用 creative 或 delay 模式。各模式用全新标签。
- 无标签的常规 Forge creative、grave、saves、pair、upgrade 模式沿用原驱动。upgrade 另含 R17。
- tools/round19_perf.py 的参数依次为夹具目录、R18 运行包、新标签，可继续给出 R17 和七星 R19 运行包进行四方对照。
- 打包仍采用已认证 R18 文件清单加显式增量，tools/round19_pack.py 的 --verify 需要 NFI_LOCAL_GRADLE 指向本地 Gradle 8.14.4。
