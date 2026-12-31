# Neo Favorite Items 1.12.2 · 2.0.0-dev

使用 JDK 8，设置 JAVA_HOME 并将其 bin 目录加入 PATH。从工程根目录运行下列命令。

```powershell
.\gradlew.bat clean test reobfJar verifyJar
```

Linux 可运行 `bash gradlew clean test reobfJar verifyJar`。首次构建需要联网。Wrapper 校验 Gradle 8.14.4 发行包，prepareInputs 根据 gradle/inputs.lock 下载并核对 19 个输入的 SHA-256。已缓存依赖时可加 --offline。输出位于 build/libs。仅把该目录下的运行时 JAR 放入 mods，不要混装不同轮次。开发版版本字符串相同，双端按哈希核对。

## 映射和测试

- Forge 14.23.5.2860 的旧 userdev 地址返回 404。这里使用 Java 插件和 src/mapper/java/LegacyMappings.java 执行映射，未引入 ForgeGradle 2.3。没有提供 ForgeGradle 的开发启动任务。
- src/main/java 使用 stable_39 名称。prepareApi 从原版客户端与 Forge universal 生成只供编译的 API。runtimeClasses 按类、继承关系、成员名和描述符恢复 SRG，包括 LambdaMetafactory 的接口回调。func_194308_a 未包含在 stable_39，保留为 ASM 匹配字符串。反射和 ASM 兼顾 MCP 与 SRG。运行时使用现有 ASM，不引入新模组依赖。
- test 运行 JUnit 4.13.2 和规则矩阵。verifyJar 检查 Java 8 字节码、核心入口、资源、重载回调和打包范围。GitHub Actions 配置位于 .github/workflows/build.yml，推送后由远端运行。
- 已准备本地依赖后，备用命令为 `python tools/legacy/build.py`，同样使用 JDK 8，输出 build/emergency/nfi.jar。独立构建通过 `python tools/verify_build.py 候选.jar 重建.jar` 对照。
- 游戏测试需使用独立临时目录。JDK 25 运行 `python tools/legacy/fixtures.py` 生成 api.jar 和 hook-fixtures.jar。tools/check_hooks.py 使用 ASM 9.9.1 的 core、tree、analysis、LaunchWrapper 与 Forge universal，不能混入 ASM 5。设置 NFI_TEST_JAR 为运行时 JAR 绝对路径。离线检查参数中逐一传入 tests/round15-hooks.txt 列出的第三方 JAR。该报告尾部的 WARN 与 ERROR 是故意删除方法的测试。
- 准备测试环境按历史说明 BUILD.txt 中的模组组合。第十六轮整合包副本、专服与真实升级总线验收见 [第十六轮说明](docs/refactor/ROUND16.md)。第十五轮终端性能、延迟、组合键和稳定性验证见 [第十五轮说明](docs/refactor/ROUND15.md)。第十四轮临时绕行、耐久功能移除与性能复验见 [第十四轮说明](docs/refactor/ROUND14.md)。第十三轮无线终端、自动合成、手提包与墓碑复验见 [第十三轮说明](docs/refactor/ROUND13.md)。第十二轮重生、存档切换及专服复验见 [第十二轮说明](docs/refactor/ROUND12.md)。第十一轮全局与单槽联动、整理及剩余配置验证见 [第十一轮说明](docs/refactor/ROUND11.md)。第十轮单槽继承、丢弃及创造模式换位复验见 [第十轮说明](docs/refactor/ROUND10.md)。第九轮 AE 合成终端、配方取材复验及十项配置抽测见 [第九轮说明](docs/refactor/ROUND9.md)。第八轮配方填充、交互重构与抽测见 [第八轮说明](docs/refactor/ROUND8.md)。第七轮双档保护、专服验证和抽测见 [第七轮说明](docs/refactor/ROUND7.md)。第六轮在 blendnova/mods 增加 HadEnoughItems_1.12.2-4.38.1.jar，详见 [第六轮验证与抽测](docs/refactor/ROUND6.md)。第五轮在 blendf2/mods 另放 FarmingForBlockheads_1.12.2-3.1.28.jar 供市场测试使用，详见 [第五轮说明](docs/refactor/ROUND5.md)。设置 cp8 和 cp 为本地编译类路径。运行 tools/prepare_checks.py 与 tools/check_game.py，后者接受报告路径和三组检查数。测试模组会修改背包和世界，只能装在临时副本中。BUILD.txt 中旧版构建命令仅供历史对照。

## 第十七轮复验

沿用第十六轮的本机测试环境和原版资源。仅在全新的隔离根目录运行，必须使用临时世界和测试玩家。测试驱动会改写背包、规则与世界，不能放入正常游玩的实例。原版游戏、第三方模组与私人数据不随源码提供。

- 使用 tools/prepare_seventeen.py 编译。参数依次为副本目录和模式。目录沿用 full16- 前缀，便于使用同一启动器。ae 对应 full16-ae，options 对应 full16-soak 并附加 JVM 参数 -Dnfi.soak=12000，pair 对应 full16-A1 和 full16-B1。专服目录为 server16-test，使用回环端口 25596。单人复验需要 FOLLOW_ITEM 的初始状态。
- all 使用 full16-all，保留客户端偏好，服务端规则从默认开始。第一轮退出后把 console-new 保存为 edit.log，保留 options17.properties 和世界，再次启动同一目录。第二次将读取上次保存的值。另在空白精简副本 full16-reset 使用 all 和 -Dnfi.reset17=true 检查放弃草稿和恢复默认。
- wire 使用 full16-wire，AE2S 1.1.3、HEI 4.38.1 和前述精简环境。TakeKeys17 只在测试包内模拟修饰键。运行包不包含此类。保留各次 console-new 以及 logs/nfi-hooks.log。用 python tools/check_seventeen.py 原整合包minecraft目录 隔离根目录 候选JAR 汇总主要结果。
- Forge 专项沿用 tools/options-run.py 的 11、12、13 轮驱动及 tools/pair_twelve.py，分别使用 NFI_LATENCY=1、NFI_DISCONNECT=1。升级用 Java 8 编译 tests/UpgradeSeventeen.java，类路径包括 api.jar、候选包及 cp8。将测试类单独打包，先搭配指定旧包传 -Dseed17=true 生成测试存档，退出后只替换 NFI 并移除 seed 参数，复用同一个玩家和世界。
- 使用 JDK 25 的 java 源文件模式运行 tests/CompareSeventeen.java，类路径放入 ASM 9.9.1 core 和 tree，参数为第十六轮 JAR 和候选 JAR。逐一比较非私有成员声明和剔除调试信息后的条目。
