# bigbang_engine

用 ClojureScript 练习《Delphi 经典游戏程序设计 40 例》的练习场。

核心是一个约 300 行的 **big-bang 内核**（复刻 HTDP `2htdp/universe` 模型）+
一个**独立的绘图库**（命令数据 + 解释器 + Surface 三实现）。引擎负责时间与事件
（事件队列 + 固定步长循环），每个例题只是一组**纯函数 handler**——`:init` +
`:on-tick` + `:on-draw`（产图形值，纯数据，绘制唯一路径），状态不可变，逻辑与
绘制全部无 DOM 可测。

> 架构的完整设计与推导见 [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md)，
> 画布接口逐个讲解见 [docs/graphics-surface.md](docs/graphics-surface.md)，
> 代码与注释规范见 [docs/CONVENTIONS.md](docs/CONVENTIONS.md)。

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
│  ├─ ARCHITECTURE.md          # 架构设计文档（设计的唯一权威来源）
│  ├─ CONVENTIONS.md           # 代码与注释规范（改动检查清单）
│  └─ graphics-surface.md      # 绘图画布使用指南（ISurface 接口逐个讲解 + 示例）
├─ package.json                # dev 依赖仅 shadow-cljs
├─ shadow-cljs.edn             # 构建配置（多 module / 测试）
├─ .gitignore                  # node_modules、构建产物、kondo 缓存等
├─ public/                     # 全部静态托管内容（部署时整个目录拷走）
│  ├─ index.html               # 静态目录页：例题链接列表，零 JS
│  ├─ ex01.html                # 例题独立页面（每个例题一个 HTML）
│  ├─ ex02.html
│  └─ js/
│     ├─ bigbang-engine.js     # 共享 chunk：cljs.core 运行时 + bigbang.* 全部代码
│     ├─ ex01.js               # 例题 chunk：只含例题自己的代码
│     ├─ ex02.js
│     └─ manifest.edn          # shadow-cljs 产物清单（模块依赖关系）
├─ src/
│  ├─ bigbang/                 # ← 引擎（库本体，对 examples 零引用）
│  │  ├─ core.cljs             #    事件队列消化 + accumulator 循环 + 画布/挂载归一化 + 清单解释 + 素材 preload
│  │  ├─ input.cljs            #    DOM 事件 → 数据事件入队（[:key k] / [:mouse pos]）
│  │  ├─ graphics/             #    独立绘图库（与引擎零依赖，可独立使用）
│  │  │  ├─ color.cljs         #      常用颜色常量（black/white/red 等 CSS 标准色）
│  │  │  ├─ image.cljs         #      名词组合层：Image = 命令树片段 + underlay-xy/overlay/copy-rect/brush-copy 组合（ADR #22/#28/#29）
│  │  │  ├─ interpreter.cljs   #      命令解释器：render! 逐条落画布（执行侧，唯一落笔点）
│  │  │  ├─ surface.cljs       #      ISurface 接口（契约）
│  │  │  ├─ surface/bitmap.cljs #      位图实现（真画布，可挂载，每帧渲染）
│  │  │  ├─ surface/svg.cljs    #      SVG 实现（挂载实时显示 / svg-str 导出）
│  │  │  └─ surface/recorder.cljs  #   记录器实现（测试断言）
│  │  └─ math.cljs             #    （轨迹篇再加）
│  └─ examples/
│     ├─ ex01_icon.cljs        #    例 1：弹跳图标（每个例题一个 ns）
│     └─ ex02_tiles.cljs       #    例 2：图样贴图（源裁剪）
└─ test/
   ├─ bigbang/
   │  ├─ core_test.cljs        #    循环数学纯函数测试（accumulate/cap-dt）
   │  ├─ wiring_test.cljs      #    fake-browser 接线测试（假 DOM/假 rAF/假时钟）
   │  └─ graphics/
   │     ├─ interpreter_test.cljs #  解释器测试（清单逐条落地 + SVG 断言，node 直跑）
   │     ├─ image_test.cljs    #    名词组合层测试（纯数据断言）
   │     └─ surface_test.cljs  #    画布实现测试（svg/recorder 生命周期与语义）
   └─ examples/
      ├─ ex01_icon_test.cljs   #    例题纯逻辑测试
      └─ ex02_tiles_test.cljs
```

---

## 设计架构

### 两条数据流

```
逻辑流：事件队列/时钟 ──→ on-tick(纯函数) ──→ state'（纯数据，结构性共享）
绘制流：state ──→ on-draw(纯函数) ──→ 图形值（命令树） ──→ render! 解释器 ──→ Surface ──→ 像素
```

三层：`examples/`（40 个例题，纯函数集合）→ `bigbang/`（唯一框架 + 独立绘图库）
→ 浏览器平台。**引擎没有状态指针**——state 以值的形式在帧参数中流动；
全项目唯一的可变点是事件队列的 atom。例题代码 100% 纯函数。

### 例题契约（引擎 API）

一个例题的全部，就是一个提供纯函数 handler 的 map：

```clojure
(def example
  {:init      "red"                              ; 双形态：纯数据 或 fn[rng]→state
   :surface   [640 480 "#000" "#fff"]            ; 画布四元组：宽、高、清屏底色、页面底色（[w h] 亦可）
   :tick-rate 20                               ; 逻辑步长 ms（对应书里 TTimer.Interval=20）
   :on-tick   (fn [s] ...)                     ; 时间推进（纯函数）
   :on-key    (fn [s key] ...)                 ; 事件（纯函数，经队列）
   :on-mouse  (fn [s pos] ...)                 ; pos = {:x :y :kind}
   :on-draw   (fn [s] (img/underlay-xy (img/empty-scene 640 480) (:x s) (:y s) sprite))  ; 绘图 handler（唯一路径）
   :stop-when (fn [s] ...)                     ; 可选：返回 true 即停
   :clear-mode :solid                          ; :fade 为残影类例题（半透明覆盖）
   :assets    {:hero "assets/hero.bmp"}})      ; 可选：素材 preload 后注入绘制第 2 参数

;; 启动：契约一个参数，返回 Promise<stop-fn>（素材异步加载完成后 resolve）
(bigbang.core/start! example)
;; 挂载点：页面 <div id="bigbang-app">（:mount 通常不设；个别页面 id 不同才配置）
```

关键纪律：

- **状态永远是纯 CLJS 数据**（map/vector/number），不可变更新 + 结构性共享
- **绘制唯一路径**：`:on-draw` 产命令清单（形参按需声明，纯函数，node 可测），
  引擎 `interpreter/render!` 解释——不暴露给例题；
  逃生 = 清单里的 `[:draw (fn [c] ...)]` 临时直绘（罕见）
- **书写纪律**：名词为主（`img/*` 组合层），动词直写穿插（inline asm）；
  词汇规范 = 解释器 case 表 + ARCHITECTURE §5.1 词汇规范表（ADR #23）
- **事件即数据**：键盘/鼠标事件入队，每帧头按到达顺序消化——顺序确定，可回放
- **固定步长循环**：逻辑每 `tick-rate` ms 固定走一步（纯函数 `accumulate`），
  渲染每帧都跑；dt 上限 100ms 防切后台死亡螺旋
- **命令与画布接口不必一致**：命令是"画什么"的描述，ISurface 是"能做什么"的
  能力面，解释器是两者的翻译点（详见 ARCHITECTURE.md §5.2）

引擎不做的：ECS、场景图、音频、画布颜色属性、React 系框架——书没有，YAGNI。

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
         :modules    {:bigbang-engine {:entries []}          ; 共享 chunk（运行时+引擎）
                      :ex01  {:entries    [examples.ex01-icon]  ; 例题 chunk
                              :depends-on #{:bigbang-engine}    ; 必须显式依赖共享 chunk
                              :init-fn    examples.ex01-icon/main}}}  ; 页面加载时自动执行

  :test {:target    :node-test          ; node 环境跑测试（纯逻辑无 DOM）
         :output-to "target/node-tests.js"
         :ns-regexp "-test$"}}}         ; 收集所有 *-test 命名空间
```

要点：

- **`:bigbang-engine` module**：`:entries []` 的根 chunk，收拢 cljs.core
  运行时与全部引擎/绘图库代码，输出 `bigbang-engine.js`——所有例题页面共用
- **`:ex01` module**：`:depends-on` 必须是 **set**（`#{:bigbang-engine}`），
  且根 chunk 必须是唯一的无依赖 module（shadow-cljs 以此确定默认模块）
- 新例题在这里加一个 module 条目（见下文"新增一个例题"）

### `.gitignore`

忽略 `node_modules/`、`target/`、`.shadow-cljs/`（编译缓存）、`public/js/`
（构建产物）、`.clj-kondo/.cache/`（linter 缓存，曾误入库一万四千文件）、
`.lsp/`（clojure-lsp 本地缓存/状态）、`Thumbs.db`/`.DS_Store` 系统垃圾。

### `public/*.html`（页面模板）

目录页 `index.html` 是纯静态 HTML（零 JS）；例题页面模板固定为：

```html
<style>
  body { margin: 0; min-height: 100vh; display: flex; flex-direction: column;
         align-items: center; justify-content: center; gap: 12px; }  <!-- 画布居中 -->
</style>
<h2>例 N · 标题</h2>
<div id="bigbang-app"></div>              <!-- 引擎把画布挂载到这里 -->
<script src="/js/bigbang-engine.js"></script>  <!-- 共享 chunk（运行时+引擎） -->
<script src="/js/exNN.js"></script>            <!-- 例题自己的 chunk -->
```

页面底色：`:surface` 四元组第 4 项（引擎启动时设 body 背景，覆盖模板 CSS）。
模板的居中 CSS 与 Gleam 版 gen_html.mjs 同款（body 满视口 flex 双居中）。
```

---

## 编译与部署

### 开发

```bash
npx shadow-cljs watch app
```

热重载：改 handler 保存即生效。

### 测试

```bash
npx shadow-cljs compile test   # 编译完自动运行
```

三层测试策略（逻辑 bug 必须在 node 编译期当场抓，截图只用于最终视觉验收）：

1. **纯函数层**：`accumulate`/`cap-dt` 及例题 handler——补步、余数跨帧、
   dt 上限、非法 tick-rate 防死循环
2. **绘图库层**：解释器用 recorder（调用序列 == 断言）与 svg（字符串断言）
   验证——命令翻译、嵌套作用域、未知命令忽略、文本转义
3. **接线层（fake-browser）**：假环境（假 canvas 且 ctx 记录调用、假 rAF
   队列手动驱动帧、可控时钟、假事件注册表），测 `start!` 全链路——init 双
   形态、事件队列顺序消化、tick 对账、`stop-when` 即停、stop 拆装、鼠标事件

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
  消费者 `(:require [bigbang.core :as bb] [bigbang.graphics.interpreter :as interpreter])`
  → `(bb/start! ex)`，例题 `:on-draw` 产命令清单（引擎解释）
- **JS 渠道**（可选）：shadow-cljs `:target :npm-module` 出 npm 包

---

## 新增一个例题

三个触点，全是机械动作：

**1. `src/examples/exNN_xxx.cljs`** —— 例题本体：

```clojure
(ns examples.exNN-xxx
  (:require [bigbang.core :as bb]
            [bigbang.graphics.image :as img]))

(defn- on-tick [s] ...)          ; 纯函数，可 node 直测

(def sprite (img/rect 32 32 {:fill "#f60"}))   ; 图 = 值，命名一次

(defn- on-draw [s]               ; 名词派（书写纪律默认）：组合产清单（assets 用不上就省略形参）
  (img/underlay-xy (img/empty-scene 640 480)  ; 舞台起底（2htdp empty-scene 同款）
                   (:x s) (:y s)
                   sprite))

(def example
  {:init    {:x 320 :y 240}      ; 纯数据形态（常量初值）；随机初值才用 fn[rng]→state
   :surface [640 480]            ; 引擎代建主画布，挂到默认 <div id="bigbang-app">
   :tick-rate 20
   :on-tick  on-tick
   :on-draw  on-draw})           ; 动词穿插 = 清单里直写 IR；[:draw (fn [c] ...)] 临时直绘（逃生口）

(defn main []                    ; 独立页面入口（契约一个参数）
  (bb/start! example))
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
