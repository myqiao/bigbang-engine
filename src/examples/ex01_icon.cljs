(ns examples.ex01-icon
  "例 1：弹跳图标——32×32 方块在面板边界内移动，碰到边界反向。"
  (:require [bigbang.core :as bb]
            [bigbang.graphics.image :as img]))

(def w
  "画布宽度（像素）。"
  640)

(def h
  "画布高度（像素）。"
  480)

(def bg
  "黑色背景图像。"
  (img/empty-scene w h {:fill "#000"}))

(def boundary
  "面板区域（像素坐标），即图标的运动边界。"
  {:left 24 :top 24 :right 616 :bottom 456})

(def bg-with-frame
  "面板图像，包含边框。"
  (let [{:keys [left right top bottom]} boundary
        frame (img/rect (- right left) (- bottom top)
                        {:fill "#101018" :stroke "#4a9" :line-width 2})]
    (img/overlay frame bg)))

(def icon-size
  "图标的边长（像素），图标为正方形。"
  32)

(def icon
  "图标图像：32×32 橙色方块。"
  (img/rect icon-size icon-size {:fill "#f60"}))

(defn- bounce
  "计算一步后的运动方向（1 或 -1），到达边界即反向。"
  [pos cur low high size]
  (cond
    (<= pos low) 1
    (>= (+ pos size) high) -1
    :else cur))

(defn- on-tick
  "时间推进：按当前方向移动一步，碰到边界反向，返回新状态。"
  [{:keys [x y dx dy] :as s}]
  (let [{:keys [left right top bottom]} boundary
        dx (bounce x dx left right icon-size)
        dy (bounce y dy top bottom icon-size)]
    (assoc s :x (+ x dx) :y (+ y dy) :dx dx :dy dy)))

(defn- on-draw
  "渲染当前画面：黑色背景、面板、以及处于当前位置的图标。"
  [{:keys [x y]}]
  (img/underlay-xy bg-with-frame x y icon))

(def example
  "世界程序配置。"
  (let [x (- (/ w 2) (/ icon-size 2))
        y (- (/ h 2) (/ icon-size 2))]
    {:init      {:x x :y y
                 :dx 1 :dy 1}
     :surface   [w h "#000" "#fff"]
     :tick-rate 20
     :on-tick   on-tick
     :on-draw   on-draw}))

(defn main
  "程序入口。"
  []
  (bb/start! example))
