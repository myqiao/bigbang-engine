# 交接文档

最后更新：2026-12-12

## 1. 项目概览

用四种语言复刻《Delphi 经典游戏程序设计 40 例》。原书材料在根目录 `assets/`（PDF、Delphi 源码、图片），**只读**，不入库；各子项目运行所需的图片已拷进各自的资源目录。四个子项目彼此独立构建，互不依赖。

| 目录 | 技术栈 | 已完成例题 | 运行方式（在各自目录内） |
|---|---|---|---|
| `kotlin/` | Kotlin + Swing + Gradle | 例 1–7 | `gradle exNN` |
| `gleam/` | Gleam 1.19 编译到 JavaScript | 例 1–5 | `python -m http.server 8765` 后打开 `index.html?ex=exNN` |
| `clojure/` | Clojure + Swing（deps.edn） | 例 1–5 | `clj -M -m examples.exNN` |
| `cljs/` | ClojureScript + shadow-cljs | 例 1–4 | `npx shadow-cljs watch app` 后打开 `http://127.0.0.1:8080/exNN.html` |

## 2. 例题进度

| 例题 | 标题 | kotlin | gleam | clojure | cljs |
|---|---|---|---|---|---|
| 例 1 | 图标弹跳 | ✅ | ✅ | ✅ | ✅ |
| 例 2 | 图样拼贴 | ✅ | ✅ | ✅ | ✅ |
| 例 3 | 图样的重叠与多重地图 | ✅ | ✅ | ✅ | ✅ |
| 例 4 | 大型图像的四向卷动 | ✅ | ✅ | ✅ | ✅ |
| 例 5 | 复合图案的时间差移动 | ✅ | ✅ | ✅ | — |
| 例 6 | 角色的重叠显示与多方向移动 | ✅ | — | — | — |
| 例 7 | 星星的出现、闪烁与坠落 | ✅ | — | — | — |

原书源码在同一目录 `assets/源码/Project/REI_NN.PAS`，配同名的 `.dfm`（二进制，按属性名做 ASCII 搜索再 dump 周边十六进制还原参数；类型字节 02/03/04 为 Int8/16/32 大端，08/09 为布尔，06 为字符串）。

本文件是仓库级交接；子项目另有各自的细节文档：[gleam/HANDOFF.md](gleam/HANDOFF.md)、[cljs/HANDOFF.md](cljs/HANDOFF.md)。

## 3. 本机工具链

- JDK 27：`D:\local\java_platform\java\jdk27`
- Gradle 9.9.3，Kotlin Gradle 插件 2.5.0；`kotlin/gradle.properties` 已设 `-Xmx2g` 与配置缓存
- Gleam 1.19 + gleeunit；`gleam/` 用 `gleam build`、`gleam test` 验证
- Node.js ≥ 18（`cljs/` 的 shadow-cljs 与 `gleam/` 的静态服务都靠它）
- Clojure CLI（`clojure/` 只依赖 org.clojure/clojure 1.12.1）
- git 代理已配 `http://127.0.0.1:7890`

## 4. Git 状态

- 分支 `main`，与 `origin/main` 同步；工作区干净
- 最新提交：

```text
cf05a2a gleam: 新增例5 复合图案的时间差移动
14ccf39 gleam: 例4 画布底色换成黑色
b4ae0ba gleam: 例4 常量精简到三处，补齐注释，更新交接文档
f766535 gleam: 例4 方向增量合并成一个函数，画布改成视口大小
525cb51 gleam: 例4 改用图块层与图像层工具重写卷动，新增按坐标取编号的铺图函数
```

## 5. 四版引擎契约

### kotlin

[kotlin/src/main/kotlin/common/Form.kt](kotlin/src/main/kotlin/common/Form.kt)

- `FormConfig<S>`：`title`、`background: Background(宽, 高, 色)`、`interval`、`init`、`update: (S) -> S`、`render: (Graphics2D, S) -> Unit`、`onKey: ((S, KeyEvent) -> S)?`
- `launch(config)`：事件分发线程建窗，Swing Timer 每 `interval` 毫秒执行 `state = update(state)` 再请求重绘
- 按键回调直接拿 `KeyEvent`，用 `KeyEvent.VK_*` 判断，不要用 `getKeyText` 的本地化键名
- 图形库 [common/Images.kt](kotlin/src/main/kotlin/common/Images.kt)：`loadImage`、`scaleTo`、矩形传参的 `drawImage`、`copy`、`toMask`、`brushCopy`、`copyRect`；色键比较一律用 `color.rgb and 0xFFFFFF`

### gleam

[gleam/src/engine.gleam](gleam/src/engine.gleam)

- `Form`：`title`、`background: #(宽, 高, 色)`、`interval`、`init`、`update`、`render`、`on_key`、`on_mouse`、`hint`、`assets`
- `render` 返回画面清单 `scene.Scene`，引擎按次序逐笔画到画布上，状态没变就不重画
- 一帧的长短折算成整拍，单帧最多补 100 毫秒，页面切到后台再回来不会跳
- 图片按名字登记，路径相对 `index.html`，如 `assets/ex05/pat-sample.bmp`

### clojure

[clojure/src/common/form.clj](clojure/src/common/form.clj)

- `launch`：`{:title :background [宽 高 色] :interval :init :update :render}`
- `update` 收状态返回状态，`render` 收 `Graphics2D` 与状态

### cljs

[cljs/src/bigbang/core.cljs](cljs/src/bigbang/core.cljs)

- big-bang 内核（事件队列 + 固定步长循环）+ 独立绘图库（命令清单 → 解释器 → Surface 三实现）
- 例题只提供 `:init`、`:on-tick`、`:on-draw` 三类纯函数，绘制产图形值，无 DOM 也能测
- 架构与规范见 `cljs/docs/ARCHITECTURE.md`、`cljs/docs/CONVENTIONS.md`

## 6. 例 5 现状（最新完成的一例）

原书 [REI_05.PAS](assets/源码/Project/REI_05.PAS)：五个定时器，间隔依次 25、50、75、100、125 毫秒。第一个把四个复合图案重画一遍再整块贴到画布，其余四个各自先擦掉自己那块、横坐标减一、减到 0 以下回到 560（592 减 32）。

三版实现都把五个定时器并成一个 25 毫秒的拍，图案按周期 2、3、4、5 拍左移一像素，速度比例与原书一致：

- [gleam/src/examples/ex05_composite.gleam](gleam/src/examples/ex05_composite.gleam)：`Pattern`（横纵坐标、图样数、图样编号、周期）+ `Model`（拍数 + 四个图案）；背景用 `tilelayer.to_imagelayer_with` 铺 2 号图样，图案用 `imagelayer.paste` 按像素坐标贴上去
- [kotlin/src/main/kotlin/examples/Ex05.kt](kotlin/src/main/kotlin/examples/Ex05.kt)：`CompositePattern` + `CompositeState`，背景点阵图启动时拼一次
- [clojure/src/examples/ex05.clj](clojure/src/examples/ex05.clj)：状态是纯 map，`{:frame :patterns [月亮 白云 月亮 白云]}`
- `cljs/` 还没有例 5

图案纵坐标 50、150、250、350 不是 16 的倍数，所以图案必须按像素摆放，不能塞进图块层网格。

## 7. 各子项目约定（详见各自的 AGENTS.md）

- 一例一文件，命名 `ExNN.kt` / `exNN_*.gleam` / `exNN.clj` / `exNN_*.cljs`；新增例题要在入口或目录页登记
- 状态是不可变数据，`update` 纯函数只管算，`render` 只管画
- 不引第三方依赖，不提前抽象；重复好过共享基类
- 注释写结论，不写机制复述与设计讨论，一行一件事，句末不加句号
- `assets/` 只读：不改、不删、不重命名
- 不自动 commit / push，收到明确指令才提交；提交前 `git status` 确认无构建产物（`build/`、`target/`、`node_modules/`、`.cpcache`）

## 8. 待办

- [ ] `cljs/` 补例 5
- [ ] `clojure/`、`gleam/` 跟进例 6、例 7（kotlin 已有）
- [ ] 根 [README.md](README.md) 第 10 行还写着 gleam 例 1–4，需同步为例 1–5
- [ ] kotlin 例 4 的 `getTileNo` 里 `y` 仍是 `y < 5 || y > 250`，`x` 已改成 `!in 5..250`，两侧尚未统一
- [ ] kotlin 例 4 若在高频纹理处仍见闪烁，可试把 `interval` 调到 16 对齐刷新率（未定论）
- [ ] `gleam/`、`clojure/` 若要补测试，先确认再动手；目前 gleam 有 34 个测试覆盖例 1、例 2、例 4 与引擎工具

## 9. 验证方法

```powershell
# kotlin
cd kotlin; gradle compileKotlin; gradle ex04

# gleam
cd gleam; gleam build; gleam test; python -m http.server 8765

# clojure
cd clojure; clj -M -m examples.ex05

# cljs
cd cljs; npx shadow-cljs watch app
```

- Swing 版（kotlin / clojure）：后台起进程，等窗口出现后截图对比按键前后的帧，可用 PowerShell 的 `PrintWindow` 抓窗口内容；强杀窗口进程会让 Gradle 任务报 `exit -1`，属预期
- 浏览器版（gleam / cljs）：起本地服务后打开对应 `?ex=exNN` 或 `exNN.html`，确认画布尺寸、动画位移与提示文字，控制台无报错；验证完停掉临时服务：`Stop-Process -Id (Get-NetTCPConnection -LocalPort 8765 -State Listen).OwningProcess -Force`
