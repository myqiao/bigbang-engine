(ns examples.ex05-composite-chars
  "例 5：复合图案的时间差移动——迈向多角色独立移动的第一步。
   复合图案（角色）= 原书 TpatDt record 的 CLJS map 等价：
   {:x :y 坐标, :w :h 图样行列数, :tiles 图样编号数组, :period 节拍, :acc 累计}。
   月亮 = 纵向 1×2（图样 5,6），白云 = 横向 2×1（图样 3,4）。
   时间差移动（原书多 timer 不同 interval 的架构等价）：统一 tick 20ms，
   每个角色自带节拍 period（2/3/4/5 拍动 1px）——速度比与原书一致。
   背景 = 天蓝舞台（原书：图样 2 铺满的天蓝色）。角色出左界回右端。"
  (:require [bigbang.core :as bb]
            [bigbang.graphics.image :as img]))

;; ---- 常量 ----

(def tile-size 16)
(def yoko 37)
(def tate 27)
(def stage-w (* yoko tile-size))     ; 592
(def stage-h (* tate tile-size))     ; 432
(def sky "#87ceeb")                  ; 天蓝（原书背景色）

;; ---- 复合图案（record 的 map 等价）----

(defn- chr
  "构造一个角色：tiles 图样编号数组按 w 列排布；period 越大越慢。"
  [x y w h tiles period]
  {:x x :y y :w w :h h :tiles tiles :period period :acc 0})

(def init-chrs
  "原书 Chr1-4：月亮（1×2, 图样 5,6）/ 白云（2×1, 图样 3,4）交替，
   从右端起向左飘，节拍 2/3/4/5（原书 interval 50/75/100/125 的速度比）。"
  [(chr (- stage-w 32)  50 1 2 [5 6] 2)
   (chr (- stage-w 32) 150 2 1 [3 4] 3)
   (chr (- stage-w 32) 250 1 2 [5 6] 4)
   (chr (- stage-w 32) 350 2 1 [3 4] 5)])

;; ---- 时间差移动 ----

(defn- advance
  "一个角色走一拍：acc 满 period 才动 1px；出左界回右端（原书 wrap）。"
  [{:keys [period] :as c}]
  (let [acc (inc (:acc c))]
    (if (>= acc period)
      (let [x (dec (:x c))]
        (assoc c :acc 0 :x (if (neg? x) (- stage-w 32) x)))
      (assoc c :acc acc))))

(defn- on-tick
  [{:keys [chrs tick] :or {chrs init-chrs tick 0} :as s}]
  (assoc s :chrs (mapv advance chrs) :tick (inc tick)))

;; ---- 名词派绘制 ----

(defn- chr-placed
  "一个角色 → 定位图序列：tiles 按 w 列排布，图样编号 → 源裁剪图值。"
  [pat {:keys [x y w tiles]}]
  (map-indexed (fn [i t]
                 (let [tx (mod i w)
                       ty (quot i w)]
                   [(img/image pat {:x (* (mod t 16) tile-size)
                                         :y (* (quot t 16) tile-size)
                                         :w tile-size :h tile-size})
                    (+ x (* tx tile-size))
                    (+ y (* ty tile-size))]))
               tiles))

(defn- scene
  "组装当前画面：舞台底板与定位图序列合成清单。
   输入：w h 舞台尺寸（像素）；placed 定位图序列 [[img x y] …]（后者在上）。
   输出：画面清单。"
  [w h placed]
  (into (img/rect w h {:fill sky})
        (map (fn [[img x y]] [:translate x y img]) placed)))

(defn- on-draw
  "天蓝舞台上放所有角色的定位图序列（双参形态——用素材）。"
  [{:keys [chrs] :or {chrs init-chrs}} assets]
  (let [pat (:pat assets)]
    (scene stage-w stage-h sky
               (mapcat #(chr-placed pat %) chrs))))

(def example
  {:init      {:chrs init-chrs :tick 0}
   :surface   [640 480 "#000" "#fff"]
   :tick-rate 20
   :assets    {:pat "assets/Pat_Sample.bmp"}
   :on-tick   on-tick
   :on-draw   on-draw})

(defn main []
  (bb/start! example))
