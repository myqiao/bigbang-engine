(ns bigbang.graphics.renderer
  "渲染策略：把\"世界\"画到\"画布\"上的可注入组件（策略模式，绘图子系统 L2 的引擎侧入口）。
   引擎只依赖 Renderer 接口——每帧一次 paint，怎么画由注入的实现决定。
   两种实现（二选一，不混用）：
   - DataRenderer      数据式：调例题 :to-draw 产图形值 → render! 解释器
   - ImmediateRenderer 命令式：把 Surface 交给例题的 :draw! 直接画
   例题契约的糖（coerce-renderer 归一化）：
     :to-draw → DataRenderer；:draw! → ImmediateRenderer；
     显式 :renderer（自有 Renderer 实现）优先；
     二者都给 = 配置错误（抛错——风格不混用）。"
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
  "例题契约 → Renderer（糖归一化）。
   显式 :renderer（自有实现）优先；
   否则按糖键包装：:to-draw → 数据式；:draw! → 命令式；
   两个糖键都给 = 配置错误（风格不混用，抛错响亮失败）；
   都没有 → 抛错（缺绘制策略）。"
  [{:keys [renderer to-draw draw!] :as cfg}]
  (if renderer
    renderer
    (if (and to-draw draw!)
      (throw (ex-info "绘制风格二选一：:to-draw 与 :draw! 不能同时提供" cfg))
      (cond
        to-draw (data-renderer to-draw)
        draw!   (immediate-renderer draw!)
        :else   (throw (ex-info "缺少绘制策略：请提供 :renderer / :to-draw / :draw! 之一" {}))))))
