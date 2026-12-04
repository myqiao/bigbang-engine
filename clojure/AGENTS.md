# AGENTS.md — 给在本目录工作的 AI 代理

## 项目性质

教学项目：Clojure + Swing 复刻练习题。**代码风格用 Clojure 惯用法，向 `cljs/` 子项目的例题风格看齐**——不模仿 Kotlin 版的类与包装层，忠实还原每例的行为即可。

## 工作纪律

- 不自动 commit / push，明确收到指令才做；提交前 `git status` 确认无构建产物（.cpcache）混入
- 代码改动后必须在 `clojure/` 目录内运行该例验证：日志零警告零异常
- 不主动创建文档（.md），除非明确要求
- 不引第三方依赖：deps.edn 只有 org.clojure/clojure

## 每例的固定写法

1. 一例一文件：`src/examples/exNN.clj`，命名空间 `examples.exNN`，入口 `-main`；运行 `clj -M -m examples.exNN`，无需改构建脚本
2. 图片资源放 `resources/exNN/`，classpath 加载（`common.images/load-image`）；背景图启动时 `scale-to` 拉伸一次缓存
3. 状态就是纯数据（向量或 map），不定义 defrecord/type；`update`/`render` 参数表直接解构，如 `[[x y dx dy]]`、`[^Graphics2D g [x y]]`
4. 几何/魔数提为顶层裸 `def`（不用 java.awt 的 Rectangle/Dimension 等对象），可派生的量收敛成一张 map（如 `boundary`）
5. 运行期才有意义的值（如初始状态）放 `-main` 的 `let` 局部，不占顶层
6. config：`{:title :background :interval :init :update :render}`，`:background` 传 `[宽 高 底色]` 向量（底色可省，缺省白底）
7. 命名与 cljs 对齐：`init` / `update-state` / `render` / `bounce` / `dx` `dy`

## 风格纪律

- **元数据降噪**：不加 `^:private`；私有函数用 `defn-`；公开 def 排版 cljs 同款——名字、独立行 docstring、值
- 长表达式用 `let` 提取局部命名（如 def 值和 `-main` 里的 init 都先 `let` 出 x/y 再组装），不写一行套一行的长调用
- **注释只说干什么**：docstring 与注释不提"对应原书 / DFM / Delphi / Kotlin"，不写来源考证
- **无多余包装**：不加回调间接层（画板直接闭包读状态）；不加为单例服务的抽象；common/ 只在两个以上例题出现重复后才扩充
- `common.form/launch` 是引擎唯一入口；例题代码里只剩常量、纯函数和一份 config

## 验证方法

- 后台运行 `clj -M -m examples.exNN`，读日志确认零警告零异常
- 窗口验证：PowerShell 用 PrintWindow 抓窗口内容（不受前台切换影响），隔几秒抓两帧确认动画位移
- 清理：`Get-Process java | Stop-Process -Force`
