(ns examples.ex01-icon
  "例 1：弹跳图标。
   32×32 的图标在面板区域内移动，每帧走 1px，碰边反弹。"
  (:require [bigbang.core :as bb]
            [bigbang.graphics.image :as img]))

(def frame
  "面板区域（图标的活动边界）"
  {:left 24 :top 24 :right 616 :bottom 456})

(def icon-size 32)

(def panel (img/rect 592 432 {:fill "#101018" :stroke "#4a9" :line-width 2}))
(def icon  (img/rect icon-size icon-size {:fill "#f60"}))

(defn- bounce
  "到边界时换向，否则保持当前方向。"
  [pos cur low high size]
  (cond
    (<= pos low) 1
    (>= (+ pos size) high) -1
    :else cur))

(defn- on-tick
  "图标走一步，碰面板边反弹。"
  [{:keys [x y dx dy] :as s}]
  (let [{:keys [left right top bottom]} frame
        dx (bounce x dx left right icon-size)
        dy (bounce y dy top bottom icon-size)]
    (assoc s :x (+ x dx) :y (+ y dy) :dx dx :dy dy)))

(defn- on-draw
  "这一帧：黑背景 + 面板 + 图标。"
  [{:keys [x y]}]
  (img/place icon x y
             (img/place panel 24 24
                        (img/empty-scene 640 480 {:fill "#000"}))))

(def example
  {:init      {:x 304 :y 224 :dx 1 :dy 1}   ; 从面板中心出发，向右下
   :surface   [640 480 "#000" "#fff"]
   :tick-rate 20
   :on-tick   on-tick
   :on-draw   on-draw})

(defn main []
  (bb/start! example))
