(ns examples.ex01-icon
  "例 1：弹跳图标。
   32×32 的图标在居中的边框区域内每 tick 走 1px，碰边反弹。
   状态 = 纯 CLJS map；绘制风格：命令式（:renderer :immediate 显式声明——缺省为数据式）。"
  (:require [bigbang.core :as bb]
            [bigbang.graphics.surface :as surface]))

(def frame       ; 640×480 画布里居中的 592×432 边框区域
  {:left 24 :top 24 :right 616 :bottom 456})

(def icon-size 32)

(defn- bounce
  "位置 pos 到达边界时给新方向，否则保持当前方向 cur。"
  [pos cur low high size]
  (cond
    (<= pos low) 1
    (>= (+ pos size) high) -1
    :else cur))

(defn- on-tick
  [{:keys [x y dx dy] :as s}]
  (let [dx (bounce x dx (:left frame) (:right frame) icon-size)
        dy (bounce y dy (:top frame) (:bottom frame) icon-size)]
    (assoc s :x (+ x dx) :y (+ y dy) :dx dx :dy dy)))

(defn- on-draw
  "命令式绘图：背景/边框 + 动态图标（3 参拿画布直接画）"
  [s _assets c]
  (let [{:keys [x y]} s]
    (doto c
      (surface/rect! 24 24 592 432
                     {:fill "#101018" :stroke "#4a9" :line-width 2})
      (surface/rect! x y icon-size icon-size {:fill "#f60"}))))

(def example
  {:init      (fn [_rng] {:x 304 :y 224 :dx 1 :dy 1})  ; 从画布中心 (320,240) 出发
   :surface   [640 480]
   :tick-rate 20
   :on-tick   on-tick
   :on-draw   on-draw        ; 3 参：拿画布直接画（数据式则是 2 参产命令树）
   :renderer  :immediate})   ; 命令式显式声明（缺省是数据式）
   ;; :mount 不设 → 默认挂载点 <div id="bigbang-app">（个别页面 id 不同才配置）

;; 独立页面入口：public/ex01.html 的 <div id="bigbang-app">（shadow-cljs :init-fn 调用）
(defn main []
  (bb/start! example))
