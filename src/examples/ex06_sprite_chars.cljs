(ns examples.ex06-sprite-chars
  "例 6：向真正的简易零件贴图挑战——角色编号系统 + 移动模式轮换。
   角色 record（原书 TchrDt）：{:used 角色开关, :sban 复合图案编号,
   :x :y 坐标, :smov 移动模式}；复合图案按编号登记（sprites 表），
   角色只需 :sban 引用——原书「以编号区别复合图案」的教学点。
   移动模式（原书 NewXY）：1 右 1px / 2 上 2px / 3 左 3px / 4 下 4px，
   出界回 (279,199) 并轮换到下一种模式（绕圈轨迹）；3 角色 smov 0/1/2
   出发 → 不同轨迹。Used=0 的角色不画（原书角色开关）。
   精灵合成：mask(OR) + 图样(AND) 两步（例 3 手法），mask 表惰性预处理一次。"
  (:require [bigbang.core :as bb]
            [bigbang.graphics.image :as img]
            [bigbang.graphics.surface :as surface]
            [bigbang.graphics.surface.bitmap :refer [bitmap]]))

;; ---- 常量 ----

(def tile-size 16)
(def yoko 37)
(def tate 27)
(def stage-w (* yoko tile-size))
(def stage-h (* tate tile-size))

;; ---- 复合图案登记表（按编号引用——原书教学点）----

(def sprites
  "复合图案：w×h + tiles（行主序）。2 号图样 = 天蓝填充（图案的\"底\"）。"
  {0 {:w 2 :h 3 :tiles [2 2 24 25 26 27]}
   1 {:w 2 :h 3 :tiles [2 2 28 29 30 31]}
   2 {:w 2 :h 3 :tiles [2 2 32 33 48 49]}})

;; ---- 背景（BkImage 同心矩形，原书规则）----

(defn- bg-tile
  "背景格 (x,y) 的图样编号：外环 14、中环 12、中心 7。"
  [x y]
  (cond
    (or (< x 14) (> x 22) (< y 9) (> y 17)) 14
    (or (< x 16) (> x 20) (< y 11) (> y 15)) 12
    :else 7))

;; ---- 角色（原书 TchrDt）----

(def init-chrs
  [{:used 1 :sban 0 :x 279 :y 199 :smov 0}   ; 停止
   {:used 1 :sban 1 :x 279 :y 199 :smov 1}   ; 向右
   {:used 1 :sban 2 :x 279 :y 199 :smov 2}]) ; 向上

(defn- new-xy
  "原书 NewXY：按移动模式改坐标；出界回 (279,199) 并轮换模式。"
  [{:keys [smov x y] :as c}]
  (case smov
    1 (if (> (inc x) stage-w)
        (assoc c :x 279 :smov 2)
        (assoc c :x (inc x)))
    2 (if (< (- y 2) -31)
        (assoc c :y 199 :smov 3)
        (assoc c :y (- y 2)))
    3 (if (< (- x 3) -31)
        (assoc c :x 279 :smov 4)
        (assoc c :x (- x 3)))
    4 (if (> (+ y 4) stage-h)
        (assoc c :y 199 :smov 1)
        (assoc c :y (+ y 4)))
    c))

(defn- on-tick
  [{:keys [chrs] :or {chrs init-chrs} :as s}]
  (assoc s :chrs (mapv new-xy chrs)))

;; ---- mask 表（例 3 同款，惰性一次）----

(def xpat-cache (atom nil))

(defn- make-xpat-table [image]
  (let [c   (bitmap 256 256)
        ctx (surface/raw-ctx c)]
    (.drawImage ctx image 0 0)
    (let [d (.getImageData ctx 0 0 256 256)
          a (.-data d)
          n (alength a)]
      (loop [i 0]
        (when (< i n)
          (when (and (= (aget a i) 255)
                     (= (aget a (inc i)) 255)
                     (= (aget a (+ i 2)) 255))
            (aset a i 0)
            (aset a (inc i) 0)
            (aset a (+ i 2) 0))
          (recur (+ i 4))))
      (.putImageData ctx d 0 0))
    (set! (.-globalCompositeOperation ctx) "lighter")
    (set! (.-filter ctx) "invert(1)")
    (.drawImage ctx image 0 0)
    (set! (.-filter ctx) "none")
    (set! (.-globalCompositeOperation ctx) "source-over")
    c))

(defn- xpat-table [pat]
  (or @xpat-cache
      (let [t (make-xpat-table (:img pat))]
        (reset! xpat-cache t)
        t)))

;; ---- 名词派绘制 ----

(defn- tile-img
  "编号 t 的图样 → 带源裁剪的图值。"
  [pat t]
  (img/image pat {:x (* (mod t 16) tile-size)
                       :y (* (quot t 16) tile-size)
                       :w tile-size :h tile-size}))

(defn- placed-tiles
  "通用逐格放置：img-fn(x,y) → 图值，遍历 cols×rows。"
  [img-fn cols rows]
  (for [y (range rows)
        x (range cols)
        :let [g (img-fn x y)]
        :when (some? g)]
    [g (* x tile-size) (* y tile-size)]))

(defn- placed-sprites
  "角色层：Used=1 的角色，复合图案逐格（每格 mask 两步合成）。"
  [pat xpat chrs]
  (for [{:keys [used sban x y]} chrs
        :when (= used 1)
        :let [{:keys [w tiles]} (get sprites sban)]
        i (range (count tiles))
        :let [t (nth tiles i)
              crop {:x (* (mod t 16) tile-size)
                    :y (* (quot t 16) tile-size)
                    :w tile-size :h tile-size}
              tx (+ x (* (mod i w) tile-size))
              ty (+ y (* (quot i w) tile-size))]]
    [(into (img/composite "lighter" (img/image xpat crop))
           (img/composite "multiply" (tile-img pat t)))
     tx ty]))

(defn- placed-bg
  "背景层：BkImage 同心矩形逐格铺。"
  [pat]
  (placed-tiles
   (fn [x y] (tile-img pat (bg-tile x y)))
   yoko tate))

(defn- scene
  "组装当前画面：舞台底板与定位图序列合成清单。
   输入：w h 舞台尺寸（像素）；placed 定位图序列 [[img x y] …]（后者在上）。
   输出：画面清单。"
  [w h placed]
  (into (img/rect w h {:fill "#000"})
        (map (fn [[img x y]] [:translate x y img]) placed)))

(defn- on-draw
  "背景层 + 角色层（名词派；双参形态——用素材）。"
  [{:keys [chrs] :or {chrs init-chrs}} assets]
  (let [pat  (:pat assets)
        xpat (xpat-table pat)]
    (let [cmds (scene stage-w stage-h
                      (into (placed-bg pat)
                            (placed-sprites pat xpat chrs)))]
      (println "EX06-CMDS:" (pr-str (take 4 cmds)))
      cmds)))

(def example
  {:init      {:chrs init-chrs}
   :surface   [640 480 "#000" "#fff"]
   :tick-rate 20
   :assets    {:pat "assets/Pat_Sample.bmp"}
   :on-tick   on-tick
   :on-draw   on-draw})

(defn main []
  (bb/start! example))
