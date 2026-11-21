# bigbang_engine

用 ClojureScript 练习《Delphi 经典游戏程序设计 40 例》的练习场。

核心是一个约 300 行的 **big-bang 内核**（复刻 HTDP `2htdp/universe` 模型）：
引擎负责时间与事件，每个例题只是一组**纯函数 handler**——
`:init` + `:on-tick` + `:on-key` + `:to-draw`，状态不可变，逻辑无 DOM 可测。

> 架构的完整设计与推导见 [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md)。

---

## 快速开始（项目搭建）

### 环境要求

| 工具 | 用途 | 备注 |
|---|---|---|
| Node.js ≥ 18 | npm + shadow-cljs 运行 | 开发环境用 v26 验证过 |
| Java ≥ 11 | shadow-cljs 编译器（JVM） | 需要 JDK |
| 浏览器 | 运行例题 | Canvas 2D |

### 安装与运行

```bash
npm install                # 安装 dev 依赖（仅 shadow-cljs）
npx shadow-cljs watch app  # 开发模式：编译 + 热重载 + HTTP 服务
```

浏览器打开 **[http://127.0.0.1:8080/index.html](http://127.0.0.1:8080/index.html)**：

- 目录页列出所有例题链接（纯静态 HTML）
- 每个例题是独立页面：[http://127.0.0.1:8080/ex01.html](http://127.0.0.1:8080/ex01.html)

> 注意：此版本 shadow-cljs 的 dev 服务器**不会**把根路径 `/` 映射到 index.html，
> 访问 `/` 会 404，请显式使用 `/index.html`。

开发体验：改任意例题的 handler（如 `:on-tick` 里的数值）保存即生效，
浏览器**不刷新**——替代书上 Delphi 时代"调整平衡性"F9 重编译的循环。

---

## 常用命令

| 命令 | 作用 |
|---|---|
| `npx shadow-cljs watch app` | 开发：增量编译 + 热重载 + 8080 静态服务 |
| `npx shadow-cljs compile app` | 一次性编译 dev 产物（不启服务） |
| `npx shadow-cljs release app` | release 构建：Closure advanced 压缩，出部署产物 |
| `npx shadow-cljs compile test` | 编译并运行全部 node 测试 |
| `node target/node-tests.js` | 重跑已编译的测试 |

---

## 目录结构

```
bigbang_engine/
├─ docs/
│  ├─ ARCHITECTURE.md          # 架构设计文档（11 章，设计的唯一权威来源）
│  └─ graphics-surface.md       # 绘图画布使用指南（ISurface 接口逐个讲解 + 示例）
├─ package.json                # dev 依赖仅 shadow-cljs
├─ shadow-cljs.edn             # 构建配置（多 module / 测试）
├─ .gitignore                  # node_modules、构建产物等
├─ public/                     # 全部静态托管内容（部署时整个目录拷走）
│  ├─ index.html               # 静态目录页：例题链接列表，零 JS
│  ├─ ex01.html                # 例题独立页面（每个例题一个 HTML）
│  └─ js/
│     ├─ bigbang-engine.js     # 引擎 chunk：cljs.core 运行时 + bigbang.* 引擎
│     ├─ ex01.js               # 例题 chunk：只含例题自己的代码
│     └─ manifest.edn          # shadow-cljs 产物清单（模块依赖关系）
├─ src/
│  ├─ bigbang/                 # ← 引擎（库本体，对 examples 零引用）
│  │  ├─ core.cljs             #    start!/stop、accumulator 循环、纯函数 accumulate、素材 preload
│  │  ├─ canvas.cljs           #    Surface 构造与挂载访问（element/ctx/尺寸）
│  │  ├─ target.cljs           #    目标生命周期：*surface* 绑定/切换、clear/fade、逃生口
│  │  ├─ draw.cljs             #    绘制助手（rect/text/sprite；数据化后为命令层）
│  │  ├─ input.cljs            #    keys-down 集合（按住语义）、鼠标坐标、监听装拆
│  │  └─ graphics/             #    独立绘图库（与引擎零依赖，可独立使用）
│  │     ├─ command.cljs       #      命令语言：构造器（词汇表）+ render! 解释器
│  │     ├─ surface.cljs        #      ISurface 接口（契约）
│  │     ├─ surface/bitmap.cljs #      位图实现（真画布，可挂载）
│  │     ├─ surface/svg.cljs    #      SVG 实现（挂载实时显示 / 导出）
│  │     ├─ surface/recorder.cljs  #   记录器实现（测试断言）
│  │     └─ demo.cljs          #      独立演示（public/graphics.html）
│  └─ examples/
│     └─ ex01_icon.cljs        #    例 1：弹跳图标（每个例题一个 ns）
└─ test/
   ├─ bigbang/
   │  ├─ core_test.cljs        #    循环数学纯函数测试（accumulate/cap-dt）
   │  ├─ wiring_test.cljs      #    fake-browser 接线测试（假 DOM/假 rAF/假时钟）
   │  └─ graphics/
   │     └─ command_test.cljs  #    绘图库独立测试（记录器/SVG 断言，node 直跑）
   └─ examples/
      └─ ex01_icon_test.cljs   #    例题纯逻辑测试
```

---

## 设计架构

### 分层与数据流

```
rAF 时钟 / 键盘 / 鼠标 ──→ 引擎分发 ──→ handler(纯函数)
                                            │
        旧状态 ←──────────────────────────── ┘
          │
          └──→ 新状态 ──→ :to-draw ──→ canvas 像素
```

三层：`examples/`（40 个例题，纯函数集合）→ `bigbang/`（唯一框架，约 300 行）
→ 浏览器平台（Canvas 2D / rAF / DOM）。引擎持有全项目**唯一的可变点**
（内部状态指针），例题代码全部纯函数——换来无 DOM 测试与像素级回放能力。

### 例题契约（引擎 API）

一个例题的全部，就是一个提供纯函数 handler 的 map：

```clojure
(def example
  {:init      (fn [_rng] {:x 304 :y 224})   ; 初始状态（rng 注入，可固定种子复现）
   :tick-rate 20                            ; 逻辑步长 ms（对应书里 TTimer.Interval=20）
   :on-tick   (fn [s] (update s :x inc))    ; 可选：每步状态推进
   :on-key    (fn [s k] ...)                ; 可选：按键分发
   :on-mouse  (fn [s pos] ...)              ; 可选：{:x :y :kind}
   :to-draw   (fn [s assets] ...)           ; 只读状态，画到引擎绑定的主画布
   :stop-when (fn [s] ...)                  ; 可选：返回 true 即停
   :clear-mode :solid                       ; :fade 为残影类例题（半透明覆盖）
   :canvas    {:width 640 :height 480}
   :assets    {:star "assets/star.bmp"}})   ; 可选：素材 preload 后注入 :to-draw 第 2 参数

;; 启动：返回 Promise<stop-fn>
(bigbang.core/start! example mount-el)
```

关键纪律：

- **状态永远是纯 CLJS 数据**（map/vector/number），不可变更新 + 结构性共享
- **逻辑层见不到画布**：`:to-draw` 是唯一绘制时机，隐式画到引擎绑定的主画布（immediate mode）
- **固定步长循环**：逻辑每 `tick-rate` ms 固定走一步（纯函数 `accumulate`），
  渲染每帧都跑；dt 上限 100ms 防切后台死亡螺旋
- **绘图助手 set-then-draw**：ctx 永远第一参数、自带样式，`doto` 消重复传参

引擎不做的：ECS、场景图、音频、React 系框架——书没有，YAGNI。

---

## 配置文件说明

### `package.json`

dev 依赖**只有** `shadow-cljs`（`^2.28.0`）。不需要 reagent/re-frame/pixi.js、
不需要 deps.edn/leiningen——shadow-cljs 自带编译与 HTTP 服务。

### `shadow-cljs.edn`（构建配置核心）

```clojure
{:source-paths ["src" "test"]
 :dev-http     {8080 "public"}          ; dev HTTP 服务器：端口 → 静态根目录

 :builds
 {:app  {:target     :browser        ; 浏览器构建
         :output-dir "public/js"     ; 产物输出目录
         :asset-path "/js"           ; 页面里引用 JS 的 URL 前缀
         :modules    {:bigbang-engine {:entries []}          ; 引擎共享 chunk
                      :ex01  {:entries    [examples.ex01-icon]  ; 例题 chunk
                              :depends-on #{:bigbang-engine}    ; 必须显式依赖引擎 chunk
                              :init-fn    examples.ex01-icon/main}}}  ; 页面加载时自动执行

  :test {:target    :node-test          ; node 环境跑测试（纯逻辑无 DOM）
         :output-to "target/node-tests.js"
         :ns-regexp "-test$"}}}         ; 收集所有 *-test 命名空间
```

要点：

- **`:bigbang-engine` module**：`:entries []` 的根 chunk，收拢 cljs.core
  运行时与全部引擎代码，输出 `bigbang-engine.js`——所有例题页面共用
- **`:ex01` module**：`:depends-on` 必须是 **set**（`#{:bigbang-engine}`），
  且根 chunk 必须是唯一的无依赖 module（shadow-cljs 以此确定默认模块）
- 新例题在这里加一个 module 条目（见下文"新增一个例题"）

### `.gitignore`

忽略 `node_modules/`、`target/`、`.shadow-cljs/`（编译缓存）、`public/js/`
（构建产物，可随时再生成）、`Thumbs.db`/`.DS_Store` 系统垃圾。

### `public/*.html`（页面模板）

目录页 `index.html` 是纯静态 HTML（零 JS）；例题页面模板固定为：

```html
<h2>例 N · 标题</h2>
<div id="app"></div>                      <!-- 引擎把 canvas 挂载到这里 -->
<script src="/js/bigbang-engine.js"></script>  <!-- 共享引擎 chunk -->
<script src="/js/exNN.js"></script>            <!-- 例题自己的 chunk -->
```

---

## 编译与部署

### 开发

```bash
npx shadow-cljs watch app
```

热重载：改 handler 保存即生效（`^:dev/after-load` 会重新路由例题）。

### 测试

```bash
npx shadow-cljs compile test   # 编译完自动运行
```

两层测试策略（逻辑 bug 必须在 node 编译期当场抓，截图只用于最终视觉验收）：

1. **纯函数层**：`accumulate`/`cap-dt` 及例题 handler——补步、余数跨帧、
   dt 上限、非法 tick-rate 防死循环
2. **接线层（fake-browser）**：约 50 行假环境（假 canvas 且 ctx 记录调用、
   假 rAF 队列手动驱动帧、可控时钟），测 `start!` 全链路——`:init` 必须执行
   （丢失当场爆红）、tick 次数对账、`stop-when` 即停、stop 拆装、按键分发

### release 构建

```bash
npx shadow-cljs release app
```

Closure advanced 优化，产物仍在 `public/js/`（dev 的热重载客户端消失，
体积大幅缩小）。release 后注意同步检查页面引用的 chunk 名未变。

### 部署

`public/` 目录是**纯静态**的——整个目录拷到任意静态托管即可
（nginx、对象存储、GitHub Pages、ZCode Sites 等）：

```bash
npx shadow-cljs release app
# 把 public/ 整个目录作为站点根发布；静态服务器记得配 index.html 为默认页
```

没有后端、没有接口，全部逻辑在浏览器内运行。

### 引擎作为库发布

`src/bigbang/` 与 `src/examples/` 源码路径分离，且 `bigbang/*` 对
`examples/*` **零 require**——库边界天然隔离：

- **CLJS 渠道**（主）：发布 `src/bigbang/` 源码包到 Clojars（或 Git 依赖），
  消费者 `(:require [bigbang.core :as bb])` → `(bb/start! example mount)`
- **JS 渠道**（可选）：shadow-cljs `:target :npm-module` 出 npm 包，
  JS 用户 `import { start } from "bigbang-engine"`

---

## 新增一个例题

三个触点，全是机械动作：

**1. `src/examples/exNN_xxx.cljs`** —— 例题本体：

```clojure
(ns examples.exNN-xxx
  (:require [bigbang.core :as bb]
            [bigbang.canvas :as c]))

(defn- on-tick [s] ...)          ; 纯函数，可 node 直测
(defn- to-draw [s _assets]
  (c/rect (:x s) (:y s) 32 32 {:fill "#f60"}))

(def example
  {:init      (fn [_rng] {:x 320 :y 240})
   :tick-rate 20
   :on-tick   on-tick
   :to-draw   to-draw
   :canvas    {:width 640 :height 480}})

(defn main []                    ; 独立页面入口
  (bb/start! example (js/document.getElementById "app")))
```

**2. `public/exNN.html`** —— 拷 `ex01.html` 模板，改标题与 chunk 名：

```html
<script src="/js/exNN.js"></script>
```

**3. `shadow-cljs.edn`** —— 加一行 module：

```clojure
:exNN {:entries    [examples.exNN-xxx]
       :depends-on #{:bigbang-engine}
       :init-fn    examples.exNN-xxx/main}
```

最后在 `public/index.html` 的目录列表里加一行链接，并在 `test/examples/`
补纯逻辑测试。
