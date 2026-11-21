(ns examples.ex01-icon
  "例 1：弹跳图标。
   32×32 的图标在居中的边框区域内每 tick 走 1px，碰边反弹。
   状态 = 纯 CLJS map：{:x :y :dx :dy}，on-tick 是纯函数（可无 DOM 测试）。"
  (:require [bigbang.core :as bb]
            [bigbang.canvas :as c]))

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

(defn- to-draw
  [s _assets ctx]
  (doto ctx
    (c/rect (:left frame) (:top frame)
            (- (:right frame) (:left frame)) (- (:bottom frame) (:top frame))
            {:fill "#101018" :stroke "#4a9" :line-width 2})
    (c/rect (:x s) (:y s) icon-size icon-size {:fill "#f60"})))

(def example
  {:init      (fn [_rng]  ; 从画布中心 (320,240) 出发（图标左上角）
                {:x 304 :y 224 :dx 1 :dy 1})
   :tick-rate 20
   :on-tick   on-tick
   :to-draw   to-draw
   :canvas    {:width 640 :height 480}})

;; 独立页面入口：public/ex01.html 的 <div id="app">（shadow-cljs :init-fn 调用）
(defn main []
  (bb/start! example (js/document.getElementById "app")))
