# 第十四轮 · 临时绕行、耐久和性能

对应 1.12.2 Forge 2.0.0-dev。请用 tests/round14-options.txt 首行的 SHA-256 核对运行包，双端一起更新。保留旧存档字段顺序。

## 行为

- 单人额外同步 Bogo 锁会导致同一格受两套规则约束。旧包按下 Tab 时 ClickGuard 已放行，Bogo 的按键匹配仍拒绝 Q。新版不沿用旧 syncBogoSingleplayer 开关，默认关闭额外同步。进入单人世界后按本地收藏记录的归属位清理旧锁。没有归属记录的 Bogo 锁不自动清理。常规整理保护仍走独立的过滤路径。
- 需要第二套标记时在客户端逻辑中重新开启“额外同步 Bogo 锁（单人）”。临时绕行生效时只解除 NFI 添加的 Bogo 锁。松开后按最新规则恢复，批量刷新合并发送。中途保存会在恢复后核对归属。服务器禁止绕行或强制锁定仍优先。
- 移除全局及单槽耐久消耗、原版 ItemStack 扣耐久注入和每玩家每刻的物品引用表。旧位 20 保留为空位，读取和发包时清除独立覆盖。攻击、挖掘、食用、使用、转换继续各自判断。已经损耗或此前少扣的耐久不追溯调整。
- 缓存创造栏解包字段、饰品 API 查询方法，普通槽位直接比对玩家库存。每次绘制复用绕行或预览状态。重复应用相同 HUD 与同步偏好不再写收藏记录。存档临时文件操作结束后尝试清理。旧备份不批量删除。提示按鼠标两侧空间换行，滚动区域外不再沿用当前鼠标位置。

## 复验方法与边界

沿用 BUILD.md 的本地隔离实例与类路径，测试代码不装进用户实例。所有按键均由测试驱动模拟，未做真人输入、长期挂机、断电或完整新星工程验收。

1. 运行 clean test reobfJar verifyJar，指定 NFI_TEST_JAR。按 BUILD.md 执行 check_hooks.py。报告末尾含预期的异常注入。
2. 在已有隔离测试根目录运行 python gradle-project/tools/prepare_checks.py，再运行 python run-nova.py blendnova 280、python run.py blendlegacy 200 和 python run-blend.py blendf2 185。最后运行 python gradle-project/tools/check_game.py gradle-project/tests/round14-results.txt 87 373 68。启动脚本、游戏和第三方模组由本地环境提供。
3. 运行 python gradle-project/tools/prepare_fourteen.py，环境变量 NFI_OPTIONS_ROUND 设为 14 后执行 python gradle-project/tools/options-run.py solo。随机十项通过游戏内控件、保存与回读核对。另查全局和单槽不再有耐久行，320×240 下循环打开、滚到底、回顶部和关闭 40 次。未逐像素验收提示布局。
4. 分别指向第十三轮及本轮 JAR，执行 python gradle-project/tools/prepare_bench.py。每次用 python run-nova.py 新建的目录名 200 启动，目录见 latest-bench.txt。测试程序按旧包哈希选择预期。模拟 Tab，读取 Bogo 客户端锁、Q 按键匹配、丢弃拦截并在集成服务器直接调用原版损耗方法。另检查相同偏好调用 12 次的记录文件时间戳、10 万次同步检查的版本号、100 次收藏切换。耐久测试手动调用损耗方法，创造模式下自然使用是否损耗仍由原版决定。
5. 旧包记录见 tests/round14-before.txt，新包和配置见 tests/round14-options.txt。初测后提高预热和采样次数再对照。每个菜单连续五组，每组预热三次并取七次中位数，每次循环 5000 次。每轮遍历容器所有槽并求解映射。计时不含 GPU、屏幕绘制或网络延迟，不能据此推算帧率。

## 对照结果

| 菜单 | 第十三轮，纳秒/遍历 | 第十四轮，纳秒/遍历 |
|---|---:|---:|
| 玩家背包 | 237 | 184 |
| 大箱子 | 606 | 325 |
| 创造背包页 | 1040 | 613 |
| AE 合成终端 | 565 | 613 |

表中为五组中位数。不同 JVM 启动、预热阶段和主机负载都可能造成波动。相同偏好重复应用时的收藏记录改写从 12/12 降至 0/12。规则矩阵 11758 项，ASM 68 项，三个游戏组合 87、373、68 项通过。十项设置为本轮抽查，历史累计覆盖保留的 62 项。
