# 第六轮 · 配方取材、丢弃与配置抽测

版本 2.0.0-dev。运行时 SHA-256 见 tests/round6-hooks.txt。延续第五轮逐格保护。

## 规则变化

- 原版配方书按 CRAFT 规则过滤材料统计和寻找来源的候选。删除只要有锁格就拒绝整个配方包的分支。仅客户端安装时，原版服务器可自行选格，不能保证保护。
- JEI 系列 BasicRecipeTransferHandler 在匹配和构造请求前排除禁用格，BasicRecipeTransferHandlerServer 查找来源时再次过滤。HEI 4.38.1 实测锁 9 号格 7 个、15 号格同类 17 个，调用 HEI 服务端填充后为 7、16、合成格 1。限制为只有 9 号格时为 7、17、0。允许该格取材后为 6、17、1。未覆盖独立 JEI 版本、NEI 自定义处理器、网络库存或手动点击全部配方页面。
- BogoSorter 1.6.4 持久锁会影响原生丢弃键。单人开启同步时，允许单丢、整组丢弃、整理、Shift、左键、右键或换位时释放冲突的 NFI 同步锁。实测世界 Q 键匹配、窗口单丢和整组的独立判定和保留原有 Bogo 手动锁。单槽明确设置优先于个人全局，远程服务器可强制禁止。
- 移除科技物品分组与供电、充电、流体、内部数据写入拦截。保留数据位序，旧极限档沿用增强规则。耐久保护和自动抽取仍需增强或极限档。

## 功能抽测

每轮执行 python tools/sample_options.py。本轮从个人锁定规则抽十项。后续还覆盖服务端、渲染、反馈及诊断设置。待测项保存在 tests/option-checks.json，重试沿用同一批。已通过的排除，剩余不足十项则全取。失败不入白名单，记录环境、实际值、原因和修复建议。

tests/OptionCheck.java 在 Forge 1.12.2 运行配置页按钮和应用方法。先全部禁止，再逐个单独允许，最后全部允许。挖掘、放置、攻击、右键使用触发 Forge 事件。自动抽取调用 InvWrapper.extractItem。右键取放、Shift 调用窗口保护，双击、整理、补货核对候选。配方调用原版材料检索。两种丢弃通过玩家控制器执行并核对数量。独立测试自动抽取用增强，其他独立测试用兼容。双端组取消服务器强制禁止以测试个人设置。单人额外核对集成服务端。专服组的事件和候选断言在客户端进行，未验证所有服务器自主操作。

仅在隔离目录准备 cp8、api.jar、natives、cleanargs、本机 Java 路径和专服临时副本。设置 NFI_TEST_JAR，编译 OptionCheck 为独立 opttest.jar，运行 python gradle-project/tools/options-run.py solo remote only。用 python gradle-project/tools/check_options.py <本次隔离目录> 校验。此脚本固定第六轮场景，只有对应待测批次可加 --record。下一批需按抽签补充实际场景和断言。详见 tests/round6-options.txt。离线注入和游戏回归分别见 tests/round6-hooks.txt、tests/round6-results.txt。测试范围不含完整新星工程。
