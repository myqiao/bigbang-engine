(ns examples.ex03-overlap
  "例 3：图样的重叠与多重地图（Multi Map）——软件 sprite 透明色手法。
   白色 = 透明色（书例 2 起的约定）：精灵图样的白色区域透出背景。
   手法（原书 CopyRect 的 canvas 等价）：
   - 去除用模板表（mask）一次性预处理：整表拷贝 → 白转黑 → invert(源) OR 合成
     （非白区必有一位 0 → 反转后为 1 → OR 后实体区全白；白区反转全 0 → 保持黑）
   - 前景精灵每格两步：lighter 贴 mask（OR：透明区保背景、实体区糊白）
     → multiply 贴图样（AND：白区保留图样、实体区落地）——二值合成下与位运算精确等效
   - 多重地图：背景层（Ptmap1 天空）+ 前景层（Ptmap2 精灵，0 号跳过）——0 跳过
     正是原书的效率要点
   交互：键盘 1 = 显示去除模板表，2 = 显示多重地图合成结果（对应原书按钮）。
   mask 预处理属程序性初始化（清单外，raw-ctx 逃生口，ADR #10/#11），惰性执行一次。"
  (:require [bigbang.core :as bb]
            [bigbang.graphics.image :as img]
            [bigbang.graphics.surface :as surface]
            [bigbang.graphics.surface.bitmap :refer [bitmap]]))

;; ---- 常量 ----

(def tile-size 16)
(def yoko 37)
(def tate 27)

;; ---- 两层地图（原书 Ptmap1/Ptmap2，1:1 提取，[X,Y] 列主序）----

(def ptmap1
  "背景层（天空场景——例 2 图 2 的图样集）"
  [  [ 2  2  2  2  2  2  2  2  2  2  2  2  2  2  2  2  2  2  2  2  2  2  2  2  2  2  0]
  [ 2  2  2  2  2  2  2  2  2  2  2  2  2  2  2  2  2  2  2  2  2  2  2  2  2  2  0]
  [ 2  2  2  2  2  2  2  2  2  2  2  2  2  2  2  2  2  2  2  2  2  2  2  2  2  2  0]
  [ 2  2  2  2  2  3  2  2  2  2  2  2  2  2  2  2  2  2  2  2  2  2  2  2  2  2  0]
  [ 2  2  2  2  2  4  2  2  2  2  2  2  2  2  0  2  2  3  2  2  0  2  2  2  2  2  0]
  [ 2  2  2  2  2  2  2  2  2  2  2  2  2  2 12  2  2  4  2  2  0  2  2  2  2  2  0]
  [ 2  2  2  2  2  2  2  2  2  2  2  2  2  2 12  2  2  2  2  2  0  2  2  2  2  2  0]
  [ 2  2  2  2  2  2  2  2  2  2  3  2  2  2  0  2  2  2  2  2  0  2  2  2  2  2  0]
  [ 2  2  2  2  2  2  2  2  2  2  4  2  2  2  0  2  2  2  2  2  0  2  2  2  2  2  0]
  [ 2  2  2  2  2  2  2  2  2  2  2  2  2  2  0  2  2  2  2  2  0  2  2  3  2  2  0]
  [ 2  2  2  2  2  2  2  2  2  2  2  2  2  2  0  2  2  2  2  2  0  2  2  4  2  2  0]
  [ 2  2  2  2  2  2  2  2  2  2  2  2  2  2  0  2  2  2  2  2  0  2  2  2  2  2  0]
  [ 2  2  2  2  2  2  2  3  2  2  2  2  2  2  0  2  2  2  2  2  0  2  2  2  2  2  0]
  [ 2  2  2  2  2  2  2  4  2  2  2  2  2  2  0  2  2  2  2  2  0  2  2  2  2  2  0]
  [ 2  2  2  2  2  2  2  2  2  2  2  2  2  2  0  2  2  2  2  2  0  2  2  2  2  2  0]
  [ 2  2  2  2  2  2  2  2  0  2  2  2  2  2  0  2  2  2  2  2  0  2  2  2  2  2  0]
  [ 2  2  2  2  2  2  2  2  0  2  2  2  2  2  0  2  2  2  2  2  0  2  2  2  2  2  0]
  [ 2  2  2  2  2  2  2  2 12  2  2  2  2  2  0  2  2  2  2  2  0  2  2  2  2  2  0]
  [ 2  2  2  2  2  2  2  2 12  2  2  2  2  2  0  2  2  2  2  2  0  2  2  2  2  2  0]
  [ 2  2  2  2  2  2  2  2  0  2  2  2  2  2  0  2  2  2  2  2  0  2  2  2  2  2  0]
  [ 2  2  2  2  2  2  2  2  0  2  2  2  2  2  0  2  2  2  2  2  0  2  2  2  2  2  0]
  [ 2  2  2  2  2  2  2  2  0  2  2  2  2  2  0  2  2  2  2  2  0  2  2  2  2  2  0]
  [ 2  2  2  2  2  2  3  2  0  2  2  2  2  2  0  2  2  2  2  2  0  2  2  2  2  2  0]
  [ 2  2  2  2  2  2  4  2  0  2  2  2  2  2  0  2  2  2  2  2  0  2  2  2  2  2  0]
  [ 2  2  2  2  2  2  2  2  0  2  2  2  2  2  2  2  2  2  2  2  0  2  2  2  2  2  0]
  [ 2  2  2  2  2  2  2  2  0  2  2  2  2  2  2  2  3  2  2  2  0  2  2  2  2  2  0]
  [ 2  2  2  2  2  3  2  2  0  2  2  2  2  2  2  2  4  2  2  2  0  2  2  2  2  2  0]
  [ 2  2  2  2  2  4  2  2  0  2  2  2  2  2  2  2  2  2  2  2  0  2  2  2  2  2  0]
  [ 2  2  5  6  2  2  2  2  2  2  2  2  2  2  2  2  2  2  2  2  0  2  2  2  2  2  0]
  [ 2  2  2  2  2  2  2  2  2  2  2  2  2  2  2  2  2  2  2  2  0  2  2  3  2  2  0]
  [ 2  2  2  2  2  2  2  2  2  2  2  2  2  2  2  2  3  2  2  2 12  2  2  4  2  2  0]
  [ 2  2  2  2  2  2  2  2  2  2  2  2  2  2  2  2  4  2  2  2 12  2  2  2  2  2  0]
  [ 2  2  2  2  2  2  3  2  2  2  2  2  2  2  2  2  2  2  2  2  0  2  2  2  2  2  0]
  [ 2  2  2  2  2  2  4  2  2  2  2  2  2  2  2  2  2  2  2  2  2  2  2  2  2  2  0]
  [ 2  2  2  2  2  2  2  2  2  2  2  2  2  2  2  2  2  2  2  2  2  2  2  2  2  2  0]
  [ 2  2  2  2  2  2  2  2  2  2  2  2  2  2  2  2  2  2  2  2  2  2  2  2  2  2  0]
  [ 2  2  2  2  2  2  2  2  2  2  2  2  2  2  2  2  2  2  2  2  2  2  2  2  2  2  0]])

(def ptmap2
  "前景精灵层（0 号 = 透明跳过——多重地图的效率要点）"
  [  [ 0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  7]
  [ 0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  7]
  [ 0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  7]
  [ 0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  7]
  [ 0  0  0  0  0  0  0  0  0  0  0  0  0  0 12  0  0  0  0  0 12  0  0  0  0  0  7]
  [ 0  0  0  0  0  0  0  0  0  0  0  0  0 17 17 17 17 17 17 17 12  0  0  0  0  0  7]
  [ 0  0  0  0  0  0  0  0  0  0  0  0  0 18 18 18 18 18 18 18 12  0  0  0  0  0  7]
  [ 0  0  0  0  0  0  0  0  0  0  0  0  0  0 12  0  0  0  0  0 12  0  0  0  0  0  7]
  [ 0  0  0  0  0  0  0  0  0  0  0  0  0  0 12  0  0  0  0  0 12  0  0  0  0  0  7]
  [ 0  0  0  0  0  0  0  0  0  0  0  0  0  0 12  0  0  0  0  0 12  0  0  0  0  0  7]
  [ 0  0  0  0  0  0  0  0  0  0  0  0  0  0 12  0  0  0  0  0 12  0  0  0  0  0  7]
  [ 0  0  0  0  0  0  0  0  0  0  0  0  0  0 12  0  0  0  0  0 12  0  0  0  0  0  7]
  [ 0  0  0  0  0  0  0  0  0  0  0  0  0  0 12  0  0  0  0  0 12  0  0  0  0  0  7]
  [ 0  0  0  0  0  0  0  0  0  0  0  0  0  0 12  0  0  0  0  0 12  0  0  0  0  0  7]
  [ 0  0  0  0  0  0  0  0  0  0  0  0  0  0 12  0  0  0  0  0 12  0  0  0  0  0  7]
  [ 0  0  0  0  0  0  0  0 12  0  0  0  0  0 12  0  0  0  0  0 12  0  0  0  0  0  7]
  [ 0  0  0  0  0  0  0  0 12  0  0  0  0  0 12  0  0  0  0  0 12  0  0  0  0  0  7]
  [ 0  0  0  0  0  0  0 17 17 17 17 17 17 17 12  0  0  0  0  0 12  0  0  0  0  0  7]
  [ 0  0  0  0  0  0  0 18 18 18 18 18 18 18 12  0  0  0  0  0 12  0  0  0  0  0  7]
  [ 0  0  0  0  0  0  0  0 12  0  0  0  0  0 12  0  0  0  0  0 12  0  0  0  0  0  7]
  [ 0  0  0  0  0  0  0  0 12  0  0  0  0  0 12  0  0  0  0  0 12  0  0  0  0  0  7]
  [ 0  0  0  0  0  0  0  0 12  0  0  0  0  0 12  0  0  0  0  0 12  0  0  0  0  0  7]
  [ 0  0  0  0  0  0  0  0 12  0  0  0  0  0 12  0  0  0  0  0 12  0  0  0  0  0  7]
  [ 0  0  0  0  0  0  0  0 12  0  0  0  0  0 12  0  0  0  0  0 12  0  0  0  0  0  7]
  [ 0  0  0  0  0  0  0  0 12  0  0  0  0  0  0  0  0  0  0  0 12  0  0  0  0  0  7]
  [ 0  0 17 17 17 17 17 17 12  0  0  0  0  0  0  0  0  0  0  0 12  0  0  0  0  0  7]
  [ 0  0 18 18 18 18 18 18 12  0  0  0  0  0  0  0  0  0  0  0 12  0  0  0  0  0  7]
  [ 0  0  0  0  0  0  0  0 12  0  0  0  0  0  0  0  0  0  0  0 12  0  0  0  0  0  7]
  [ 0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0 12  0  0  0  0  0  7]
  [ 0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0 12  0  0  0  0  0  7]
  [ 0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0 17 17 17 17 17 17 17  7]
  [ 0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0 18 18 18 18 18 18 18  7]
  [ 0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0 12  0  0  0  0  0  7]
  [ 0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  7]
  [ 0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  7]
  [ 0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  7]
  [ 0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  0  7]])

;; ---- 去除用模板表（mask）——惰性预处理一次 ----

(def xpat-cache (atom nil))

(defn- make-xpat-table
  "原书三步的 canvas 等价（一次性的程序性预处理，raw-ctx 逃生口）：
   ① 整表拷贝 ② 白转黑（逐像素） ③ invert(源) 后 lighter 合成。"
  [image]
  (let [c   (bitmap 256 256)
        ctx (surface/raw-ctx c)]
    (.drawImage ctx image 0 0)                          ; ①
    (let [d (.getImageData ctx 0 0 256 256)
          a (.-data d)
          n (alength a)]
      (loop [i 0]                                       ; ② 白→黑
        (when (< i n)
          (when (and (= (aget a i) 255)
                     (= (aget a (inc i)) 255)
                     (= (aget a (+ i 2)) 255))
            (aset a i 0)
            (aset a (inc i) 0)
            (aset a (+ i 2) 0))
          (recur (+ i 4))))
      (.putImageData ctx d 0 0))
    (set! (.-globalCompositeOperation ctx) "lighter")   ; ③ invert + OR
    (set! (.-filter ctx) "invert(1)")
    (.drawImage ctx image 0 0)
    (set! (.-filter ctx) "none")
    (set! (.-globalCompositeOperation ctx) "source-over")
    c))

(defn- xpat-table
  "mask 表：惰性执行一次，之后纯读缓存（ADR #11 的已知微小妥协）。"
  [pat]
  (or @xpat-cache
      (let [t (make-xpat-table (:img pat))]
        (reset! xpat-cache t)
        t)))

;; ---- 名词派绘制 ----

(defn- sprite
  "前景精灵：mask(OR) + 图样(AND) 两步合成的组合图（位置无关的 IR 片段）。"
  [pat xpat p]
  (let [crop {:sx (* (mod p 16) tile-size)
              :sy (* (quot p 16) tile-size)
              :sw tile-size :sh tile-size}]
    (into (img/composite "lighter" (img/draw-image xpat crop))
          (img/composite "multiply" (img/draw-image pat crop)))))

(defn- placed-layer
  "一层地图 → 定位图序列。draw-fn(x,y) 返回该格的图值或 nil（0 号跳过）。"
  [draw-fn]
  (for [y (range tate)
        x (range yoko)
        :let [g (draw-fn x y)]
        :when (some? g)]
    [g (* x tile-size) (* y tile-size)]))

(defn- on-draw
  "名词派。:xpat → 显示模板表；:scene → 多重地图合成（背景 + 前景精灵）。"
  [{:keys [view] :or {view :scene}} assets]
  (let [pat  (:pat assets)
        xpat (xpat-table pat)
        background (placed-layer
                    (fn [x y] (let [p (get-in ptmap1 [x y])]
                                (when (not= p 0)
                                  (img/draw-image pat {:sx (* (mod p 16) tile-size)
                                                       :sy (* (quot p 16) tile-size)
                                                       :sw tile-size :sh tile-size})))))
        sprites (placed-layer
                 (fn [x y] (let [p (get-in ptmap2 [x y])]
                             (when (not= p 0)
                               (sprite pat xpat p)))))
        world (into background sprites)]
    (case view
      :xpat (img/place (img/draw-image xpat) 24 24
                       (img/empty-scene 640 480 {:fill "#000"}))
      (img/scene (* yoko tile-size) (* tate tile-size) world))))

(defn- on-key
  "1 = 模板表，2 = 多重地图（对应原书按钮）。"
  [s k]
  (case k
    "1" (assoc s :view :xpat)
    "2" (assoc s :view :scene)
    s))

(def example
  {:init      {:view :scene}
   :surface   [640 480 "#000" "#fff"]
   :tick-rate 20
   :assets    {:pat "assets/Pat_Sample.bmp"}
   :on-key    on-key
   :on-draw   on-draw})

(defn main []
  (bb/start! example))
