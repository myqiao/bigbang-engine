(ns examples.ex01-icon
  "例 1：弹跳图标——32×32 方块在面板边界内移动，碰到边界反向。"
  (:require [bigbang.core :as bb]
            [bigbang.graphics.color :as color]
            [bigbang.graphics.image :as img]))

(def w
  "画布宽度（像素）。"
  640)

(def h
  "画布高度（像素）。"
  480)

(def panel-margin
  "面板与画布边缘的间距（像素）。"
  24)

(def boundary
  "面板区域（像素坐标），即图标的运动边界。"
  {:left panel-margin
   :top panel-margin
   :right (- w panel-margin)
   :bottom (- h panel-margin)})

(def bg-with-frame
  "整幅黑色背景叠加面板边框。"
  (let [{:keys [left right top bottom]} boundary
        bg (img/empty-scene w h {:fill color/black})
        frame (img/rect (- right left) (- bottom top)
                        {:fill color/black :stroke color/teal :line-width 2})]
    (img/overlay frame bg)))

(def icon-size
  "图标的边长（像素），图标为正方形。"
  32)

(def icon
  "图标图像：32×32 橙色方块。"
  (img/rect icon-size icon-size {:fill color/orange}))

(defn- bounce
  "根据当前位置 position、当前方向 direction、边界 low/high 和物体边长 size，计算一步后的方向。"
  [position direction low high size]
  (cond
    (<= position low) 1
    (>= (+ position size) high) -1
    :else direction))

(defn- on-tick
  "时间推进：按当前方向移动一步，碰到边界反向，返回新状态。"
  [{:keys [x y dx dy] :as s}]
  (let [{:keys [left right top bottom]} boundary
        next-dx (bounce x dx left right icon-size)
        next-dy (bounce y dy top bottom icon-size)]
    (assoc s :x (+ x next-dx) :y (+ y next-dy) :dx next-dx :dy next-dy)))

(defn- on-draw
  "渲染当前画面：黑色背景、面板、以及处于当前位置的图标。"
  [{:keys [x y]}]
  (img/underlay-xy bg-with-frame x y icon))

(def example
  "世界程序配置。"
  (let [center-x (- (/ w 2) (/ icon-size 2))
        center-y (- (/ h 2) (/ icon-size 2))]
    {:init      {:x center-x :y center-y
                 :dx 1 :dy 1}
     :surface   [w h color/black color/white]
     :tick-rate 20
     :on-tick   on-tick
     :on-draw   on-draw}))

(defn main
  "程序入口。"
  []
  (bb/start! example))
