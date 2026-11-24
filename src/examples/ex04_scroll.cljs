(ns examples.ex04-scroll
  "例 4：大型图像的 4 个方向滚动——甜甜圈型世界。
   世界 = 256×256 格的图样索引（原书 Bigmap，上下左右连接——取模环绕），
   生成规则 1:1 照抄原书（X*Y 同心环渐变 + 边界/中心点）。
   视口 592×432（37×27 图样），每帧按滚动方向移动 2px（原书 Mdot=2），
   渲染 = 视口图样集 + 像素级细偏移（mod 16 对齐，甜甜圈 wrap 用 mod 256）。
   交互：方向键滚动、空格停止（对应原书 5 个按钮）。
   世界查找是纯函数（原书规则的 1:1 翻译），无数组存储。"
  (:require [bigbang.core :as bb]
            [bigbang.graphics.image :as img]))

;; ---- 常量 ----

(def tile-size 16)
(def world-size 256)         ; 世界 256×256 格（甜甜圈）
(def world-px (* world-size tile-size))  ; 世界像素 4096
(def viewport-w 592)         ; 视口宽（37 图样）
(def viewport-h 432)         ; 视口高（27 图样）
(def mdot 2)                 ; 每拍滚动 2px（原书 Mdot）

;; ---- 世界（原书生成规则的 1:1 翻译，纯函数）----

(defn- world-tile
  "世界格 (x,y) 的图样编号（甜甜圈：调用方负责 mod 256）。"
 [x y]
  (cond
    (or (= x 0) (= x 255) (= y 0) (= y 255)) 2
    (and (= x 128) (= y 128)) 2
    (or (< x 5) (> x 250) (< y 5) (> y 250)) 12
    (or (< x 15) (> x 235) (< y 15) (> y 235)) 15
    (and (< x 138) (> x 118) (< y 138) (> y 118)) 15
    (and (< x 148) (> x 108) (< y 148) (> y 108)) 14
    (and (< (* x y) 25000) (> (* x y) 23000)) 13
    (and (< (* x y) 28000) (> (* x y) 20000)) 12
    (and (< (* x y) 31000) (> (* x y) 17000)) 15
    (and (< (* x y) 34000) (> (* x y) 14000)) 13
    (and (< (* x y) 37000) (> (* x y) 11000)) 14
    (and (< (* x y) 40000) (> (* x y) 8000)) 12
    (and (< (* x y) 43000) (> (* x y) 6000)) 15
    (and (< (* x y) 47000) (> (* x y) 4000)) 14
    (and (< (* x y) 50000) (> (* x y) 2000)) 13
    (and (< (* x y) 53000) (> (* x y) 1000)) 12
    :else 2))

;; ---- 滚动 ----

(defn- on-tick
  "按方向每拍移动 2px，甜甜圈 wrap（世界像素取模）。"
  [{:keys [mx my dir] :or {mx (* 109 tile-size) my (* 114 tile-size) dir 0} :as s}]
  (let [mx (case dir 3 (- mx mdot) 4 (+ mx mdot) mx)
        my (case dir 1 (- my mdot) 2 (+ my mdot) my)]
    (assoc s :mx (mod mx world-px) :my (mod my world-px))))

(defn- on-key
  "方向键 = 滚动方向（1 上 2 下 3 左 4 右），空格停止（原书按钮）。"
  [s k]
  (case k
    "ArrowUp"    (assoc s :dir 1)
    "ArrowDown"  (assoc s :dir 2)
    "ArrowLeft"  (assoc s :dir 3)
    "ArrowRight" (assoc s :dir 4)
    " "          (assoc s :dir 0)
    s))

;; ---- 名词派绘制 ----

(defn- placed-viewport
  "视口图样集：38×28 格（多一圈覆盖细偏移），世界坐标取模环绕。"
  [mx my pat]
  (let [ox (- (mod mx tile-size))               ; 像素级细偏移（-15..0）
        oy (- (mod my tile-size))
        gx (quot mx tile-size)                   ; 视口左上的世界格坐标
        gy (quot my tile-size)]
    (for [y (range 0 28)
          x (range 0 38)
          :let [p (world-tile (mod (+ gx x) world-size)
                              (mod (+ gy y) world-size))]]
      [(img/image pat {:x (* (mod p 16) tile-size)
                            :y (* (quot p 16) tile-size)
                            :w tile-size :h tile-size})
       (+ (* x tile-size) ox)
       (+ (* y tile-size) oy)])))

(defn- scene
  "组装当前画面：舞台底板与定位图序列合成清单。
   输入：w h 舞台尺寸（像素）；placed 定位图序列 [[img x y] …]（后者在上）。
   输出：画面清单。"
  [w h placed]
  (into (img/rect w h {:fill "#000"})
        (map (fn [[img x y]] [:translate x y img]) placed)))

(defn- on-draw
  "名词派：592×432 舞台上放视口图样集（双参形态——用素材）。"
  [{:keys [mx my] :or {mx (* 109 tile-size) my (* 114 tile-size)}} assets]
  (scene viewport-w viewport-h
             (placed-viewport mx my (:pat assets))))

(def example
  {:init      {:mx (* 109 tile-size) :my (* 114 tile-size) :dir 0}
   :surface   [640 480 "#000" "#fff"]
   :tick-rate 20
   :assets    {:pat "assets/Pat_Sample.bmp"}
   :on-tick   on-tick
   :on-key    on-key
   :on-draw   on-draw})

(defn main []
  (bb/start! example))
