(ns examples.ex01-icon
  "例 1：弹跳图标。
   一个 32×32 的图标在面板区域内移动，每帧移动 1 像素，
   到达面板边界时反向。构成：黑色背景、面板、弹跳图标。"
  (:require [bigbang.core :as bb]
            [bigbang.graphics.image :as img]))

(def w 640)
(def h 480)

(def bg
  "黑色背景图像。"
  (img/empty-scene w h {:fill "#000"}))

(def boundary
  "面板区域，即图标的运动边界。取值为像素坐标。"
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
  "计算移动一步后的运动方向。
   pos 为当前位置；cur 为当前方向（1 正向 / -1 反向）；
   low 与 high 为边界范围；size 为物体边长。
   返回 1 或 -1。"
  [pos cur low high size]
  (cond
    (<= pos low) 1
    (>= (+ pos size) high) -1
    :else cur))

(defn- on-tick
  "时间推进：图标沿当前方向移动一步，到达面板边界时反向。
   接收当前状态，返回新状态。"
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
    {:init      {:x x :y y   ; 初始位置：面板中心
                 :dx 1 :dy 1}    ; 初始方向：右下
     :surface   [w h "#000" "#fff"]  ; 画布尺寸与背景颜色
     :tick-rate 20                       ; 时间推进间隔（毫秒）
     :on-tick   on-tick                  ; 时间推进处理
     :on-draw   on-draw}))               ; 画面渲染处理

(defn main
  "程序入口。"
  []
  (bb/start! example))
