(ns bigbang.renderer
  "渲染策略（引擎子功能）：引擎每帧如何把世界画到画布上的可注入组件（策略模式）。
   引擎只依赖 Renderer 接口——每帧一次 paint，怎么画由注入的实现决定；
   落笔走绘图库（命令数据 + render! 解释器 / Surface 方法）。
   本 ns 不属 graphics 子树：\"什么时候画、画多少\"是引擎的调度职责，
   graphics 只提供\"怎么落\"的手段。两种实现（例题二选一注入，不混用）：
   - DataRenderer      数据式：调例题的 to-draw 纯函数产图形值 → render! 解释器
   - ImmediateRenderer 命令式：把 Surface 交给例题的 draw! 直接画
   例题契约：:renderer 注入策略对象（用 data-renderer / immediate-renderer
   工厂构造，或自有实现）——例题代码不接触 render!。"
  (:require [bigbang.graphics.command :as cmd]))

(defprotocol Renderer
  "渲染策略接口：把世界画到画布上。引擎每帧调用一次。"
  (paint [this world assets surface]
    "把 world 画到 surface 上。实现自行决定：产数据走解释器，或直接用画布方法。"))

;; ---- 数据式：to-draw 产图形值 → 解释器 ----

(deftype DataRenderer [to-draw]
  Renderer
  (paint [_ world assets surface]
    (cmd/render! surface (to-draw world assets))))

;; ---- 命令式：把 Surface 交给例题直接画 ----

(deftype ImmediateRenderer [draw-fn]
  Renderer
  (paint [_ world assets surface]
    (draw-fn world assets surface)))

(defn data-renderer
  "数据式策略：to-draw 为 fn[world assets]→图形值。"
  [to-draw]
  (DataRenderer. to-draw))

(defn immediate-renderer
  "命令式策略：draw-fn 为 fn[world assets surface]→（直接用 surface 方法画）。"
  [draw-fn]
  (ImmediateRenderer. draw-fn))

(defn coerce-renderer
  "例题契约 → Renderer：校验并取出注入的渲染策略。"
  [{:keys [renderer]}]
  (or renderer
      (throw (ex-info "缺少渲染策略：请在契约中提供 :renderer（data-renderer / immediate-renderer / 自有实现）" {}))))
