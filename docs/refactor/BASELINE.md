# 1.12.2 维护基线

基准取自 QiuShuo2233/Neo_favorite_items_Unofficial 的 ba0ff6b，发行标签 v1.12.2-1.5.3。JAR SHA-256 为 0737526372090A84AF4180CC9E3E3BB96788E292FAEF3BA56EEDFFABFCD127FE。标准 Forge 14.23.5.2860 和 Cleanroom 共用一个 Java 8 模组，ID 为 neo_favorite_items。参考 beipuo 的 1.12.2-clr 分支 d4ebd19。构建步骤见 ../../BUILD.txt。

## 需要保留的行为

- 左 Alt 加左键收藏，拖动批量标记，配合右键配置单槽。左 Ctrl 临时绕过，安装 BogoSorter 时默认改为分号和右 Ctrl。配置入口按 Nfi.init 的 F8。
- 支持空格、耗尽记忆、严格匹配、三档库存防护和三种绕过方式。手动补入同类默认禁止，地面拾取同类默认允许。单槽有继承、允许、禁止三态，双端遵守服务端强制项。
- 默认固定位置。可选择跟随允许的背包内整组移动，携带单槽设置和指纹。拆分保留起点。处理点击、拖动、快捷栏、双击、掉落、整理、批量转移、消耗、补货、耐久、配方书、流体及能量。多层标记、贴图、HUD、颜色、动画、音效、手提包卡座和死亡处理分别可配。
- 客户端 config/NFI 下的 client.properties 管理 guard、drop、hud、empty、sound、style、syncBogoSingleplayer。client/logic.toml、client/rendering.toml 和 server/server-rules.toml 的键表见附录。server/protection.properties 存 persistent、death。个人默认策略在 client/defaults.bin。自定义资源在 NFI Assets，报告在 diagnostics。
- slots 下以世界或服务器及玩家标识派生的 .txt 和 .txt.v15 保存本地记录，手提包按包、存储卡及页分开。世界 data/nfi/<uuid>.bin 为服务端记录。二进制格式含 0x4e464915、64 位收藏、策略、CRC32，读入长度 16 至 8192 字节。临时文件替换、备份 .bak、损坏隔离和旧文本导入均须保留。
- 槽位 0–8 快捷栏，9–35 背包，36–39 护甲，40 副手，41–95 手提包页，96–117 饰品，118–121 卡座。玩家与饰品共用一个位图，包和卡座用另一个位图。游标只在跟随计算内部临时编号。
- nfi_lock_v2 的 0 号消息包括两个位图、窗口、页、标志、修订号、可选包 UUID、策略，上限 4096 字节。策略为 tier、match、bypass、delay、handy、trace、全局位及 41 组允许位、禁止位、可选 64 字节指纹。动作位次按 Policy.Action 固定，28–30 位为迁移、报告与严格模式标记。1 号消息为 3 字节查询、16 或 17 字节规则，能力 1 支持 AE2S 转出，3 支持转入。编辑需服务端权限。按连接检查修订号及配对。

## 已识别的误拦截风险

- 单端 BogoSorter 遇到任意锁格即拒绝多数请求，包含操作范围外的锁格。
- 空格按下时部分普通点击按全容器检查。自动整理的允许规则在不同整理器中生效范围不同。客户端和服务端各自维护相似的目标循环。
- 已知配对的标准合并可以跳过锁格。缺少可过滤路径的自定义写入仍需保守处理。拒绝动作和跳过候选的语义应分别测试。
- 本次隔离环境覆盖范围见 TEST_MATRIX.md。旧环境的历史记录只作为补充。

## 1.5.3 ASM 方法基线

计数单位是匹配的方法。一次方法匹配可包含多个注入点。未加载类的数量为源码预期，具体重载以安装版本为准。

| 目标 | 方法 | 预期 | 实测 |
|---|---|---:|---:|
| yalter.mousetweaks.Main | onMouseInput | 1 | 1 |
| ae2.util.inv.PlayerInternalInventory | setItemDirect | 1 | 1 |
| vazkii.quark.base.handler.SortingHandler | sortInventory | 1 | 1 |
| vazkii.quark.base.handler.DropoffHandler$Dropoff | insert | 1 | 未观测 |
| vazkii.quark.management.feature.FToSwitchItems | switchItems | 1 | 1 |
| vazkii.quark.base.network.message.MessageChangeHotbar | swap | 1 | 1 |
| invtweaks.InvTweaksHandlerSorting | sort | 1 | 1 |
| invtweaks.container.DirectContainerManager | move moveSome getFirstEmptyIndex | 3 | 3 |
| invtweaks.container.MirroredContainerManager | move moveSome getFirstEmptyIndex | 3 | 3 |
| ae2.api.inventories.InternalInventory | insertItem extractItem | 2 | 2 |
| net.minecraftforge.items.wrapper.InvWrapper | insertItem extractItem setStackInSlot | 3 | 3 |
| net.minecraft.item.ItemStack | attemptDamageItem setTagCompound | 2 | 2 |
| net.minecraftforge.energy.EnergyStorage | receiveEnergy extractEnergy | 2 | 未观测 |
| net.minecraftforge.fluids.capability.templates.FluidHandlerItemStack | drain drain fill | 3 | 未观测 |
| forestry.storage.PickupHandlerStorage | topOffPlayerInventory | 1 | 未观测 |
| net.minecraft.entity.item.EntityItem | onCollideWithPlayer | 1 | 1 |
| net.minecraft.entity.player.InventoryPlayer | addResource dropAllItems storeItemStack add storePartialItemStack placeItemBackInInventory | 6 | 6 |
| net.minecraft.inventory.Container | slotClick mergeItemStack | 2 | 2 |
| fi.dy.masa.enderutilities.inventory.container.base.ContainerEnderUtilities | mergeItemStack | 1 | 未观测 |
| com.cleanroommc.bogosorter.ShortcutHandler | moveAllItems moveItemStack dropItems | 3 | 3 |
| com.cleanroommc.bogosorter.common.network.NetworkHandler | sendToServer | 1 | 1 |
| com.cleanroommc.bogosorter.common.network.CHotbarSwap | executeServer | 1 | 1 |
| com.cleanroommc.bogosorter.common.refill.RefillHandler | handleRefill | 1 | 1 |
| com.cleanroommc.bogosorter.common.sort.SortHandler | getSortableSlots | 1 | 1 |
| net.minecraft.client.multiplayer.PlayerControllerMP | windowClick sendSlotPacket | 2 | 2 |
| net.minecraft.client.gui.inventory.GuiContainerCreative | handleMouseClick | 1 | 1 |
| net.minecraft.network.NetHandlerPlayServer | func_194308_a processClickWindow processCreativeInventoryAction processPlayerDigging | 4 | 4 |
| appeng.container.AEBaseContainer | doAction | 1 | 未观测 |
| ae2.container.AEBaseContainer | doAction getQuickMoveDestinationSlots | 2 | 2 |
| ae2.client.gui.AEBaseGui | handleMouseClick | 1 | 1 |
| appeng.client.gui.AEBaseGui | handleMouseClick | 1 | 未观测 |
| fi.dy.masa.enderutilities.item.ItemHandyBag | performGuiAction | 1 | 未观测 |
| fi.dy.masa.enderutilities.gui.client.base.GuiEnderUtilities | handleMouseClick | 1 | 未观测 |

## 参考配置键表

取自隔离配置，具体值以该实例为准。图层可重复。

### client/logic.toml

- `[feedback]` feedbackPitch, feedbackSound, feedbackVolume, playSoundFeedback, showVisualFeedback, uiTheme

### client/rendering.toml

- `[profile.locked]` allowOverflow, anchor, clipToSlot, color, colorMode, height, materialId, materialMode, offsetX, offsetY, opacity, opacityBehavior, rotationDegrees, scale, style, width, zIndex
- `[profile.bypass]` allowOverflow, anchor, clipToSlot, color, colorMode, height, materialId, materialMode, offsetX, offsetY, opacity, opacityBehavior, rotationDegrees, scale, style, width, zIndex
- `[profile.lockable]` allowOverflow, anchor, clipToSlot, color, colorMode, height, materialId, materialMode, offsetX, offsetY, opacity, opacityBehavior, rotationDegrees, scale, style, width, zIndex
- `[profile.unlockable]` allowOverflow, anchor, clipToSlot, color, colorMode, height, materialId, materialMode, offsetX, offsetY, opacity, opacityBehavior, rotationDegrees, scale, style, width, zIndex
- `[[profile.locked.layers]]` allowOverflow, anchor, clipToSlot, color, colorMode, height, materialId, materialMode, offsetX, offsetY, opacity, opacityBehavior, rotationDegrees, scale, style, width, zIndex
- `[[profile.bypass.layers]]` allowOverflow, anchor, clipToSlot, color, colorMode, height, materialId, materialMode, offsetX, offsetY, opacity, opacityBehavior, rotationDegrees, scale, style, width, zIndex
- `[[profile.lockable.layers]]` allowOverflow, anchor, clipToSlot, color, colorMode, height, materialId, materialMode, offsetX, offsetY, opacity, opacityBehavior, rotationDegrees, scale, style, width, zIndex
- `[[profile.unlockable.layers]]` allowOverflow, anchor, clipToSlot, color, colorMode, height, materialId, materialMode, offsetX, offsetY, opacity, opacityBehavior, rotationDegrees, scale, style, width, zIndex

### server/server-rules.toml

- `[general]` allowItemsIntoLockedEmptySlots, autoUnlockEmptySlots, lockEmptySlots
- `[lockBehavior]` allowBypassWithKey, preventClick, preventDrag, preventDrop, preventQuickMove, preventShiftClick, preventSwap
- `[slotBehavior]` moveBehavior
- `[deathBehavior]` preserveLockedSlotContents
- `[debug]` enabled

## 策略位次与动作

- 0 LEFT 左键取放
- 1 RIGHT 右键取放
- 2 DOUBLE 双击收集
- 3 DRAG 拖动
- 4 SHIFT 快速转移
- 5 SWAP 快捷换位
- 6 OFF 副手交换
- 7 DROP 单个丢弃
- 8 THROW 整组丢弃
- 9 STACK 手动同类叠加
- 10 PICK 地面拾取同类
- 11 SORT 自动整理
- 12 REFILL 自动补货
- 13 EXTRACT 自动抽取
- 14 PLACE 放置方块
- 15 FOOD 食用和饮用
- 16 USE 右键使用
- 17 ATTACK 攻击
- 18 BREAK 挖掘
- 19 CRAFT 配方书取材
- 20 DURABILITY 耐久消耗
- 21 POWER 被动供电
- 22 CHARGE 自动充电
- 23 FLUID 流体操作
- 24 DATA 内部数据写入
- 25 CONVERT 容器转换
- 26 MEMORY 耗尽后记忆
- 27 BYPASS 临时绕过
