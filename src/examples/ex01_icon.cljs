(ns examples.ex01-icon
  "例 1：弹跳图标——图标在面板内移动，每帧 1px，碰边反弹。"
  (:require [bigbang.core :as bb]
            [bigbang.graphics.image :as img]))

(def panel
  "面板：左上角位置与宽高（像素），居中于 640×480 画布。"
  {:x 24 :y 24 :w 592 :h 432})

(def icon-size
  "图标边长（像素）。"
  32)

(def icon
  "图标图像。"
  (img/rect icon-size icon-size {:fill "#f60"}))

(def state0
  "初始状态：图标位于面板中心，向右下移动。"
  {:x (quot (- (:w panel) icon-size) 2)
   :y (quot (- (:h panel) icon-size) 2)
   :dx 1 :dy 1})

(defn- bounce
  "运动方向：pos 到达 [0, max] 边界时反向，否则保持。返回 1 或 -1。"
  [pos dir max]
  (cond
    (<= pos 0) 1
    (>= pos max) -1
    :else dir))

(defn- on-tick
  "时间推进：图标沿方向走一步，到面板边缘反弹。"
  [{:keys [x y dx dy] :as s}]
  (let [dx (bounce x dx (- (:w panel) icon-size))
        dy (bounce y dy (- (:h panel) icon-size))]
    (assoc s :x (+ x dx) :y (+ y dy) :dx dx :dy dy)))

(defn- on-draw
  "画面：黑背景、面板、图标（图标坐标为面板内相对坐标）。"
  [{:keys [x y]}]
  (img/place icon (+ (:x panel) x) (+ (:y panel) y)
             (img/place (img/rect (:w panel) (:h panel)
                                  {:fill "#101018" :stroke "#4a9" :line-width 2})
                        (:x panel) (:y panel)
                        (img/empty-scene 640 480 {:fill "#000"}))))

(def example
  "世界程序配置。"
  {:init      state0
   :surface   [640 480 "#000" "#fff"]
   :tick-rate 20
   :on-tick   on-tick
   :on-draw   on-draw})

(defn main
  "程序入口。"
  []
  (bb/start! example))
