(ns examples.ex04-scroll
  "例 4：大型图像的四个方向滚动——甜甜圈世界。
   世界是 256×256 格的图样编号（原书 Bigmap，上下左右取模环绕），
   编号按原书生成规则逐项翻译；视口 592×432 像素（37×27 格），
   方向键设定滚动方向、空格停止，每拍滚动 2 像素。
   图样数据逐项提取自原书源码 REI_04.PAS。"
  (:require [bigbang.core :as bb]
            [bigbang.graphics.color :as color]
            [bigbang.graphics.image :as img]))

;; ---- 常量 ----

(def TILE-SIZE
  "图样边长（像素），图样为正方形。"
  16)

(def TILES-PER-ROW
  "图样表每行的图样数。"
  16)

(def WORLD-SIZE
  "世界每边的格数：世界是 256×256 格的甜甜圈，上下左右相连。"
  256)

(def WORLD-WIDTH
  "世界每边的像素数 = 世界格数 × 图样边长。"
  (* WORLD-SIZE TILE-SIZE))

(def VIEWPORT-WIDTH
  "视口宽度（像素）= 37 格 × 图样边长（原书 GmenX）。"
  592)

(def VIEWPORT-HEIGHT
  "视口高度（像素）= 27 格 × 图样边长（原书 GmenY）。"
  432)

(def SCROLL-STEP
  "每拍滚动的像素数（原书 Mdot = 2）。"
  2)

(def VIEWPORT-COLS
  "每帧横向覆盖的图样数：视口格数 + 1（多一列兜住不足一格的像素偏移）。"
  (inc (quot VIEWPORT-WIDTH TILE-SIZE)))

(def VIEWPORT-ROWS
  "每帧纵向覆盖的图样数：视口格数 + 1（多一行兜住不足一格的像素偏移）。"
  (inc (quot VIEWPORT-HEIGHT TILE-SIZE)))

(def INITIAL-WORLD-X
  "初始视口左上角的世界像素 x 坐标（原书 MapX = 109 格）。"
  (* 109 TILE-SIZE))

(def INITIAL-WORLD-Y
  "初始视口左上角的世界像素 y 坐标（原书 MapY = 114 格）。"
  (* 114 TILE-SIZE))

;; ---- 世界（原书生成规则的逐项翻译，纯函数）----

(defn- world-pos->tile-number
  "返回世界坐标 (x, y) 处的图样编号（调用方负责把坐标取模到世界范围内）。"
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

;; ---- 视口贴图 ----

(defn- tile-number->rect
  "返回图样编号对应的图样表裁剪矩形。"
  [tile-number]
  {:x (* (mod tile-number TILES-PER-ROW) TILE-SIZE)
   :y (* (quot tile-number TILES-PER-ROW) TILE-SIZE)
   :w TILE-SIZE :h TILE-SIZE})

(defn viewport->tiles
  "把视口转换成贴图清单（世界坐标取模环绕），
   返回 [[图样编号 视口内 x 视口内 y] …]；坐标可小于 0（不足一格的像素偏移）。"
  [world-x world-y]
  (let [offset-x   (- (mod world-x TILE-SIZE))
        offset-y   (- (mod world-y TILE-SIZE))
        left-tile  (quot world-x TILE-SIZE)
        top-tile   (quot world-y TILE-SIZE)]
    (for [y (range VIEWPORT-ROWS)
          x (range VIEWPORT-COLS)]
      [(world-pos->tile-number (mod (+ left-tile x) WORLD-SIZE)
                               (mod (+ top-tile y) WORLD-SIZE))
       (+ (* x TILE-SIZE) offset-x)
       (+ (* y TILE-SIZE) offset-y)])))

;; ---- 世界程序 ----

(defn- on-tick
  "按当前方向每拍平移视口，越界时取模环绕（甜甜圈）。"
  [{:keys [world-x world-y direction] :as state}]
  (let [world-x (case direction
                  :left (- world-x SCROLL-STEP)
                  :right (+ world-x SCROLL-STEP)
                  world-x)
        world-y (case direction
                  :up (- world-y SCROLL-STEP)
                  :down (+ world-y SCROLL-STEP)
                  world-y)]
    (assoc state :world-x (mod world-x WORLD-WIDTH)
                 :world-y (mod world-y WORLD-WIDTH))))

(defn- on-key
  "方向键设定滚动方向、空格停止，其余按键保持原状态（对应原书 5 个按钮）。"
  [state key]
  (case key
    "ArrowUp"    (assoc state :direction :up)
    "ArrowDown"  (assoc state :direction :down)
    "ArrowLeft"  (assoc state :direction :left)
    "ArrowRight" (assoc state :direction :right)
    " "          (assoc state :direction :stopped)
    state))

(defn- on-draw
  "渲染当前画面：以黑色底板起底，把视口内的图样逐个贴到舞台上。"
  [{:keys [world-x world-y]} {:keys [tile-sheet]}]
  ;; 用 copy-rect 而不是 underlay-xy：它的产物尺寸固定为舞台，
  ;; 贴图坐标即使为负（不足一格的像素偏移）也不会把整幅画面推歪。
  (reduce (fn [scene [tile-number x y]]
            (img/copy-rect scene
                           {:x x :y y :w TILE-SIZE :h TILE-SIZE}
                           tile-sheet
                           (tile-number->rect tile-number)
                           :copy))
          (img/empty-scene VIEWPORT-WIDTH VIEWPORT-HEIGHT {:fill color/black})
          (viewport->tiles world-x world-y)))

(def example
  "世界程序配置。"
  {:init      {:world-x   INITIAL-WORLD-X
               :world-y   INITIAL-WORLD-Y
               :direction :stopped}
   :surface   [VIEWPORT-WIDTH VIEWPORT-HEIGHT color/black color/white]
   :tick-rate 20
   :assets    {:tile-sheet "assets/Pat_Sample.bmp"}
   :on-tick   on-tick
   :on-key    on-key
   :on-draw   on-draw})

(defn main
  "程序入口。"
  []
  (bb/start! example))
