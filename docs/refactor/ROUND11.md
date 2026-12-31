# 第十一轮 · 全局规则与单槽设置

## 使用方法

按 F8 进入「全局规则」。在「点击、拖动与换位」里，快捷换位、副手交换、单个丢弃、整组丢弃各自选择允许或禁止。全新配置四项默认禁止。旧存档沿用原来的个人权限和单槽选择。更新前请备份，实例内只留一个 NFI 运行包。

空光标按住收藏键右击已锁定的玩家槽位。在「设置范围」点「编辑全局」，改完点「返回单槽」。标为「全局-允许」或「全局-禁止」的项目直接显示当前全局草稿。单独选择「允许」「禁止」的项目保持不变。点击「跟随全局」清除该格独立设置和物品记忆。应用一次同时保存两层修改，关闭可放弃未应用的权限修改。恢复默认针对当前查看的范围。

服务端规则页的「个人锁定规则」直达同一份全局草稿。「管理员 · 联机强制限制」保留原来的服务器开关，联机禁止优先于玩家权限。管理端换位涵盖数字键和副手，丢弃涵盖单个和整组，点击涵盖左键、右键和双击，快速移动和 Shift 点击都可以限制快速转移，拖拽限制拖动。服务器独立的空格规则、绕过键可用性和保存方式仍各自生效。

## 改动与兼容

第十轮截图组合见 tests/round11-before.txt。单人世界的服务器 preventSwap 与玩家 SWAP 选项各有自己的存储。直接把服务器开关写回玩家权限会覆盖已有的单独选择。新版将玩家编辑入口指向同一 Policy，继续使用原位序、存档和网络格式，保留管理员规则。没有把旧版两个合并开关批量写入四个个人权限。

配置页根据当前范围重建控件，从同一份全局草稿计算单槽标签。保存时合并已编辑的全局和当前槽位，保留其他槽位的实时数据。未改动服务端协议、整理器注入和创造模式换位协议。按键默认左 Alt、F8、Tab，保留用户键位。

## 验证范围

- 在 Minecraft 实例里由测试模组驱动控件、游戏事件、按键状态和容器操作。包含同屏切换范围、预览、独立允许和禁止、应用、取消、重置、双端强制限制、重新进世界、重新加载草稿、同一游戏刻应用后按 Q、连续切换六个箱子、创造和生存丢弃、箱子和终端回归。仅客户端安装无法约束未安装模组的远端服务器。
- 最后十项按 tests/option-checks.json 登记。音量验证滑块和重读值，不做听感判定。长按通过模拟按键和计时验证 750 ms。叠加、拖动、记忆检查实际库存上的权限与匹配函数，容器转换检查 Forge 饮用事件，耐久检查增强档服务端绑定的物品，服务器三项检查切换与同步。没有逐个测试所有物品与所有交叉组合。
- Cleanroom 使用 AE2S 1.1.3 和 1.2.5。BogoSorter 在双端普通及包装槽位各连续整理五次，核对锁格 NBT、总量和未锁定物品。保留 AE 双向批量移动、配方取材、双击收集和空锁格检查。Forge 复测 Quark 和 Inventory Tweaks。后者调用原生补货处理器，先验证唯一锁定来源不动，再增加三块未锁定石头验证可正常补货。仅在隔离实例执行，完整新星工程、无线终端实机与公网延迟未测。
- 测试详情保存在 tests/round11-results.txt、round11-options.txt、round11-hooks.txt。ASM 报告 COVERAGE 后包含主动删除方法的负向测试。

## 复测

按 BUILD.md 准备本地依赖及独立游戏测试目录。使用 JDK 25 准备测试，NFI_TEST_JAR 指向已构建的 JAR，NFI_OPTIONS_ROUND 设为 11。以下命令从隔离工程父目录执行。不要使用自己的世界，测试会改写物品、配置与测试世界。

~~~text
python gradle-project/tools/prepare_checks.py
python run-blend.py blendf2 170
python run.py blendlegacy 170
python run-nova.py blendnova 225
python gradle-project/tools/check_game.py gradle-project/tests/round11-results.txt 87 343 51
python gradle-project/tools/prepare_eleven.py
python gradle-project/tools/options-run.py solo remote only
# 记下 latest-opts.txt 的目录，再用 PowerShell 单跑快速切换测试
$env:NFI_RAPID="1"
python gradle-project/tools/options-run.py solo
Remove-Item Env:NFI_RAPID
python gradle-project/tools/check_eleven.py <原测试父目录> <快速切换父目录>
~~~

已结案的配置验证不要重复传入 --record。
