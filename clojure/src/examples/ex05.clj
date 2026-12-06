(ns examples.ex05
  (:require [common.form :as form]
            [common.images :refer [load-image]])
  (:import [java.awt Color Graphics2D]
           [java.awt.image BufferedImage]))

;; 例 5：复合图案的时间差移动

;; 运行：clj -M -m examples.ex05

;; ==================== 常量 ====================

(def tile-size
  "图样边长（像素）"
  16)

(def yoko
  "舞台的横向图样数"
  37)

(def tate
  "舞台的纵向图样数"
  27)

(def width
  "舞台宽度（像素）"
  (* yoko tile-size))

(def height
  "舞台高度（像素）"
  (* tate tile-size))

(def start-x
  "复合图案的起始横坐标，右侧留两格"
  (- width (* 2 tile-size)))

(def interval
  "引擎每拍的间隔（毫秒）"
  25)

;; ==================== 图案表与背景 ====================

(def tile-sheet
  "图样表：启动时加载一次"
  (load-image "/ex05/pat-sample.bmp"))

(defn- draw-tile
  "把指定编号的图样贴到画布的指定位置"
  [^Graphics2D g tile-no dx dy]
  (let [sx (* (mod tile-no 16) tile-size)
        sy (* (quot tile-no 16) tile-size)]
    (.drawImage g tile-sheet dx dy (+ dx tile-size) (+ dy tile-size)
                sx sy (+ sx tile-size) (+ sy tile-size) nil)))

(def ^BufferedImage backdrop
  "背景：用天蓝色的 2 号图样铺满整个舞台"
  (let [img (BufferedImage. width height BufferedImage/TYPE_INT_RGB)
        g (.createGraphics img)]
    (doseq [row (range tate)
            col (range yoko)]
      (draw-tile g 2 (* col tile-size) (* row tile-size)))
    (.dispose g)
    img))

(defn- draw-pattern
  "按复合图案的大小与图样编号逐格贴图"
  [^Graphics2D g {:keys [x y cols rows tiles]}]
  (doseq [row (range rows)
          col (range cols)
          :let [tile-no (nth tiles (+ (* row cols) col))
                dx (+ x (* col tile-size))
                dy (+ y (* row tile-size))]]
    (draw-tile g tile-no dx dy)))

;; ==================== 复合图案 ====================

(def upper-moon
  "上方的月亮由图样 5、6 纵向拼成，每 2 拍（50 毫秒）左移一像素"
  {:x start-x :y 50 :cols 1 :rows 2 :tiles [5 6] :period 2})

(def upper-cloud
  "上方的白云由图样 3、4 横向拼成，每 3 拍（75 毫秒）左移一像素"
  {:x start-x :y 150 :cols 2 :rows 1 :tiles [3 4] :period 3})

(def lower-moon
  "下方的月亮由图样 5、6 纵向拼成，每 4 拍（100 毫秒）左移一像素"
  {:x start-x :y 250 :cols 1 :rows 2 :tiles [5 6] :period 4})

(def lower-cloud
  "下方的白云由图样 3、4 横向拼成，每 5 拍（125 毫秒）左移一像素"
  {:x start-x :y 350 :cols 2 :rows 1 :tiles [3 4] :period 5})

;; ==================== 游戏循环 ====================

(defn- move-pattern
  "到达移动周期的图案向左挪一像素，移出左边后回到起点"
  [frame {:keys [period x] :as pattern}]
  (if (zero? (mod frame period))
    (assoc pattern :x (if (pos? x) (dec x) start-x))
    pattern))

(defn- update-state
  "每拍推进拍号，并按各自周期更新四个复合图案的横坐标"
  [{:keys [frame patterns]}]
  (let [frame (inc frame)]
    {:frame frame
     :patterns (mapv (partial move-pattern frame) patterns)}))

(defn- render
  "先铺背景，再按当前坐标画出四个复合图案"
  [^Graphics2D g {:keys [patterns]}]
  (.drawImage g backdrop 0 0 nil)
  (doseq [pattern patterns]
    (draw-pattern g pattern)))

;; ==================== 运行入口 ====================

(defn -main
  [& _]
  (let [init {:frame 0
              :patterns [upper-moon upper-cloud lower-moon lower-cloud]}]
    (form/launch {:title      "例 5：复合图案的时间差移动"
                  :background [width height Color/BLACK]
                  :interval   interval
                  :init       init
                  :update     update-state
                  :render     render})))
