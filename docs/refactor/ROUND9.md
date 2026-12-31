# 第九轮 · AE 合成终端配方填充取材

沿用 2.0.0-dev、旧配置及 CRAFT 位。客户端与服务端请安装同一构建。正式版 1.5.3 保持原样。

## 复现与修复

第八轮在 AE2S 1.1.3、HEI 4.38.1 的 ME 合成终端中制作石质压力板。锁定槽有 2 块石头，其余背包和 ME 均没有石头。服务端确认已锁定并禁止取材，填充后锁格仍由 2 变为 0，合成格由 0 变为 2。见 tests/round9-before.txt。

工作台使用 StandardRecipeTransferHandler。终端使用 CraftingRecipeTransferHandler、CraftingHelper 和 FillCraftingGridFromRecipePacket。后者直接读取玩家背包、生成 PlayerTake 并扣料，绕开了第八轮保护的标准材料源。

- 在 ContainerCraftingTerm.findMissingIngredients 和临时配方统计 getMissingInputsOnClient 中扩展 AE 自有排除条件。只过滤禁止 CRAFT 的具体玩家槽位。
- AE 的双参数缺料提示默认把加号重新启用。终端使用其三参数重载，在未满足且不可合成的材料匹配受保护物品时禁用按钮，保留 AE 自带的高亮与提示。
- 在 growIngredientFromPlayerPlan 制定计划时过滤候选，canApplyPlayerTakes 在 ME 实际提取前再次按当前权限检查。若有被禁止的计划槽位，使用 AE 自带的越界拒绝路径。
- 1.2.5 允许原生部分填充。普通计划仍缺少与受保护物品匹配的材料时返回空计划。临时配方与已有自动合成请求保留 AE 的处理，玩家来源仍逐格过滤。未改动网络来源、原生退料和空格快捷键。
- 仅客户端安装时可以本地提示缺料。若远端自行重新选材，客户端无法强制它遵守锁定规则。

## 验收记录

配置与钩子分别见 tests/round9-options.txt、tests/round9-hooks.txt，游戏断言见 tests/round9-results.txt。三组隔离测试使用同一运行时 JAR。未使用原存档。

| 环境 | 实测入口 | 通过数 |
| --- | --- | ---: |
| Forge 1.12.2 | 常规库存、整理、转移、拾取等回归 | 83 |
| Cleanroom、AE2S 1.1.3、HEI 4.38.1 | 真实终端 GUI、配方布局、按钮初始化和传输入口，工作台、玩家 2×2、AE 转移及其他兼容 | 321 |
| Cleanroom、AE2S 1.2.5 | 实体合成终端，直接走 CraftingHelper 发包与服务端处理，另含原生转移回归 | 51 |

1.1.3 用 HEI 的传输方法触发加号，未模拟物理鼠标。用例 0、2 还在按钮禁用时独立强制发送原生填充请求。1.2.5 未安装 HEI。两个版本均核对服务端锁格、其他石头数量、合成格和 ME。批量测试使用 HEI 的最大填充标志，AE 仍按一次配方填入两块。

| 用例 | 初始条件（除说明外均锁石头 2） | 期望结果 |
| --- | --- | --- |
| 0 | 无其他来源 | 锁 2，合成格 0 |
| 1 | 未锁 2 | 使用未锁 2 |
| 2 | 未锁 1，尝试请求缺料合成，无可用样板 | 锁 2，未锁 1，合成格 0 |
| 3 | ME 有 2 | 使用网络 2 |
| 4 | ME 有 1，未锁 1 | 各取 1 |
| 5、9 | 单槽允许，兼容档和增强档 | 锁格按授权供料 2 |
| 6 | 未锁 6 | 锁格 2，未锁剩 4，合成格 2 |
| 7 | 全局允许，单槽禁止，未锁 2 | 仅使用未锁 2 |
| 8 | 背包满，合成格原有 3 泥土，ME 有 2 石头 | 3 泥土退入 ME，2 石头进入合成格 |
| 10 | 仅 1.2.5，锁泥土 2，未锁石头 1 | 保留原生部分填充 1 |

两版本均额外检查了提交前允许及拒绝，以及模拟可用样板时的真实计划生成。自动合成服务只模拟 getFuzzyCraftable，核对生成 2 份请求且没有玩家取材。未搭建完整合成 CPU 生产线。无线合成终端两版本均继承 ContainerCraftingTerm，HeiPlugin 也注册相同处理器，已核对字节码，未进行无线连接实测。旧 AE2 UEL 0.56.7 的 PacketJEIRecipe 使用独立网络提取路径，未做终端实测。独立 JEI、NEI、特殊机器和完整新星工程仍需专项验证。

## 抽测及复现

从未通过的配置中预抽十项，CRAFT 单独复验。声音反馈和音高核对 Forge 收到的声音事件，裁剪和透明度核对重载后绘制命令，快捷栏标记核对开关和重读。临时绕过使用测试按键状态与长按计时。手提包使用 Ender Utilities 0.7.15 的实际容器与存储卡。食用、饮用触发使用事件，拾取使用背包插入。死亡保护在单人和双端运行服务端掉落过滤、保留物品的克隆回调，未覆盖完整重生和离线恢复。仅客户端验证无服务端设置权限。结果为单人 30、双端 27、仅客户端 25、专服回调 3 组。配置累计 43/63。

按 BUILD.md 准备 JDK 8 离线构建及 JDK 25 测试环境。以下命令从具备本机依赖和启动器的隔离测试父目录执行。NFI_TEST_JAR 指向运行时 JAR，NFI_BAG_JAR 指向 Ender Utilities 0.7.15，NFI_OPTIONS_ROUND 设为 9。游戏测试模组会改变临时背包和世界，只能在隔离环境使用。

~~~text
python gradle-project/tools/prepare_checks.py
python run-blend.py blendf2 145
python run-nova.py blendnova 190
python run.py blendlegacy 165
python gradle-project/tools/check_game.py gradle-project/tests/round9-results.txt 83 321 51
python gradle-project/tools/prepare_nine.py
python gradle-project/tools/options-run.py solo remote only
python gradle-project/tools/check_nine.py <本轮三组配置测试的父目录>
~~~

第九轮抽测已结案，复跑时不要加 --record。规则矩阵 11758 条，ASM 检查 69 条，覆盖 42 个目标和 57 份类文件。COVERAGE 后的错误和警告是有意移除方法的负向测试。
