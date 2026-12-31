# 第十三轮 · 无线终端和手提包保护

## 改动

第十二轮原包在手提包内选择第 0 张卡、锁定内部位置和卡座、拔出选中的卡后，卡页的旧锁定位仍参与判定。同一菜单里关掉包内保护后再打开，原来的容器映射也没有恢复。见 tests/round13-before.txt。

现在每次刷新都检查选中卡是否存在。拔出后只清除临时页状态，卡座继续独立锁定。插回原位置后读回该页设置。服务器核验卡槽没有卡时，忽略旧请求中的页内锁定，避免按旧页处理。包内开关变动后重新绑定槽位，玩家背包保护保持独立。保留原有手提包 UUID、卡位编号及卡座文件格式。同一张卡换到另一个卡位时按目标卡位的设置处理。重复 UUID 仍暂停包内映射，避免跨包误操作。

运行版本 2.0.0-dev，不变更键位、存档格式或网络协议。其他兼容性项目为验证和测试工程扩展。升级前备份存档和 config/NFI，同一实例只装一个 NFI。

## 证据范围

- 两版 AE2S 都建立了供电的无线接入点和绑定终端。接入点的背面朝向线缆。1.2.5 测试普通无线终端锁格和同类自由格 Shift 存入，检查 ME 数量，随后在无线合成终端测试六组填充。1.1.3 使用 HEI 4.38.1 的实际按钮判定、转移处理器和绕过按钮的发包路径，分别覆盖有线和无线菜单。包括锁定材料、缺料、ME 取材、混合来源、允许例外和满包退料。没有测试所有第三方无线终端。
- 独立 1.1.3 网络建立 1K 合成存储器、分子装配室和编码工作台样板。直接向合成服务提交石质压力板任务，核对成品、原料及客户端和服务器玩家库存。独立任务与终端自动补料规划分开验证。后者模拟样板可用性并运行真实转移规划。未验证从无线加号发起到 CPU 完成的整条交互链。
- Ender Utilities 0.7.15 通过真实容器、卡库存、GUI、点击判定和服务器掩码函数验证卡页、卡座、拔插、重复 UUID 及功能开关。两种安装方式均验证切卡后的丢弃与解锁。掩码测试直接调用判定，未回放所有模组自定义按钮包。Iron Chest 和 Dank Storage 通过真实容器转移，检查玩家锁定来源与未锁定来源。未给任意第三方背包增加内部锁位。
- Corail Tombstone 4.7.5 使用实际死亡与重生。开启 NFI 保留锁定物品时，交给墓碑模组处理。检查墓碑库存内的命名物品及重生背包，未执行取回钥匙流程。其他墓碑模组未覆盖。
- 工程记录 tests/round13-results.txt、round13-options.txt、round13-hooks.txt。63 项中抽取十项，检查渲染参数、玩家权限和五个服务器开关。仅客户端安装无法强制远端服务器采用本模组规则。未运行完整新星工程。

## 隔离复测

沿用 BUILD.md 和第十二轮的本地依赖、运行脚本及临时目录。使用 JDK 25 编译测试夹具。NFI_TEST_JAR 指向运行包。仅使用临时测试世界。以下从隔离工程父目录执行。先按 BUILD.md 创建 round13-hooks.txt。

~~~powershell
python gradle-project/tools/prepare_checks.py
python run-nova.py blendnova 285
python run.py blendlegacy 210
python run-blend.py blendf2 180
python gradle-project/tools/check_game.py gradle-project/tests/round13-results.txt 87 370 68
python gradle-project/tools/prepare_auto.py
python run-nova.py (Get-Content latest-auto.txt) 190
python gradle-project/tools/prepare_thirteen.py
$env:NFI_OPTIONS_ROUND="13"
python gradle-project/tools/options-run.py remote only
$network=Get-Content latest-opts.txt
$env:NFI_DANK="1"
python gradle-project/tools/options-run.py solo
Remove-Item Env:NFI_DANK
python gradle-project/tools/check_thirteen.py $network (Get-Content latest-opts.txt) (Get-Content latest-auto.txt)
~~~

重复测试时不追加 --record。测试包不随运行 JAR 安装。
