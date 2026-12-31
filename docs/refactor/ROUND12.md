# 第十二轮 · 存档和重生保护

## 修复

第十一轮原包在两个锁格间切换保存方式，服务器实时掩码为 3，存档仍为 1。详见 tests/round12-before.txt。原实现只在玩家主动修改时更新文件。重新启用双端持久化时没有下一次修改，就有可能在重连时读到旧数据。

- 双端持久化恢复时，在服务器线程保存当前在线、已同步玩家的锁位及权限。客户端保存期间参与的玩家，旧的服务器记录和备份改名为 .previous- 加唯一标识，原内容保留在该存档的 data/nfi 目录，不再自动读回。未参与切换的离线玩家记录保持原样。仅客户端保存期间换设备需自行带上本地配置。首次恢复双端保存时须使用有当前配置的客户端。多次切换会留下多个历史文件。
- 玩家与存档标识均相同时，跨维度和重生保持实时锁位。退出或切换存档清空手提包及卡座临时状态。旧文本文件首次读取保留 .v14.bak。
- 主记录损坏时读取 .bak。两份均损坏时保留原文件，阻止覆盖。修复文件后，下次验证通过即允许继续保存。没有从损坏数据中重建物品。升级前建议备份世界和 config/NFI。保留原有网络协议、物品记忆规则、死亡策略和按键。

## 验证

- 在隔离 Minecraft 中建立两个世界。通过 Forge transferPlayerToDimension 和自定义落点依次进入地狱、主世界、末地、主世界，核对锁位、权限和耗尽记忆。未模拟步行进入原版传送门或末地通关字幕。
- 使用生存模式实际死亡和客户端重生。命名石头主手 3 件、副手 1 件均锁定，普通格 1 件未锁定。普通死亡和仅保留锁定状态各掉落 5 件，保留锁定物品掉落 1 件，原版 keepInventory 开启时掉落 0 件。该场景空槽自动解锁关闭。未装墓碑类模组。
- 使用合成的旧版格式和损坏文件进行迁移、恢复与写保护检查，故意损坏记录会触发读取错误日志。手提包与卡座验证本地记录的清空和重读，未覆盖全部第三方背包实机。收藏跟随、同类物品和批量操作继续使用第三方模组回归。
- 专服仅绑定回环地址。两个账号分别锁定索引 3 和 6，设置独立丢弃权限。停服后重启相同世界，两个全新客户端目录同时登录，核对各自恢复的锁位和权限。正常断线与干净重启，未模拟断电或公网故障。
- 从已通过的 63 项中随机抽取十项复验，名单见 tests/round12-options.txt。全局权限、绕过策略、长按计时、渲染命令、日志开关、Shift 限制与保存方式通过游戏内控件、重读或行为检查。没有重新完整测试全部 63 项。

## 复测

沿用 BUILD.md 的隔离测试环境。从隔离工程父目录执行。NFI_TEST_JAR 指向待测运行包，JDK 25 编译夹具，游戏使用原有 Java 8 和 Cleanroom 环境。必须使用临时世界。专服测试需要既有的本地专服模板，脚本仅修改临时副本。

~~~powershell
python gradle-project/tools/prepare_twelve.py
$env:NFI_OPTIONS_ROUND="12"
python gradle-project/tools/options-run.py solo
python gradle-project/tools/pair_twelve.py
python gradle-project/tools/prepare_checks.py
python run-blend.py blendf2 180
python run.py blendlegacy 180
python run-nova.py blendnova 235
python gradle-project/tools/check_game.py gradle-project/tests/round12-results.txt 87 343 51
python gradle-project/tools/check_twelve.py (Get-Content latest-opts.txt) (Get-Content latest-pair.txt)
~~~

先按 BUILD.md 跑 check_hooks.py，输出 tests/round12-hooks.txt。已登记的结果不要再次使用 --record。
