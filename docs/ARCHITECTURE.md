# bigbang_engine 架构设计

> 用 ClojureScript 练习《Delphi 经典游戏程序设计 40 例》（自译本：
> `E:\coding\pdf_trans\books\delphi_games40\out\delphi_games40_zh_full.pdf`，657 页）。
>
> 核心思想：写一个约 300 行的 big-bang 内核（复刻 HTDP `2htdp/universe` 模型），
> 书中 40 个例题每个都是一个提供纯函数 handler 的 namespace。
> 项目名与 HTDP 的 `big-bang` 呼应。

---

## 1. 总体分层

```
┌─────────────────────────────────────────────┐
│  examples/        40 个例题（书的内容）        │  ← 纯函数集合，无副作用
│     ex07_stars.cljs  =  :init + :on-tick    │
│                        + :on-key + :to-draw │
├─────────────────────────────────────────────┤
│  bigbang/         big-bang 内核（~300 行）    │  ← 项目唯一的"框架"部分（可独立发布）
│     core.cljs    循环、调度、事件分发          │
│     canvas.cljs   Surface 构造/挂载            │
│     target.cljs   目标生命周期（绑定/切换）      │
│     draw.cljs     绘制助手                     │
│     graphics/     独立绘图库（命令+解释器+画布） │
│     input.cljs    键鼠状态                    │
│     math.cljs     轨迹/碰撞/向量（轨迹篇再加）  │
├─────────────────────────────────────────────┤
│  浏览器平台        Canvas 2D / rAF / DOM      │
└─────────────────────────────────────────────┘
```

**单向数据流**（架构骨架）：

```
rAF 时钟 / 键盘 / 鼠标 ──→ 引擎分发 ──→ handler(纯函数)
                                            │
        旧状态 ←──────────────────────────── ┘
          │
          └──→ 新状态 ──→ :to-draw ──→ canvas 像素
```

引擎持有**唯一**的可变点（内部一个变量存当前状态值的引用）；
例题代码全部是纯函数。这条纪律换来两个直接收益：

- 逻辑可用 `cljs.test` 无 DOM 测试；
- 例 23（行动记录与重现）只需记录 `(tick, input)` 序列即可像素级回放。

---

## 2. 引擎契约（核心 API）

```clojure
;; examples/ex07_stars.cljs —— 一个例题的全部
(def example
  {:init      (fn [rng] {:stars [] :counter 0 :phase :playing})
   :tick-rate 20                          ; 对应书里 TTimer.Interval=20
   :on-tick   (fn [s] ...)                ; 计数器、星星生成/下坠/闪烁
   :on-key    (fn [s k] ...)              ; 可选
   :on-mouse  (fn [s pos] ...)            ; 可选
   :to-draw   (fn [s assets])             ; 只读状态，画到引擎绑定的主画布
   :stop-when (fn [s] (empty? (:stars s)))
   :clear-mode :solid                     ; 默认清屏；:fade 为残影类例题
   :canvas    {:width 640 :height 480}})
```

关键决策：

- **`:to-draw` 用 immediate mode**（画到引擎绑定的当前画布），不把画面描述成数据再渲染。
  40 个例题规模下最直接，"书上怎么想就怎么写"，符合练习定位。
- **游戏阶段状态归例题管**。书里 Form/主菜单/结束窗口等 VCL 外壳，
  用 state map 里的 `:phase :menu/:playing/:over` 表达，引擎对此无感知——
  引擎只负责时间与事件，不做成"游戏框架"，保持薄。
- **随机数注入**：`rng` 由引擎传入（默认 `(comp rand-int)`），
  "调整平衡性"时可固定种子复现同一局（书例 7 明确强调此流程）。
- **`:clear-mode :fade`**：残影/轨迹类例题（例 22、27-31）不清屏，
  用半透明覆盖实现拖尾。例外也收进引擎，不散在例题里。

### 固定步长循环（含 dt 上限补丁）

rAF 约 60fps，书里 TTimer 是 50Hz。引擎用 accumulator 模式：
**逻辑每 `tick-rate` ms 固定走一步，渲染每帧都跑**。
轨迹（抛物线/摆线）与下坠加速度都依赖固定 dt。

```clojure
(loop [acc 0 t-last (now)]
  (let [dt  (min 100 (- (now) t-last))    ; dt 上限 100ms ← 必须有！
        acc (+ acc dt)]
    (when (>= acc tick-rate)              ; 一帧内可能补多步
      (swap-state on-tick))
    (draw! @state assets)
    (js/requestAnimationFrame #(recur ...)))))
```

`dt` 上限是死亡螺旋补丁：切到后台标签页再回来时，rAF 暂停了数秒，
若无上限 accumulator 会试图一次性补完几秒的 tick，页面冻结。
超过上限直接丢弃积压，语义为"暂停后继续"。

---

## 3. 状态不可变语义

每次回调返回**新值**，不是重建整个世界——持久化数据结构做结构性共享：

```
旧状态 s :  { :counter 3   :stars [...]   :config {...} }
                  │新建        │共享            │共享
新状态 s':  { :counter 4 ────┴────────────────┘
```

- 分配成本 ∝ **改动量**，不是状态总量；旧状态只是不再被引用，等 GC。
- 引擎内部唯一的"mutation"是把状态指针从旧值挪到新值。

**纪律（必须守住）**：state 永远是纯 CLJS 数据（map/vector/number/string）。
若塞入 JS 对象并用 `aset` 原地改，共享失效——旧状态会跟着变，
回放、测试、快照全部悄悄坏掉。本地可变 scratch 用 `transient`，
算完 `persistent!` 再塞回去。

规模边界：几十个实体毫无压力；若某例题膨胀到数千活动对象
（大规模种群/粒子），热点局部下沉到 `transient`/可变 JS 数组，
对外 API 保持纯函数——常规分层，架构不动。

---

## 4. 画布与 ctx

### 定位与铁律

画布（Surface = canvas 元素 + ctx + 尺寸）是引擎拥有的平台资源，**永远不进状态**：

```
:on-tick / :on-key / :on-mouse   →  见不到画布（逻辑与 DOM 彻底解耦）
:to-draw (fn [state assets])     →  唯一绘制时机，隐式画到引擎绑定的主画布
```

引擎内部维护**当前绘制目标** `target/*surface*`（动态变量），每帧绑定为
本例题的主画布；所有绘图助手隐式画到它——例题代码不接触 ctx：

```clojure
;; 引擎每帧（binding 在引擎内部完成，例题无感）
(canvas/clear)                     ; 1. 清屏（或 :fade 半透明覆盖）
(to-draw @state assets)            ; 2. 例题发绘图指令
                                   ; 3. 帧结束，浏览器自动合成上屏
```

### 助手约定：set-then-draw，目标隐式

ctx 状态会残留（fillStyle/font/transform），解法是约定而非 save/restore 泛滥：

- 所有助手**自带样式**，画到当前目标（无目标参数）：

```clojure
(defn rect [x y w h {:keys [fill stroke line-width]}] ...)
(defn text [s x y {:keys [font fill align baseline]}] ...)
```

- 例题里顺序调用就是顺序指令，不需要 doto 串目标：

```clojure
:to-draw (fn [s assets]
           (c/text (str "SCORE: " (:score s)) 8 16 {:fill "#fff"})
           (c/rect 0 460 640 20 {:fill "#888"}))
```

- `ctx.save()`/`restore()` 只留给**真正需要作用域的地方**：将来滚动例题的
  相机 `translate`——不当样式管理器用。

### 素材（异步加载隔离）

例题声明 `:assets {:star "assets/star.bmp"}`，引擎 **preload 阶段**全部加载完
才进循环，把 `{:star {:img ... :w ... :h ...}}` 只读 map 注入 `:to-draw` 第 2 参数。
素材句柄**不进 state**。书里的 BMP 浏览器可直接解码，不用转格式。

### 第二个目标：离屏 Surface

主画布之外的目标（马赛克、残影、精灵缓存）走显式对象——离屏是显式创建的
Surface，画入用它，盖回主画布时把它当图源：

```clojure
(def off (c/offscreen 640 480))    ; 显式创建（自带 ctx，不挂载）

(c/draw-to! off (fn []             ; 作用域内画到离屏：自动恢复、异常安全
                 (c/fade 0.1)
                 (c/circle (:x s) (:y s) 10 {:fill "#f60"})))

(c/sprite off 0 0)                 ; 盖回主画布：离屏当图源，目标隐式=主
```

### 双缓冲真相

Delphi 手工 BitBlt 双缓冲解决的是直写显存撕裂——**浏览器 Canvas 2D 本身
就是双缓冲的**，主缓冲什么都不用做。离屏 canvas 的真正用途是**缓存与合成**；
XOR（例 24）等需要原生 ctx 状态的操作，特效篇落地时给助手加选项或专用助手。

---

### 独立绘图库（bigbang.graphics.*，已落地）

绘图子系统按 OOP 分层独立成库，与游戏引擎**零依赖**（引擎只是它未来的一个用户，配合方式待定）：

```
L3 图形值（命令树，纯数据）—— 组合子层按需建
L2 render! 解释器：递归摊平，翻译为画布命令（唯一副作用出口）
L1 ISurface 画布接口 + 三实现：bitmap（每帧渲染）/ svg（导出）/ recorder（测试）
L0 平台 ctx
```

- **公共面只有一个函数**：`render(命令, 画布)`——命令是数据，画布是目标，解释器是执行者
- **换后端 = 加一个 ISurface 实现**（SVG/记录器已实现）；词汇表随例题生长（未知命令忽略）
- **画布对象多实例独立**：挂载决定可见性，各画各的；离屏盖章 = 画布当图源传给 image 命令
- 演示页：`public/graphics.html`（两块位图画布各画各的 + SVG 产物）
- 引擎侧旧绘制栈（canvas/target/draw）暂保持原样（迁移计划见下方"引擎演进计划"）
- 接口逐个讲解与使用示例：**docs/graphics-surface.md**

### 引擎演进计划（已定稿，待实施）

以下两项已定稿，代码暂未实施（ex01 等仍跑现有栈，本节只是记录决策）：

**1. 事件队列**（替代 atom 桥）

- 键盘/鼠标事件不再直接 swap 状态，改为**入队**；
- 每帧开头统一消化：`handle-events(state, queue)` → tick → draw；
- 收益：事件顺序确定（例 23 回放严格精确）；改动集中在 input 层 + 帧头，对外契约不变；
- 参照：Racket big-bang（计时器线程发事件入队）、Elm（Msg 队列 + Scheduler 逐条原子消化 + rAF 批量渲染）。

**2. 画布注入**（引擎不再创建画布）

- 主画布是**唯一可见画布**，由页面/例题用绘图库创建并挂载：
  `(def c (g/bitmap 640 480))` → `(g/mount! c host)`；
- 引擎通过 `:canvas` 配置项接收 Surface 对象（兼容旧 `{:width :height}` 形式，内部兜底创建）；
- 引擎职责收缩为：拿 `element` 绑鼠标监听、每帧 `render!(命令, 主画布)`；
- 引擎侧旧栈（bigbang.canvas/target/draw）随迁移退役；
- 遗留决策点：`:to-draw` 书写风格（显式产出命令 vs 隐式目标糖）——迁移实施时定。

## 5. 模块职责

| 模块 | 职责 | 对应书里的 Delphi 机制 |
|---|---|---|
| `bigbang/core.cljs` | 启动/停止/重启、accumulator 调度（纯函数 `accumulate`）、事件监听分发、preload | TTimer、OnKeyDown、FormCreate/OnClose |
| `bigbang/canvas.cljs` | L1 画布对象：Surface 构造（element+ctx+尺寸）与挂载访问 | Image 组件、Picture Editor |
| `bigbang/target.cljs` | L1 目标生命周期：`*surface*` 每帧绑定、`draw-to!` 切换、clear/fade、`current-ctx` 逃生口 | BitBlt 目标管理 |
| `bigbang/draw.cljs` | 绘制助手 rect/text/sprite（immediate；数据化后为命令构造器 + render!） | Canvas 绘图 |
| `bigbang/graphics/surface.cljs` | 独立绘图库·L1 接口 ISurface（绘图目标契约） | ——（自建，超书） |
| `bigbang/graphics/surface/bitmap.cljs` | 位图实现：真画布（挂载 / 每帧渲染 / raw-ctx 逃生口） | ——（自建，超书） |
| `bigbang/graphics/surface/svg.cljs` | SVG 实现：命令 → `<svg>`（挂载实时显示 / svg-str 导出） | ——（自建，超书） |
| `bigbang/graphics/surface/recorder.cljs` | 记录器实现：调用记录成命令向量（测试断言，零渲染） | ——（自建，超书） |
| `bigbang/graphics/command.cljs` | 独立绘图库·命令语言：构造器（纯数据词汇表，可断言/可序列化）+ `render!` 解释器（递归走树，唯一副作用出口；换后端 = 加画布实现） | ——（自建，超书） |
| `bigbang/input.cljs` | 事件分发 + **keys-down 集合**、鼠标坐标（"按住方向键持续移动"语义） | GetKeyState 类语义 |
| `bigbang/math.cljs` | 抛物线/正弦/摆线/圆周、向量、AABB 与圆形碰撞、tile map（轨迹篇再加） | 例 17、27-31 直接消费 |

特效对照：

| 书例 | Canvas 实现 |
|---|---|
| 例 24 XOR 攻击 | `globalCompositeOperation = 'xor'` |
| 例 16/22 马赛克/残影 | offscreen canvas 叠加 / `:clear-mode :fade` |
| 例 3/4/8 多重滚动 | tile map 数据结构 + `ctx.translate` 相机 |
| 例 23 行动记录与重现 | `(tick, input)` 序列 + 从 `:init` 重放（不可变天赋） |

---

## 6. 目录结构

```
E:\coding\bigbang_engine\
├─ docs/
│  └─ ARCHITECTURE.md      # 本文档
├─ package.json            # dev 依赖仅 shadow-cljs
├─ shadow-cljs.edn         # :app 多 module + :dev-http 8080 public
├─ public/
│  ├─ index.html           # 静态目录页：40 个链接，零 JS
│  ├─ ex01.html            # 每个例题一个独立页面
│  ├─ ex02.html ...
│  ├─ graphics.html        # 独立绘图库演示（与引擎无关）
│  └─ assets/              # 素材（书里的 BMP 直接可用）
├─ src/
│  ├─ bigbang/             # ← 引擎（库本体，与例题零耦合）
│  │  ├─ core.cljs         #    循环调度（纯函数 accumulate + start!）
│  │  ├─ canvas.cljs       #    L1 Surface 构造/挂载
│  │  ├─ target.cljs       #    L1 目标生命周期（绑定/切换）
│  │  ├─ draw.cljs         #    immediate 绘制助手（引擎侧，待迁移）
│  │  ├─ input.cljs
│  │  ├─ graphics/         #    独立绘图库（与引擎零依赖）
│  │  │  ├─ command.cljs   #      命令语言：构造器词汇表 + render! 解释器
│  │  │  └─ surface/        #      ISurface 接口 + bitmap/svg/recorder 三实现
│  │  └─ math.cljs         #    （轨迹篇再加）
│  └─ examples/
│     ├─ ex01_icon.cljs    #    每个例题一个 ns：(def example {...}) + 3 行 main
│     ├─ ex07_stars.cljs
│     └─ ...
└─ test/
   ├─ bigbang/             # 引擎测试：纯函数 + fake-browser 接线测试
   └─ examples/            # 例题纯逻辑测试（cljs.test）
```

**页面化装载**：单 build（`:app`）多 module——`:bigbang-engine` 是引擎 chunk
（cljs.core + 引擎，输出 `bigbang-engine.js`），每个例题一个 module
（`:depends-on #{:bigbang-engine}`）出独立 JS：

```clojure
:modules {:bigbang-engine {:entries []}            ; 引擎 chunk → bigbang-engine.js
          :ex01           {:entries    [examples.ex01-icon]
                           :depends-on #{:bigbang-engine}
                           :init-fn    examples.ex01-icon/main}}
```

`exNN.html` = 静态标题 + `<div id="app">` + 两个 `<script>`
（bigbang-engine.js + exNN.js）。
**每个练习是真正独立的程序**，共享的只有引擎 chunk。目录页是纯静态 HTML 链接。

新例题的三个触点（全是机械动作）：`examples/exNN.cljs`、`public/exNN.html`、
shadow-cljs.edn 加一行 module。
例 39/40（编辑器）需要控件时用 canvas 自绘 UI 或少量原生 DOM helper，不引框架。

**发布为库**：`bigbang/*` 对 `examples/*` 零 require（发布边界已隔离）。
发布渠道：CLJS 源码包（Clojars/Git 依赖，消费者 `(:require [bigbang.core :as bb])`
→ `(bb/start! example mount)`）；可选 npm 包（`:target :npm-module` 出 JS 版）。

---

## 7. 工具链与工作流

- 开发：`npx shadow-cljs watch app` → 热重载 + browser REPL（8080）。
  改 `:on-tick` 参数保存即生效，浏览器不刷新——替代书上"调整平衡性"
  时 Delphi 的 F9 编译循环。
- 构建：`shadow-cljs release app`（Closure advanced 优化）出单文件产物。
- 不需要 deps.edn / leiningen；不需要 reagent/re-frame/pixi.js。

---

## 8. 测试策略

分层测试，逻辑 bug 必须在 node 编译期当场抓（截图只用于最终视觉验收，
不用于逻辑调试）：

- **纯逻辑层**：`on-tick`/`on-key`/碰撞/迷宫生成是纯函数 → `cljs.test`
  直接测，无 DOM。循环数学抽成纯函数 `accumulate`（`[state acc dt tick-ms
  on-tick]` → `[state' acc']`）——dt 并入、一帧补多步、余数跨帧累计、
  dt 上限（`cap-dt`）直接可测。
- **接线层（fake-browser）**：手写约 50 行假环境——假 canvas（ctx 记录调用
  可断言 fillRect 参数）、假 rAF 队列（测试逐帧驱动）、可控时钟、假事件注册表。
  测 `start!` 全链路：`:init` 必须执行且第一帧画的就是 init 状态（init 丢失
  当场爆红）、tick 次数与 tick-rate 一致、`stop-when` 触发即停、`stop-fn`
  拆装监听、按键分发换状态。
- `rng` 注入固定种子 → 可复现测试（例 7 平衡性调参）。
- 例 23 回放：`(tick, input)` 序列 + 不可变状态快照 = 像素级重现。
- 绘制逻辑经 fake ctx 记录器断言（引擎把假画布绑定为当前目标）。

---

## 9. 性能预算

结论：**瓶颈在 Canvas 2D 绘制调用次数，不在 ClojureScript**。
书例是 1990 年代 Pentium 能跑顺的负载（640×480、几十精灵、50Hz），
现代浏览器余量有两个数量级。

- 单次 `on-tick`（几十实体 map 变换）：微秒级。
- 每帧清屏 + 几十次 drawImage/fillRect：现代浏览器每帧可承受数千次调用。
- CLJS map 查找比 JS 字段访问慢几倍，但纳秒对微秒，此规模测不出。
- 若感觉卡：先用离屏缓存精灵/文字（drawImage 位块拷贝是最快路径），
  避免每帧反复切换 ctx 状态；再用 Chrome DevTools 性能面板看热点，
  局部下沉到 interop。

---

## 10. 明确不做的事

- 不上 reagent/re-frame/pixi.js/WebGL——依赖越少越专注书上真正的内容
  （精灵动画、滚动、碰撞、迷宫生成、生命竞争）。
- 引擎不做实体系统/ECS、场景图、音频——书没有，YAGNI。
- VCL 窗体/菜单外壳不还原（canvas + 少量 DOM 替代）。
- 不预先设计：引擎随例题增长——**检验标准是例 7 做完时引擎恰好够用
  且没有一个多余的抽象**；做完轨迹篇才加 math，做完特效篇才加 offscreen 助手。

---

## 11. Delphi → ClojureScript 概念映射

| 书里的 Delphi | big-bang 模型 |
|---|---|
| TTimer Interval=20 / OnTimer | `:tick-rate 20` + `:on-tick` |
| Canvas 绘图 / Image 组件 | `:to-draw` → 引擎当前 Surface（隐式目标） |
| OnKeyDown / OnMouseDown | `:on-key` / `:on-mouse` |
| FormCreate 初始化 | `:init` |
| 结束条件（如星星全陨落） | `:stop-when` |
| record 类型（角色记录型态） | CLJS map（不可变状态） |
| BitBlt 双缓冲 | 浏览器自带双缓冲；offscreen 用于缓存/合成 |
| Randomize | `rng` 注入（可固定种子） |
| Form / 主菜单 | state 里的 `:phase` + hash 路由目录页 |
