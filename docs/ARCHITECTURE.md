# bigbang_engine 架构设计

> 用 ClojureScript 练习《Delphi 经典游戏程序设计 40 例》（自译本：
> `E:\coding\pdf_trans\books\delphi_games40\out\delphi_games40_zh_full.pdf`，657 页）。
>
> 核心思想：写一个约 300 行的 big-bang 内核（复刻 HTDP `2htdp/universe` 模型），
> 书中 40 个例题每个都是一个提供纯函数 handler 的 namespace。
> 项目名与 HTDP 的 `big-bang` 呼应。
>
> **架构演进**：绘图子系统已独立成库（`bigbang.graphics.*`，命令数据 + 解释器 +
> ISurface 三实现），引擎已迁移为它的用户（事件队列 + 画布注入 + 数据式绘制）。
> 本文档为实施后的现状 + 全部架构决策记录。

---

## 1. 总体分层

```
┌──────────────────────────────────────────────────┐
│  examples/     40 个例题（书的内容）                │  ← 纯函数集合
│    :on-tick    纯函数：state → state'             │
│    :on-draw    纯函数：state → 命令清单（绘制唯一路径）│  ← 图形值 = 命令树（纯数据）
├──────────────────────────────────────────────────┤
│  bigbang/      引擎（唯一"框架"部分，可独立发布）    │
│    core.cljs     事件队列 + accumulator 调度 + 画布/挂载归一化 + 清单解释
│    input.cljs    DOM 事件 → 数据事件入队
│    graphics/     独立绘图库（命令语言 + ISurface 三实现）
│    math.cljs     轨迹/碰撞/向量（轨迹篇再加）        │
├──────────────────────────────────────────────────┤
│  浏览器平台     Canvas 2D / rAF / DOM              │
└──────────────────────────────────────────────────┘
```

### 架构速览（五要点）

1. **surface = 画布 + 笔**——"板+笔焊死"的对象：element + ctx + 尺寸 + 方法。
   三个后端：bitmap（真画布，每帧渲染）/ svg（矢量导出、挂载实时显示）/
   recorder（记录调用，测试断言）。
2. **清单 = 纯数据 IR（动词表）**——条目是 `[:关键词 参数 …]` 向量（数据侧），
   零依赖、不碰画布；语义读法是动词派（元素 = 要执行的动作，后画盖前画）。
   书写纪律：**名词派为主**（image.cljs 组合层，ADR #23），动词直写穿插
   （inline asm）；IR 是多方消费的交接面（断言/回放/换后端/优化/名词层产物），
   规范权威 = 解释器 case 表 + §5.1 词汇规范表。
3. **引擎自动注入画布；`:on-draw` 回调生成绘制命令**——`:surface [w h]` 时
   引擎代建并挂载（缺省 `<div id="bigbang-app">`，个别页面才配 `:mount`）；
   on-draw 纯函数，形参按需声明（`fn[s]`，用素材才写 `fn[s assets]`）。
4. **绘制时引擎调用 `interpreter/render!`**——每帧顺序：①消化事件队列 →
   ②固定步长 accumulate（on-tick）→ ③清屏/fade → ④render! 一条一条解释
   清单（逐条映射为 Surface 方法调用）。
5. **清单中可插入 `[:draw f]` 临时直绘（唯一逃生口，罕见）**——它**也是
   数据式命令**：立即绘制并没有当场发生，动作被封装进函数对象（`[:draw f]`），
   解释器解释到它的时候才执行。逃生口同样遵守"先收集、后执行"——
   函数即指令，只是这条指令是延迟引爆的；代价：该条目不可断言/不可序列化。

**两条数据流**（架构骨架）：

```
逻辑流：事件队列/时钟 ──→ on-tick(纯函数) ──→ state'（纯数据，结构性共享）
绘制流：state ──→ on-draw(纯函数) ──→ 图形值（命令树） ──→ render! 解释器 ──→ Surface ──→ 像素
```

**state 纯参数流**：状态以值的形式在循环参数中流动，引擎没有状态指针
（事件队列的 atom 是唯一可变桥——见 §3）。回调全部是纯函数：
旧状态进、新状态出，谁也不改谁的内部。

这条纪律换来的直接收益：

- 逻辑可用 `cljs.test` 无 DOM 测试；
- 例 23（行动记录与重现）只需记录 `(事件, tick)` 序列即可像素级回放。

---

## 2. 引擎契约（核心 API）

```clojure
;; 例题的全部（一个 map）：
{:init      "red"                              ; 双形态：纯数据 或 fn[rng]→state
 :surface   [640 480 "#000" "#fff"]            ; 画布四元组：宽、高、清屏底色、页面底色
                                               ; （[w h] 二元组亦可；或 ISurface 对象）
 :tick-rate 20                               ; 固定步长 ms（默认 20）
 :on-tick   (fn [s] ...)                     ; 时间推进（纯函数）
 :on-key    (fn [s key] ...)                 ; 事件（纯函数，经队列）
 :on-mouse  (fn [s pos] ...)                 ; pos = {:x :y :kind}
 :on-draw   (fn [s] [:rect ...])             ; 绘图 handler（唯一绘制路径）：产命令树
                                               ; 形参按需声明（ADR #20）；清单里可放 [:draw f] 逃生
 :stop-when (fn [s] ...)
 :clear-mode :solid                          ; 默认清屏（surface 有 fill 时铺底色）；:fade 为残影
 :assets    {:hero "assets/hero.bmp"}}       ; 可选：素材预加载
```

启动 `(bb/start! example)` —— 只收契约一个参数；返回 Promise<stop-fn>
（素材异步加载完成后 resolve，`.then` 里拿 stop-fn）。

关键决策：

- **`:init` 双形态**：纯数据（常量初始状态）或 `fn[rng]→state`（随机/计算初值）。
  引擎归一化一行：`(if (fn? init) (init rng) init)`。HTDP 的 big-bang 本来就传值；
  函数形态保留 rng 注入能力（例 7 固定种子复现）。
- **`:surface` 画布四元组（ADR #24）**：`[w h fill page-bg]`——宽、高、
  solid 清屏铺的底色（防透明洞）、页面底色（body）。后两项可省（`[w h]`
  二元组 = 透明擦除、不动页面）。或 ISurface 对象（页面创建并挂载——
  多画布/双视图进阶用法，底色页面色页面自管）。判定一行：`(satisfies? ISurface v)`。
- **`:mount` 挂载点入契约（通常不设）**：页面接线属于例题配置而非调用姿势——
  `start!` 收契约单参数，挂载元素 id 缺省 `bigbang-app`，页面统一
  `<div id="bigbang-app">`；个别页面 id 不同才配置 `:mount`。
  按 id 查找，找不到响亮失败（见 ADR #18）。
- **绘制唯一路径：`:on-draw` 产命令清单 → render! 解释（ADR #19/#21）**：
  on-draw 是纯函数（node 可测、可断言），副作用出口只有解释器一处。
  逃生 = 清单里的 `[:draw f]` 命令（临时直绘，罕见；函数即指令——该条目
  不可断言/不可序列化，fn 只用接口方法则后端无关，抓 raw-ctx 则 bitmap-only）。
  ImmediateRenderer 与风格开关已删（ADR #21：唯一路径 + 细粒度逃生，
  代替整例切换）。详见 §5.7 与 ADR #8/#14/#15/#16/#19/#20/#21。
- **`:on-draw` 形参按需声明（ADR #20）**：引擎恒传满尾参（未声明 `:assets`
  时 assets 为 `{}`），省略即尾参省略——**必需参数在前，assets 永远尾随**：
  数据式 `fn[s]` / `fn[s assets]`，命令式 `fn[s surface]` / `fn[s surface assets]`。
  忘声明 :assets 而取素材 → image 命令图源 nil 响亮报错（精确提示，替代
  drawImage 的神秘崩溃）。拒绝 ambient 取值函数——那状态指针复辟。
- **游戏阶段状态归例题管**：`:phase :menu/:playing/:over` 之类都在 state map 里，
  引擎只管时间与事件。
- **`:clear-mode :fade`**：残影/轨迹类例题不清屏，半透明覆盖实现拖尾。

### 固定步长循环（含 dt 上限补丁）

rAF 约 60fps，书里 TTimer 是 50Hz。引擎用 accumulator 模式：
**逻辑每 `tick-rate` ms 固定走一步，渲染每帧都跑**。
轨迹（抛物线/摆线）与下坠加速度都依赖固定 dt。

```clojure
(fn frame [state t-last acc]                 ; ← state 纯参数流
  (let [dt  (cap-dt (- (now) t-last))       ; dt 上限 100ms ← 必须有！
        state (reduce handle-ev state (drain! queue))  ; ① 消化事件队列
        [state acc] (accumulate state acc dt tick-rate on-tick)]  ; ② 固定步长
    (render! 主画布 (on-draw state assets))  ; ③ 渲染（数据式默认路径）
    (if (stop-when state) (stop!) (rAF #(frame state t acc)))))
```

`dt` 上限是死亡螺旋补丁：切到后台标签页再回来时，rAF 暂停了数秒，
若无上限 accumulator 会试图一次性补完几秒的 tick，页面冻结。
超过上限直接丢弃积压，语义为"暂停后继续"。

---

## 3. 事件队列（取代 atom 桥）

**问题**：键盘/鼠标事件来自帧外（浏览器事件循环），帧内循环参数够不着它们。
两个解法：

| 方案 | 做法 | 取舍 |
|---|---|---|
| A. atom 桥（旧） | 事件回调直接 swap 状态 | 事件即时生效；状态指针复活 |
| **B. 事件队列（定稿并已实施）** | 事件变数据入队；每帧头统一消化 | 顺序确定、可回放；**state 彻底纯参数流** |

**机制**：

```clojure
;; 输入层（input.cljs）：DOM 事件 → 数据事件入队
[:key "ArrowLeft"]                              ; 键盘按下（含按住重复）
[:mouse {:x 10 :y 20 :kind :move|:down|:up}]    ; 鼠标（画布内坐标）

;; 引擎每帧头：
state (reduce handle-ev state (drain! queue))   ; 按到达顺序逐条应用于状态

;; handle-ev：队列事件 → 例题回调
:key   → (on-key state key)
:mouse → (on-mouse state pos)
```

- **队列是引擎唯一的可变桥**——它必须可变（事件来自帧外），但状态不经过它
- `drain!` 原子取走全部待处理事件（帧内同步执行，事件回调不会穿插）
- **顺序 = 到达顺序**，且事件先于 tick 消化——同帧内"按键 → 推进"次序固定，
  例 23 回放天然精确
- 事件即数据（向量）——回放 = 把录制的事件序列重放进同一循环

**参照**：Racket big-bang（计时器线程发事件入队，单线程事件循环保证原子）、
Elm（Msg 队列 + Scheduler 逐条原子消化 + rAF 批量渲染 + Cmd 副作用即数据）。
两者共同的语义保证：world/model 私有于运行时、事件顺序 = 处理顺序、永不交错。

按住键的语义：keydown 自带按键重复（每 repeat 入一条 `[:key]`）——
与 Delphi OnKeyDown 的重复触发一致。

---

## 4. 状态不可变语义

每次回调返回**新值**，不是重建整个世界——持久化数据结构做结构性共享：

```
旧状态 s :  { :counter 3   :stars [...]   :config {...} }
                  │新建        │共享            │共享
新状态 s':  { :counter 4 ────┴────────────────┘
```

- 分配成本 ∝ **改动量**，不是状态总量；旧状态只是不再被引用，等 GC。
- 新架构下引擎连"状态指针"都没有——state 在帧参数里流，事件与 tick 产出
  新值直接传给下一帧。**全项目唯一可变点 = 事件队列的 atom**。

**纪律（必须守住）**：state 永远是纯 CLJS 数据（map/vector/number/string）。
若塞入 JS 对象并用 `aset` 原地改，共享失效——旧状态会跟着变，
回放、测试、快照全部悄悄坏掉。本地可变 scratch 用 `transient`，
算完 `persistent!` 再塞回去。

规模边界：几十个实体毫无压力；若某例题膨胀到数千活动对象
（大规模种群/粒子），热点局部下沉到 `transient`/可变 JS 数组，
对外 API 保持纯函数——常规分层，架构不动（粒子阶梯见 §5）。

---

## 5. 绘图（命令数据 + 解释器 + Surface）

### 5.1 图形值：绘图命令数据化（= IR）

`:on-draw` 产出**图形值**——一份命令清单，纯数据（动词表/IR，ADR #23）。
书写纪律：**名词派为主**（bigbang.graphics.image），动词直写穿插（inline asm）：

```clojure
:on-draw (fn [s assets]
  (img/underlay-xy (img/empty-scene 640 480)            ; 舞台（默认底色 = 默认背景色）
                   (:x s) (:y s)
                   (img/image (:hero assets))))          ; 名词：精灵贴 (x,y)
```

- **组合函数不画任何东西**——只产数据。整帧画面 = 一份可打印、
  可断言（结构相等）、可序列化的值。
- **副作用出口 = 解释器 render!**（引擎每帧调一次，唯一落笔点）：清单逐条
  解释为 Surface 方法调用（可换后端）；清单里的 `[:draw f]` 是受控逃生。
- **图形值 = 命令树**：扁平列表是树的无嵌套特例；作用域命令
  （`[:translate dx dy [子清单]]`，将来 `[:clip]`/`[:composite]`）形成嵌套。
  名词片段、动词直写**同语言、可混排**——解释器用显式任务栈展开嵌套
  （图样/精灵的命令树可达上千层，函数递归会爆调用栈），粒度随便。
- **命令集随例题生长**：未知命令忽略（前向兼容）+ 开发期警告兜底 typo
  （ADR #23）。现有：rect/circle/text/image/translate。
  特效篇加 composite（XOR）/clip。
- **清屏不在命令里**——`:clear-mode` 是引擎帧协议（每帧 render! 前执行）。

**词汇规范表**（人读版；可执行规范 = interpreter 的 case 表，二者同源）：

| 命令（IR 形状） | 语义 | 落到 Surface |
|---|---|---|
| `[:rect x y w h opts]` | 矩形 | `rect!` |
| `[:circle cx cy r opts]` | 圆 | `circle!` |
| `[:text s x y opts]` | 文本 | `text!` |
| `[:draw-image src x y opts?]` | 外部图像；opts {:sx :sy :sw :sh :dw :dh} 源裁剪 + 目标尺寸（缺省不缩放；例 2 图样表），src 自动解包 assets 条目 | `draw-image!` |
| `[:translate dx dy 子清单]` | 作用域：save→translate→子清单→restore | `save!`/`translate!`/`restore!` |
| `[:composite mode 子清单]` | 混合模式作用域（multiply≈位 AND、lighter≈位 OR——mask 手法精确等效） | `save!`/`composite!`/子清单/`restore!` |
| `[:copy-rect target target-rect source source-rect mode]` | 目标图先落地，再把 source 的 source-rect 按位运算 mode 合成到 target-rect（同尺寸原样拷贝、不同尺寸拉伸）；mode ∈ :copy/:and/:or/:xor（:copy 走 source-over） | render target + `save!`/`composite!`/`draw-image!`/`restore!` |
| `[:brush-copy target target-rect source source-rect color]` | 同 copy-rect，但 source 中 RGB 等于 color 的像素置透明（色键） | render target + `brush-copy!` |
| `[:draw f]` | 逃生：fn[surface] 即时执行 | 调用 f |

**IR 视角（清单为什么值得成为值）**：清单就是编译器意义上的 IR——
"先收集、后执行"的**交接面**。它有五个消费者，解释器只是最大的一个：

| 消费者 | 用 IR 做什么 |
|---|---|
| 测试断言 | 结构相等（数据对数据，与解释器无关） |
| 回放（例 23） | IR 可序列化 → (事件, tick) 序列重放成像素 |
| 换后端 | 同一份清单喂 bitmap/svg/recorder |
| 优化窗口 | 裁剪/批处理发生在"解释之前"的窗口期 |
| 名词层产物 | image 组合函数的输出就是清单片段 |

立即绘制并非"没有 IR"，而是"IR 画完即焚"——持有它的成本 ≈ 帧预算 0.2%
（§5.6 粒子阶梯），买到的是上表全部。这正是 ADR #1"绘制动作数据化"的贯彻。

### 5.2 命令与 ISurface 方法**不必一致**——故意不一致

| | 命令清单（IR 数据） | ISurface 接口（surface 方法） |
|---|---|---|
| 是什么 | 例题"能说的话"（数据格式） | 画布对象"能做的事"（能力面） |
| 消费者 | 解释器 render! | 解释器 + 引擎 + 页面 |

- 方法比命令多：mount!/unmount!（生命周期）、element/size（查询）、
  raw-ctx（逃生口）——都没有对应命令，它们由引擎和页面直接调用
- 命令到方法的映射不是一对一：`:translate` 一条命令 = save! + translate! +
  子清单 + restore! 四次调用——解释器是翻译官，不是转发器
- **红线**：命令数据里永远不出现生命周期与逃生口（没有 `[:mount]`、
  没有 `[:raw-ctx]`）——命令是"画什么"的纯描述

### 5.3 Surface：画布对象（浏览器 canvas 的封装）

```clojure
(deftype BitmapSurface [element ctx w h ...])   ; "板与笔焊死"打包成值
```

- 持有自己的位图元素、专属 ctx 和尺寸；多实例独立位图，各画各的
- **接口方法**（ISurface）：绘制原语（rect!/circle!/text!/draw-image!）、
  生命周期（mount!/unmount!）、状态作用域（save!/restore!/translate!）、
  查询（element/size）、逃生口（raw-ctx）——详见 docs/graphics-surface.md
- **三实现**：bitmap（每帧渲染）/ svg（导出/实时显示）/ recorder（测试断言）——
  同一命令语言喂给谁，就落到谁身上
- **实现能力差**：`raw-ctx` 与 `composite!` 的 xor 等非 CSS 混合模式仅 bitmap
  可用；svg 的 composite! 只映射 multiply/lighter，fade! 为 no-op
- **挂载决定可见性**：mount! = 放进宿主（可见）；unmount! = 撤下（内容保留）；
  clear! = 清内容（原地变空白）；不挂载 = 离屏缓冲
- **换宿主重挂 = 自动移动**（appendChild 语义）；撤下的画布位图内容不丢

### 5.4 离屏盖章与烘焙安放

离屏画布 = 不挂载的 Surface（看不见的内存位图）。

```clojure
;; map-cmds 是例题自己写的纯函数（不是库函数）：tiles 数据 → 底图命令
(defn map-cmds [tiles]
  (into [[:rect 0 0 640 480 {:fill "#2a5"}]]
        (for [t tiles]
          [:rect (:x t) (:y t) 32 32 {:fill "#b5651d"}])))

(def map-buf (g/bitmap 640 480))               ; 不挂载 = 离屏
(interpreter/render! map-buf (map-cmds tiles))         ; 烘焙：底图画一次，像素存进位图

;; 每帧：把 map-buf 整块当图源盖到可见画布上，再画主角
(interpreter/render! view [[:draw-image map-buf 0 0]
                   [:draw-image hero (:x s) (:y s)]])
```

**烘焙的安放（副作用位置）**——`:on-draw` 是纯函数，副作用放两处：

| 底图性质 | 烘焙位置 |
|---|---|
| 静态（关卡地图，整局不变） | 初始化时烘一次——页面/例题启动代码里（引擎外），纯度无恙 |
| 动态（方块会被吃掉等） | 默认**不烘焙**——on-draw 每帧直接把 tiles 翻译成命令（几百 tile 零压力，纯函数完美保持） |

性能真被逼到必须烘焙时：`on-draw` 里做**脏检查副作用**（记录上次烘焙的
tiles，变了才重烘）——数据模式契约的已知微小妥协，注释写明；
或等引擎做"图形树相等 → 位图缓存"的自动优化。

**离屏画布可以挂载**：挂载与否只是可见性——挂了就是页面上第二块可见画布
（小地图/预览窗），引擎不管理它（"一主 + N 从"：主画布引擎管，其余例题自管）。

### 5.5 颜色：命令里显式给，不做画布属性（决策记录）

曾讨论过"前景色/背景色作为画布属性保存并可修改"——**否决**（算了）。
理由：

1. 把状态塞回画布对象——"同样的命令在不同画布上颜色不同"是惊讶不是特性
   （演示页实验恰好证明了这一点）
2. 重复使用的颜色在例题里就是常量：`(def FG "#ffd700")`——零库机制
3. "换主题"用 state 驱动（颜色进 state，命令读 state）——比画布属性更灵活
   （两块画布还能不同主题）
4. 半途的实现已回滚；接口保持"板+笔+尺寸"的被动封装

### 5.6 粒子阶梯（规模升级路径）

| 规模 | 做法 |
|---|---|
| 几十~几百 | 常规：粒子 = state 向量，on-draw 逐粒子产命令（零特殊处理） |
| 几千 | 状态侧：类型化数组/可变结构逃逸通道；绘制侧：词汇表加 `[:particles pts r color]` 批处理命令（省 N 条命令向量构造） |
| 数万 | 瓶颈不在数据层在 draw call——离屏 sprite 盖章（位块拷贝比 fillRect 快 5~10 倍）/ 累积缓冲（拖尾类天然适配） |
| 十万+ | WebGL（超纲，本书没有此级别例题） |

### 5.7 渲染路径（单一解释 + [:draw] 逃生，ADR #21 已实施）

绘制没有策略选择——**唯一路径**：on-draw 产命令清单，引擎的 `render!` 解释器
逐条落到 Surface（graphics 子树只提供"怎么落"的手段，对引擎零依赖）：

```
on-draw（纯函数）→ 命令清单（值）──render! 解释──→ ISurface ──→ 像素
                          │
                          └─ [:draw f]：临时直绘逃生（函数即指令，罕见）
```

- **立即渲染器已删（ADR #21）**：`[:draw f]` 是它的严格泛化——整例立即 ≈
  一条包住全部的 `[:draw]`；命令还给出帧内混合粒度（95% 数据 + 5% 直绘）。
  数据式能覆盖全部例题（ADR #19 的论断），性能问题走批处理/烘焙（仍是数据）
- **[:draw f] 也是数据式命令**——"立即绘制"并没有当场发生：动作被封装进
  函数对象，解释器解释到它的时候才执行。逃生口不破坏"先收集、后执行"——
  清单里只是多了一条延迟引爆的指令
- **[:draw f] 的代价**（受控例外，修订 ADR #10 红线）：函数即指令——该条目
  不可断言/不可序列化（记录器只保序）；fn 只用 ISurface 方法则后端无关，
  抓 raw-ctx 则 bitmap-only
- **纯度语义**（ADR #8 → #19 → #21 演进）：immediate 曾是默认书写风格 →
  数据式默认 + 命令式逃生 → **唯一数据路径 + 帧内逃生命令**
- 例 1：on-draw 纯函数产命令树，画面直接 node 断言；
  纪律——**练习用数据式，[:draw] 留给真需要的瞬间**

### 5.8 纯度演进（副作用出口的收缩史）

| 阶段 | 绘图签名 | 纯度 | 副作用在哪 |
|---|---|---|---|
| 早期设计 | `[state assets ctx]` | 不纯——例题自己摸 ctx | to-draw 内部 |
| 隐式目标（已废弃） | `[state assets]` | 半纯——调助手，助手摸 ctx | draw 助手 |
| **当前** | `[state assets] → 图形值` | **纯函数（默认风格）** | 引擎的 render! 调用 |

不纯的地方有且只有一个（render!），且完全离开例题的代码——
早期原则（"唯一不纯在 to-draw，只处理 ctx"）的终态。
ADR #19 补上最后一环：**纯路径即默认路径**，不纯须显式声明。

### 5.9 名词组合层（image，ADR #22 首版）

动词派/名词派两套拼写并存（ADR #9 的"同语言可混排"开张）。
三层管线（编译器经典分层）：

```
名词（image.cljs："图是什么"，组合图值）
  → 翻译成动词表（命令清单 = 中间表示 IR，透明数据）
    → 翻译成绘制函数（interpreter/render! → ISurface → ctx）
```

- **Image = 命令树片段**（透明数据，可打印/可断言）——不是 2htdp 的不透明值；
  组合 = 平移包装拼接，**解释器零改动**（`[:translate]` 的子清单已覆盖）
- **舞台 = `img/empty-scene w h opts`**（2htdp 同名同角色）：组合从这里起底，
  underlay-xy 的坐标都以整帧为参照；**必画底板矩形**，默认底色 = backdrop
  （默认背景色，与页面画布 CSS 约定一致），opts {:fill …} 可覆盖；
  `:fade` 残影例题不适用（不透明底板会盖掉拖尾）
- **锚定约定**：外接框左上角（对齐 canvas/Delphi 坐标习惯；2htdp 用中心——
  有意偏离，ADR #22）
- **图与位置分离**：`icon` 是命名一次的静态图值，`x/y` 是 underlay-xy 的动态参数——
  名词派天然把二者拆开（动词派里位置混在指令参数中）
- **坐标一律相对画板（整帧原点）**：舞台不是坐标容器，只是最底层的一块
  矩形；underlay-xy/overlay-xy 的嵌套只表达 z-order（谁盖谁），不表达坐标包含——
  展开后是平级的兄弟条目（各自独立 translate，锚点都是画板原点）。
  别读成 HTML 的"子元素相对父元素"；容器级坐标系（滚动镜头等）是
  `[:translate]` 作用域嵌套的活，名词层现在不做
- 首发词汇：`rect`/`circle`/`text`/`image`（图元）+
  （名词层用名词：crop 参数 {:x y w h}；IR 动词表键仍 :draw-image
  {:sx :sy :sw :sh}，执行侧接口 draw-image!——三层命名各司其职）+
  `empty-scene`（舞台）+ `overlay`/`overlay-xy`/`underlay`/`underlay-xy`
  （组合；2htdp 同名同语义）+ `copy-rect`/`brush-copy`（位运算/色键矩形合成，
  例 3，ADR #28/#29）。
  overlay/overlay-xy（ADR #26）已兑现尺寸感知组合：图元 meta 携带尺寸；
  overlay-xy = 2htdp overlay/xy 等价实现（Clojure 名称不允许含 /，取短横线）；
  beside 等后续组合同路线再加
- `[:draw f]` 进不了名词层：直绘爆发不可定位/不可变换（叶子级旁路，与
  raw-ctx 同规则）
- 词汇纪律：不抄 2htdp 全家桶，词汇随例题生长

---

## 6. 独立绘图库（bigbang.graphics.*，已落地并接入引擎）

```
例题   :on-draw 产命令清单（唯一路径）
          │清单里可以有 [:draw f] 逃生（临时直绘，罕见）
          ▼
  render! 解释器：逐条映射为绘制调用（ADR #21：策略层已删）
                         ▼
  ISurface 画布接口 + 三实现：bitmap（每帧渲染）/ svg（导出）/ recorder（测试）
                         ▼
  L0 平台 ctx
```

- **公共面只有两个**：`img/*`（名词组合，产清单）+ `interpreter/render!`（解释器，执行）——清单是数据，画布是目标，解释器是执行者；词汇规范 = 解释器 case 表 + §5.1 词汇规范表
- **换后端 = 加一个 ISurface 实现**（SVG/记录器已实现）；词汇表随例题生长（未知命令忽略）
- **画布对象多实例独立**：挂载决定可见性，各画各的；离屏盖章 = 画布当图源传给 image 命令
- **与引擎解耦双向成立**：绘图库不知道引擎（可脱离引擎独立使用）；引擎只是它的用户
- 接口逐个讲解与使用示例：**docs/graphics-surface.md**

---

## 7. 模块职责

| 模块 | 职责 | 对应书里的 Delphi 机制 |
|---|---|---|
| `bigbang/core.cljs` | 事件队列消化、accumulator 调度（纯函数 `accumulate`）、:surface 归一化、素材 preload、生命周期 | TTimer、OnKeyDown、FormCreate/OnClose |
| `bigbang/input.cljs` | DOM 事件 → 数据事件入队（`[:key k]` / `[:mouse pos]`）、监听装拆 | OnKeyDown/OnMouseDown |
| `bigbang/graphics/surface.cljs` | ISurface 接口（绘图目标契约） | ——（自建，超书） |
| `bigbang/graphics/surface/bitmap.cljs` | 位图实现：真画布（挂载 / 每帧渲染 / fade / raw-ctx 逃生口） | Image 组件、BitBlt |
| `bigbang/graphics/surface/svg.cljs` | SVG 实现：命令 → `<svg>`（挂载实时显示 / svg-str 导出） | ——（自建，超书） |
| `bigbang/graphics/surface/recorder.cljs` | 记录器实现：调用记录成命令向量（测试断言，零渲染） | ——（自建，超书） |
| `bigbang/graphics/image.cljs` | 名词组合层：Image = 命令树片段，图元 + underlay-xy/overlay/copy-rect/brush-copy 组合（名词派拼写，ADR #22/#27/#28/#29） | ——（自建，超书） |
| `bigbang/graphics/interpreter.cljs` | 命令解释器：`render!` 逐条落到 ISurface（执行侧，显式任务栈走树；换后端 = 加画布实现；`[:draw f]` 逃生） | ——（自建，超书） |
| `bigbang/math.cljs` | 抛物线/正弦/摆线/圆周、向量、AABB 与圆形碰撞、tile map（轨迹篇再加） | 例 17、27-31 直接消费 |

特效对照：

| 书例 | 实现 |
|---|---|
| 例 24 XOR 攻击 | `[:composite "xor" 子命令]`（特效篇加命令）或 raw-ctx |
| 例 16/22 马赛克/残影 | 离屏位图 / `:clear-mode :fade` |
| 例 3/4/8 多重滚动 | tile map 数据结构 + `[:translate]` 相机命令 |
| 例 23 行动记录与重现 | 事件队列顺序确定 + 不可变状态 = 序列重放即像素重现 |

---

## 8. 目录结构

```
E:\coding\bigbang_engine\
├─ docs/
│  ├─ ARCHITECTURE.md       # 本文档
│  ├─ graphics-surface.md   # 绘图画布使用指南（ISurface 接口逐个讲解 + 示例）
│  └─ architecture-discussion.md  # 架构讨论存档（历史对话）
├─ package.json             # dev 依赖仅 shadow-cljs
├─ shadow-cljs.edn          # :app 多 module + :dev-http 8080 public
├─ public/
│  ├─ index.html            # 静态目录页：40 个链接，零 JS
│  ├─ ex01.html             # 每个例题一个独立页面
│  ├─ ex02.html ...
│  └─ assets/               # 素材（书里的 BMP 直接可用）
├─ src/
│  ├─ bigbang/              # ← 引擎（库本体，与例题零耦合）
│  │  ├─ core.cljs          #    事件队列 + accumulator 调度 + 画布/挂载归一化 + 清单解释
│  │  ├─ input.cljs         #    DOM 事件 → 数据事件入队
│  │  ├─ graphics/          #    独立绘图库（与引擎零依赖）
│  │  │  ├─ image.cljs      #      名词组合层：Image = 命令树片段 + underlay-xy/overlay/copy-rect/brush-copy 组合（ADR #22/#28/#29）
│  │  │  ├─ interpreter.cljs #     命令解释器：render! 逐条落画布（执行侧，唯一落笔点）
│  │  │  └─ surface/        #      ISurface 接口 + bitmap/svg/recorder 三实现
│  │  └─ math.cljs          #    （轨迹篇再加）
│  └─ examples/
│     ├─ ex01_icon.cljs     #    每个例题一个 ns：(def example {...}) + main
│     ├─ ex07_stars.cljs
│     └─ ...
└─ test/
   ├─ bigbang/              # 引擎测试：纯函数 + fake-browser 接线测试
   │  └─ graphics/          # 绘图库独立测试
   └─ examples/             # 例题纯逻辑测试（cljs.test）
```

**页面化装载**：单 build（`:app`）多 module——`:bigbang-engine` 是共享 chunk
（cljs.core + 引擎 + 绘图库，输出 `bigbang-engine.js`），每个例题一个 module
（`:depends-on #{:bigbang-engine}`）出独立 JS。

```clojure
:modules {:bigbang-engine {:entries []}            ; 共享 chunk → bigbang-engine.js
          :ex01           {:entries    [examples.ex01-icon]
                           :depends-on #{:bigbang-engine}
                           :init-fn    examples.ex01-icon/main}}}
```

`exNN.html` = 静态标题 + `<div id="app">` + 两个 `<script>`
（bigbang-engine.js + exNN.js）。
**每个练习是真正独立的程序**，共享的只有引擎 chunk。目录页是纯静态 HTML 链接。

新例题的三个触点（全是机械动作）：`examples/exNN.cljs`、`public/exNN.html`、
shadow-cljs.edn 加一行 module。
例 39/40（编辑器）需要控件时用 canvas 自绘 UI 或少量原生 DOM helper，不引框架。

**发布为库**：`bigbang/*` 对 `examples/*` 零 require（发布边界已隔离）。
发布渠道：CLJS 源码包（Clojars/Git 依赖，消费者 `(:require [bigbang.core :as bb])`
→ `(bb/start! ex)`）；可选 npm 包（`:target :npm-module` 出 JS 版）。

---

## 9. 工具链与工作流

- 开发：`npx shadow-cljs watch app` → 热重载 + browser REPL（8080）。
  改 `:on-tick` 参数保存即生效，浏览器不刷新——替代书上"调整平衡性"
  时 Delphi 的 F9 编译循环。
- 构建：`shadow-cljs release app`（Closure advanced 优化）出单文件产物。
- 不需要 deps.edn / leiningen；不需要 reagent/re-frame/pixi.js。

---

## 10. 测试策略

分层测试，逻辑 bug 必须在 node 编译期当场抓（截图只用于最终视觉验收，
不用于逻辑调试）：

- **纯逻辑层**：`on-tick`/`on-key`/碰撞/迷宫生成是纯函数 → `cljs.test`
  直接测，无 DOM。循环数学抽成纯函数 `accumulate`——dt 并入、一帧补多步、
  余数跨帧累计、dt 上限（`cap-dt`）直接可测。
- **`:on-draw` 可断言**：产出图形值（纯数据）→ 命令向量结构相等断言，零 DOM
  （数据式是默认风格，绝大多数例题的绘制直接可测）。
- **接线层（fake-browser）**：手写假环境——假 canvas（ctx 记录调用可断言
  fillRect 参数）、假 rAF 队列（测试逐帧驱动）、可控时钟、假事件注册表。
  覆盖：init 双形态（数据/函数）、事件队列顺序消化、tick 对账、`stop-when`
  触发即停、`stop-fn` 拆装、鼠标事件坐标、fade 模式。
- **绘图库独立测试**：解释器用 recorder（调用序列 == 断言）与 svg
  （字符串断言）验证，零 DOM。
- `rng` 注入固定种子 → 可复现测试（例 7 平衡性调参）。
- 例 23 回放：事件队列顺序确定 + 不可变状态 = 序列重放即像素重现。
- bitmap 实现依赖浏览器 DOM——由演示页人工验收；逻辑测试用 svg/recorder 覆盖。

---

## 11. 性能预算

结论：**瓶颈在 Canvas 2D 绘制调用次数，不在 ClojureScript**。
书例是 1990 年代 Pentium 能跑顺的负载（640×480、几十精灵、50Hz），
现代浏览器余量有两个数量级。

- 单次 `on-tick`（几十实体 map 变换）：微秒级。
- 每帧清屏 + 几十次 drawImage/fillRect：现代浏览器每帧可承受数千次调用。
- 命令数据化的解释开销：每条命令一个向量分配 + case 分发，纳秒级——
  占帧预算 0.03% 以下，测不出。
- CLJS map 查找比 JS 字段访问慢几倍，但纳秒对微秒，此规模测不出。
- 若感觉卡：先用离屏缓存精灵/文字（drawImage 位块拷贝是最快路径），
  再用 Chrome DevTools 性能面板看热点，局部下沉到 interop。
- **已记录、暂不实施的引擎级优化**：静态世界（无 `on-tick`、`state` 只在
  按键/鼠标时变，如例 3）目前仍每帧清屏 + 重放命令树。可在帧循环比较
  `state`（`identical?`），未变则跳过清屏与 `render!`——不改变 `on-draw`
  唯一路径，也保留纯函数语义；等有例题真正需要时再做，届时补 ADR 与测试。
  它省的是每帧重复落笔，不省载入时的首帧渲染与 dev 包解析开销。
- 粒子规模阶梯见 §5.6——数万级时 draw call 才是真瓶颈（数据层不是）。

---

## 12. 架构决策记录（ADR）

| # | 决策 | 理由 | 状态 |
|---|---|---|---|
| 1 | 命令数据化（:to-draw 产图形值，render! 解释） | 画面可断言（结构相等）、可换后端、可序列化；例题侧语法与 immediate 几乎一致（包一层 `[]`） | ✅ 已实施 |
| 2 | 事件队列（事件入队，帧头消化） | 顺序确定 → 回放精确；state 彻底纯参数流（连状态指针都没有）；参照 Racket big-bang / Elm | ✅ 已实施 |
| 3 | 画布注入（:surface 接 ISurface 或 [w h]） | 引擎变纯调度器；多画布/双视图自然支持；挂载归创建者 | ✅ 已实施 |
| 4 | :init 双形态（数据 / fn[rng]） | HTDP big-bang 本来传值；函数形态保留 rng 注入（例 7） | ✅ 已实施 |
| 5 | :canvas → :surface 字段改名 | 字段名与类型名一致 | ✅ 已实施 |
| 6 | 画布模块改名 canvas → surface | 引擎侧与库侧术语统一（Surface = 画布对象） | ✅ 已实施 |
| 7 | 前景/背景色作为画布属性 | **否决**——状态塞回画布对象 = 惊讶不是特性；def 常量/state 驱动零机制替代；演示实验证明了怪异 | ❌ 否决 |
| 8 | :draw! 命令式为书写风格 | **反转**（初版否决）：作者体验优先；画面断言由接线层 ctx 记录器覆盖；数据式（:to-draw）保留为可选糖；**例题二选一不混用** | ♻️ 默认面已由 #19 反转 |
| 9 | 裸命令与组合子"混用" | 同一门命令语言的两种粒度（扁平 = 树的退化形态），解释器递归处理 | ✅ 设计定稿（组合子层未建） |
| 10 | 命令与 ISurface 方法不必一一对应 | 不同契约：描述 vs 能力；映射在解释器（一条命令可调多次方法）；红线：命令无生命周期/逃生口 | ♻️ 逃生口已由 #21 修订（[:draw f] 受控例外；生命周期仍禁止） |
| 11 | 离屏烘焙安放 | 静态底图=初始化烘一次；动态=默认每帧直产（书规模够）；脏检查为已知微小妥协 | ✅ 设计定稿 |
| 12 | 粒子阶梯 | 几百常规 / 几千批处理命令+类型化数组 / 数万盖章累积 / WebGL 超纲 | ✅ 设计定稿 |
| 13 | 颜色决策纯函数化 | pick-fill（显式 :fill > fg > 回落）曾被提议做画布属性缺省色——随 #7 一并否决 | ❌ 随 #7 否决 |
| 14 | 渲染策略注入（Renderer 接口 + Data/Immediate 两实现 + 糖归一化） | 引擎零绘制知识；第三种渲染风格 = 加实现；混用已否决（ADR #15） | ✅ 已实施 |
| 15 | 例题绘制风格二选一，不混用；interpreter/render! 不暴露给业务端（引擎 DataRenderer 内部调用；独立使用绘图库的页面/工具除外） | 业务端混用两种笔迹 = 惊讶与不可测；引擎契约保持单一 | ♻️ 已由 #21 修订（单一数据路径，[:draw f] 为帧内逃生） |
| 16 | 移除 :to-draw/:draw! 糖键，契约统一为 :renderer 直注 | 不混用定稿后糖键失去存在意义；依赖注入统一（init/surface/renderer 三件套） | ♻️ 已由 #19 修订 |
| 17 | Renderer 从 graphics 子树上移到引擎层（bigbang.renderer） | 策略驱动是引擎职责（何时画/画多少由引擎调度）；graphics 回归"纯落笔手段"，子树对引擎零依赖 | ♻️ 随 #21 删除（策略层消失） |
| 18 | 挂载点入契约 :mount（元素 id，默认 "bigbang-app"，通常不设），start! 只收契约一个参数 | 页面接线属于例题配置而非调用姿势——与 :init/:surface/:renderer 同为注入项，契约自足；页面统一 bigbang-app div，个别 id 不同才配置；ISurface 注入时不查挂载点 | ✅ 已实施 |
| 19 | 绘图函数 handler 化：`:on-draw` 入契约（数据式 2 参产命令树 / 命令式 3 参拿画布），`:renderer` 退化为风格开关（**缺省 :data**，:immediate 显式声明；Renderer 实例直注保留） | 默认路径 = 纯路径（node 可测/可断言/可回放）；命令式与 raw-ctx 同构为显式逃生口——**默认纯，不纯须声明**；修订 #16 的实例直注必填与 #8 的 immediate 默认 | ♻️ 风格开关已由 #21 删除（on-draw 剩唯一路径） |
| 20 | `:on-draw` 形参按需声明：引擎恒传满尾参（未声明 `:assets` 时 `{}`），**必需参数在前，assets 永远尾随**——数据式 fn[s]/fn[s assets]，命令式 fn[s surface]/fn[s surface assets] | 大多数例题无素材——`fn[state]` 成常态书写；assets 尾随使省略即尾参省略，零分派机制；忘声明 :assets 由 image 命令图源 nil 响亮报错兜底；拒绝 ambient 取值函数（状态指针复辟，破纯度/多世界/回放） | ♻️ 命令式形态已由 #21 收编为 [:draw] |
| 21 | 删除 ImmediateRenderer/Renderer 协议/`:renderer` 风格开关——**绘制唯一路径 = on-draw 产清单 → render! 解释**；逃生收编为命令词汇 `[:draw f]`（把画布交给 fn[surface] 即时执行，帧内临时直绘） | 数据式覆盖全部例题（ADR #19 论断），性能出口是批处理/烘焙（仍是数据）；[:draw f] 是 ImmediateRenderer 的严格泛化（整例立即 ≈ 一条包住全部的 [:draw]），还给出帧内混合粒度；函数即指令——该条目不可断言/不可序列化，fn 只用接口方法则后端无关；修订 #10 红线（逃生口受控例外）、#15（不再二选一）、#19（开关消失） | ✅ 已实施 |
| 22 | 名词组合层开张（bigbang.graphics.image 首版）：**Image = 命令树片段**（透明数据），图元 rect/circle（外接框左上角锚定）+ 组合 place（平移包装拼接）；解释器零改动，与动词派逐行混排 | 三层管线确认：名词（图是什么）→ 动词表（IR）→ 绘制函数——image 层是纯函数编译器，零引擎耦合、试错成本趋近零；锚定沿用左上角（对齐 canvas/Delphi，有意偏离 2htdp 中心对齐）；overlay/beside 等尺寸感知组合需 Image 带边界元数据——等例题逼出来；[:draw f] 不可定位，进不了名词层 | ✅ 首版已实施 |
| 23 | **书写纪律：名词为主，动词穿插**（手写 IR = inline asm，仅表达力缺口时用）；**IR 直写默认禁止——IR 是机器友好（生成/断言/解释）对人类不友好，例题永远名词派**（用户裁定，例 2 曾违规已返工）；**词汇层（cmd 构造器）解散**——command.cljs 删除，IR 规范唯一权威 = 解释器 case 表（可执行）+ §5.1 词汇规范表（人读）；未知命令忽略 + 开发期警告兜底 typo | IR 是多方消费的公共交接面（断言/回放/换后端/优化窗口/名词层产物——见 §5.1），不该被任何一方"拥有"；构造器是动词派时代的入口，#22 入口上移后失去顾客；删掉后加词从两处变一处（解释器一处）；贯彻 ADR #1"绘制动作数据化"到底。拼写约定（c525b24 走 cmd/*）随之反转；**例题注释只写业务功能——引擎技术细节归 ARCHITECTURE，例题文件不出现 ADR/架构词汇**（用户裁定） | ✅ 已实施 |
| 25 | `[:draw-image]` 命令长出源裁剪：`[:draw-image src x y {:sx :sy :sw :sh}]`——三后端 draw-image! 同步加 opts 参数（bitmap 九参 drawImage / svg 嵌套 svg viewBox 开窗 / recorder 记录完整形状） | 例 2 逼出：图样贴图需要从 256×256 图样表裁 16×16（原书 CopyRect 手法）；正是"词汇随例题生长"（ADR #1）的第一个真实案例；无 opts 兼容旧三参形态 | ✅ 已实施 |
| 26 | 名词层尺寸元数据 + overlay 兑现（ADR #22 预留的"例题逼出来"）：图元产物以**向量 meta** 携带 {:width :height}（meta 不参与结构相等——断言零影响）；overlay = 中心对齐叠加（2htdp 同语义：参数 1 最上、尺寸取并集）；text 无静态尺寸不携带（overlay 遇到即报错）；place/scene 产物是定位片段不携带（不可再 overlay；该 API 已由 #27 删除） | 尺寸感知组合是 overlay 的前提——meta 侧车方案让数据形状不变（IR 断言兼容）且组合可递归携带（并集尺寸）；2htdp 语义对齐（中心对齐/参数序/并集）；词汇对齐规则执行（2htdp 同名同语义） | ✅ 已实施 |
| 24 | `:surface` 升为画布四元组 `[w h fill page-bg]`（后两项可省）：fill = solid 清屏铺的底色（不再透明擦除），page-bg = body 页面底色；**吸收并删除 `:background` 独立契约键**（参照 Gleam 版 background 子句后的一天内再收敛） | 画布的视觉环境（尺寸/底色/页面色）聚在一处——契约减一个独立字段；fill 从协议层根除透明洞（experiment 61aafdb 前后：无舞台层时 panel 外 24px 透白）；fade 分支不铺色（拖尾语义不变）；舞台底板矩形仍在清单里（数据自足/导出不受影响，fill 只是清屏兜底） | ✅ 已实施 |
| 27 | 删除 image 层的 `place`/`place-all`：定位只用 2htdp 同名组合（`underlay-xy`/`overlay` 等），库不封装坐标或批量平铺；例 2 改为 `underlay-xy` 折叠 | 对照 2htdp 学习的目标优先于便利性——自造 API 会让"看图说话"偏离原库语义；`place` 的左上角锚定与 `underlay-xy` 重叠且名不在 2htdp；批量封装等例题真正需要时再谈（沿用 #22"等例题逼出来"） | ✅ 已实施 |
| 28 | 新增 `[:copy-rect target target-rect source source-rect mode]` + `image/copy-rect`：把 source 的 source-rect 按位运算合成到 target 的 target-rect（同尺寸原样拷贝、不同尺寸拉伸）；mode ∈ :copy/:and/:or/:xor，由解释器映射到 canvas gCO（:copy → source-over；:and/:or/:xor → multiply/lighter/xor）；`draw-image!` 增添 :dw/:dh 目标尺寸（bitmap 九参 drawImage / svg 嵌套 svg + preserveAspectRatio=none） | 例 3 的软件 sprite 需要"图块按位运算搬到目标图"（原书 CopyRect 手法）。图像是值、命令树可延迟合成——**不需要离屏画布，也不需要 id 注册表**；位运算关键字在解释器映射，后端只管 gCO；:and/:or 用 multiply/lighter 近似（mask 手法精确等效），沿用 #25 的词汇生长路线；:copy 不用 canvas 的 copy 运算符——它会连矩形外的像素一起擦掉，源图不透明时 source-over 才等价于 CopyRect | ✅ 已实施 |
| 29 | 新增 `[:brush-copy target target-rect source source-rect color]` + `image/brush-copy`（原书 BrushCopy）：同 copy-rect，但 source 中 RGB 等于 color 的像素置透明；ISurface 新增 `brush-copy!`，位图后端用临时 canvas + getImageData 逐像素去色键（颜色由浏览器解析），svg 无色键能力退化为普通贴图 | 色键必须看像素，canvas gCO/CSS filter 都表达不了——这次离屏缓冲是**后端实现细节**（不进契约），与 #28"IR 延迟合成"不矛盾；位图是唯一有像素访问的后端（raw-ctx 同规则），svg 是矢量投影按既有惯例近似；API 形状与 copy-rect 对称，学习成本低 | ✅ 已实施 |
| 30 | `interpreter/render!` 从函数递归改为**显式任务栈**：`[:cmds]`/`[:cmd]`/`[:save-*]`/`[:draw-source]`/`[:restore]` 任务后进先出，语义与调用顺序不变 | copy-rect/brush-copy 把整棵目标图嵌进命令，图样/精灵场景的命令树深度 = 贴图块数（例 3 约千层、例 2 约千层），递归直接爆浏览器调用栈（RangeError 在首帧渲染时被 start! 的 catch 记为启动失败）；深度是数据属性，只能把栈帧搬到堆上——命令词汇与名词层零改动 | ✅ 已实施 |

---

## 13. 明确不做的事

- 不上 reagent/re-frame/pixi.js/WebGL——依赖越少越专注书上真正的内容
  （精灵动画、滚动、碰撞、迷宫生成、生命竞争）。
- 引擎不做实体系统/ECS、场景图、音频——书没有，YAGNI。
- 画布对象不做颜色属性、样式栈、场景树——保持"板+笔+尺寸"的被动封装（见 ADR #7）。
- 命令数据里不出现生命周期——mount 永远在接口层；逃生口只有 `[:draw f]`
  一条受控例外（函数即指令，见 ADR #21），raw-ctx 仍只在接口层（见 ADR #10）。
- VCL 窗体/菜单外壳不还原（canvas + 少量 DOM 替代）。
- 不预先设计：引擎随例题增长——**检验标准是例 7 做完时引擎恰好够用
  且没有一个多余的抽象**；做完轨迹篇才加 math，做完特效篇才加 composite/clip 命令。

---

## 14. Delphi → ClojureScript 概念映射

| 书里的 Delphi | big-bang 模型 |
|---|---|
| TTimer Interval=20 / OnTimer | `:tick-rate 20` + `:on-tick` |
| Canvas 绘图 / Image 组件 | `:on-draw` 绘图 handler 产命令树 → `render!` 解释 → Surface |
| OnKeyDown / OnMouseDown | `:on-key` / `:on-mouse`（经事件队列） |
| FormCreate 初始化 | `:init`（数据或 fn[rng]） |
| 结束条件（如星星全陨落） | `:stop-when` |
| record 类型（角色记录型态） | CLJS map（不可变状态） |
| BitBlt 双缓冲 | 浏览器自带双缓冲；离屏盖章用于缓存/合成 |
| 内存位图 / 离屏 DC | 不挂载的 Surface（bitmap 实现）+ drawImage 盖章 |
| Randomize | `rng` 注入（可固定种子）/ :init 调用点 |
| Form / 主菜单 | state 里的 `:phase` + hash 路由目录页 |
