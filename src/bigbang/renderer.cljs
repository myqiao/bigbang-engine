(ns bigbang.renderer
  "渲染策略（引擎子功能）：引擎每帧如何把世界画到画布上的可注入组件（策略模式）。
   引擎只依赖 Renderer 接口——每帧一次 paint，怎么画由注入的实现决定；
   落笔走绘图库（命令数据 + render! 解释器 / Surface 方法）。
   本 ns 不属 graphics 子树：\"什么时候画、画多少\"是引擎的调度职责，
   graphics 只提供\"怎么落\"的手段。两种实现（同一 :on-draw 槽，二选一不混用）：
   - DataRenderer      数据式（默认）：on-draw 纯函数产图形值 → render! 解释器
   - ImmediateRenderer 命令式（逃生口，须 :renderer :immediate 显式声明）：
                       on-draw 拿 Surface 直接画
   on-draw 形参按需声明——assets 用不上就省略（数据式 fn[state]；命令式
   fn[state surface]，引擎按形参个数分派，Racket big-bang 同款）；
   声明 :assets 后才写 assets 形参。
   例题契约：绘图函数 handler 化（:on-draw，与 :on-tick 同款待遇）；
   :renderer 只是风格开关（缺省 :data，也可直注自有 Renderer 实例）——
   例题代码不接触 render!。默认路径 = 纯路径，与 raw-ctx 同构：不纯须声明。"
  (:require [bigbang.graphics.command :as cmd]))

(defprotocol Renderer
  "渲染策略接口：把世界画到画布上。引擎每帧调用一次。"
  (paint [this world assets surface]
    "把 world 画到 surface 上。实现自行决定：产数据走解释器，或直接用画布方法。"))

;; ---- 数据式：on-draw 产图形值 → 解释器（默认风格） ----

(deftype DataRenderer [on-draw]
  Renderer
  (paint [_ world assets surface]
    (cmd/render! surface (on-draw world assets))))

;; ---- 命令式：把 Surface 交给例题直接画（显式声明的逃生口） ----
;; surface 不尾随，中间的 assets 省略不是尾参省略——按声明的形参个数分派
;; （2 形参 = fn[state surface]；3 形参 = fn[state assets surface]。Racket
;; big-bang 同款机制：handler 签名跟素材声明走）

(deftype ImmediateRenderer [on-draw]
  Renderer
  (paint [_ world assets surface]
    (if (= 2 (.-length on-draw))
      (on-draw world surface)
      (on-draw world assets surface))))

(defn data-renderer
  "数据式策略：on-draw 为 fn[world assets]→图形值（命令树）。"
  [on-draw]
  (DataRenderer. on-draw))

(defn immediate-renderer
  "命令式策略：on-draw 为 fn[world assets surface] 或 fn[world surface]（按形参个数分派）。"
  [on-draw]
  (ImmediateRenderer. on-draw))

(defn coerce-renderer
  "例题契约 → Renderer：
   - :renderer 为 Renderer 实例 → 原样注入（power user 门，:on-draw 无关）
   - :renderer :immediate      → ImmediateRenderer，用 :on-draw（fn[s assets surface]）
   - :renderer 不设或 :data    → DataRenderer（默认），用 :on-draw（fn[s assets]→命令树）
   缺 :on-draw / 未知关键字 → 响亮失败。"
  [{:keys [renderer on-draw]}]
  (cond
    (satisfies? Renderer renderer) renderer
    (= :immediate renderer)
    (ImmediateRenderer.
     (or on-draw (throw (ex-info "命令式渲染（:renderer :immediate）缺 :on-draw——需要 fn[state assets surface]：拿到画布直接画" {}))))
    (or (nil? renderer) (= :data renderer))
    (DataRenderer.
     (or on-draw (throw (ex-info "缺 :on-draw——数据式绘图函数为 fn[state assets]→命令树（图形值）；命令式则配 :renderer :immediate + fn[state assets surface]" {}))))
    :else
    (throw (ex-info (str "未知渲染风格：" renderer "——可用 :data（默认）/ :immediate / Renderer 实例")
                    {:renderer renderer}))))
