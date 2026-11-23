(ns examples.ex01-icon
  "例 1：弹跳图标。
   一个 32×32 的图标在面板区域内移动，每帧移动 1 像素，
   到达面板边界时反向。构成：黑色背景、面板、弹跳图标。"
  (:require [bigbang.core :as bb]
            [bigbang.graphics.image :as img]))

;; ---- 尺寸 ----

(def canvas-width
  "画布宽度（像素）。"
  640)

(def canvas-height
  "画布高度（像素）。"
  480)

(def panel-width
  "面板宽度（像素）。"
  592)

(def panel-height
  "面板高度（像素）。"
  432)

(def icon-size
  "图标边长（像素），图标为正方形。"
  32)

;; ---- 布局 ----

(def panel-pos
  "面板左上角位置：面板居中于画布。"
  {:x (quot (- canvas-width panel-width) 2)
   :y (quot (- canvas-height panel-height) 2)})

(def bounds
  "面板区域，即图标的运动边界。取值为像素坐标。"
  (let [{:keys [x y]} panel-pos]
    {:left x
     :top y
     :right (+ x panel-width)
     :bottom (+ y panel-height)}))

(def init-state
  "初始状态：图标位于面板中心，运动方向为右下。"
  (let [{:keys [x y]} panel-pos]
    {:x (+ x (quot (- panel-width icon-size) 2))
     :y (+ y (quot (- panel-height icon-size) 2))
     :dx 1
     :dy 1}))

;; ---- 图像 ----

(def panel
  "面板图像：深色底、浅色边框。"
  (img/rect panel-width panel-height {:fill "#101018" :stroke "#4a9" :line-width 2}))

(def icon
  "图标图像：橙色方块。"
  (img/rect icon-size icon-size {:fill "#f60"}))

;; ---- 处理函数 ----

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
  (let [{:keys [left right top bottom]} bounds
        dx (bounce x dx left right icon-size)
        dy (bounce y dy top bottom icon-size)]
    (assoc s :x (+ x dx) :y (+ y dy) :dx dx :dy dy)))

(defn- on-draw
  "渲染当前画面：黑色背景、面板、以及处于当前位置的图标。"
  [{:keys [x y]}]
  (img/place icon x y
             (img/place panel (:x panel-pos) (:y panel-pos)
                        (img/empty-scene canvas-width canvas-height {:fill "#000"}))))

;; ---- 世界程序 ----

(def example
  "世界程序配置。"
  {:init      init-state
   :surface   [canvas-width canvas-height "#000" "#fff"]  ; 画布尺寸与背景颜色
   :tick-rate 20                                          ; 时间推进间隔（毫秒）
   :on-tick   on-tick                                     ; 时间推进处理
   :on-draw   on-draw})                                   ; 画面渲染处理

(defn main
  "程序入口。"
  []
  (bb/start! example))
