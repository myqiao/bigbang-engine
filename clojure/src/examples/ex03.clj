(ns examples.ex03
  (:require [common.form :as form]
            [common.images :refer [load-image]])
  (:import [java.awt Color Graphics2D Rectangle]
           [java.awt.event KeyEvent]
           [java.awt.image BufferedImage]))

;; 例 3：图样的重叠与多重地图，两张地图叠成一张舞台，可逐键查看中间结果

;; 运行：clj -M -m examples.ex03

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

(def white
  "图样表中的透明色"
  0xFFFFFF)

;; ==================== 图样数据 ====================

(def ptmap1
  "地图 1 的图样阵列：37 列 × 27 行，按 [x][y] 索引"
  [[2 2 2 2 2 2 2 2 2 2 2 2 2 2 2 2 2 2 2 2 2 2 2 2 2 2 0]
   [2 2 2 2 2 2 2 2 2 2 2 2 2 2 2 2 2 2 2 2 2 2 2 2 2 2 0]
   [2 2 2 2 2 2 2 2 2 2 2 2 2 2 2 2 2 2 2 2 2 2 2 2 2 2 0]
   [2 2 2 2 2 3 2 2 2 2 2 2 2 2 2 2 2 2 2 2 2 2 2 2 2 2 0]
   [2 2 2 2 2 4 2 2 2 2 2 2 2 2 0 2 2 3 2 2 0 2 2 2 2 2 0]
   [2 2 2 2 2 2 2 2 2 2 2 2 2 2 12 2 2 4 2 2 0 2 2 2 2 2 0]
   [2 2 2 2 2 2 2 2 2 2 2 2 2 2 12 2 2 2 2 2 0 2 2 2 2 2 0]
   [2 2 2 2 2 2 2 2 2 2 3 2 2 2 0 2 2 2 2 2 0 2 2 2 2 2 0]
   [2 2 2 2 2 2 2 2 2 2 4 2 2 2 0 2 2 2 2 2 0 2 2 2 2 2 0]
   [2 2 2 2 2 2 2 2 2 2 2 2 2 2 0 2 2 2 2 2 0 2 2 3 2 2 0]
   [2 2 2 2 2 2 2 2 2 2 2 2 2 2 0 2 2 2 2 2 0 2 2 4 2 2 0]
   [2 2 2 2 2 2 2 2 2 2 2 2 2 2 0 2 2 2 2 2 0 2 2 2 2 2 0]
   [2 2 2 2 2 2 2 3 2 2 2 2 2 2 0 2 2 2 2 2 0 2 2 2 2 2 0]
   [2 2 2 2 2 2 2 4 2 2 2 2 2 2 0 2 2 2 2 2 0 2 2 2 2 2 0]
   [2 2 2 2 2 2 2 2 2 2 2 2 2 2 0 2 2 2 2 2 0 2 2 2 2 2 0]
   [2 2 2 2 2 2 2 2 0 2 2 2 2 2 0 2 2 2 2 2 0 2 2 2 2 2 0]
   [2 2 2 2 2 2 2 2 0 2 2 2 2 2 0 2 2 2 2 2 0 2 2 2 2 2 0]
   [2 2 2 2 2 2 2 2 12 2 2 2 2 2 0 2 2 2 2 2 0 2 2 2 2 2 0]
   [2 2 2 2 2 2 2 2 12 2 2 2 2 2 0 2 2 2 2 2 0 2 2 2 2 2 0]
   [2 2 2 2 2 2 2 2 0 2 2 2 2 2 0 2 2 2 2 2 0 2 2 2 2 2 0]
   [2 2 2 2 2 2 2 2 0 2 2 2 2 2 0 2 2 2 2 2 0 2 2 2 2 2 0]
   [2 2 2 2 2 2 2 2 0 2 2 2 2 2 0 2 2 2 2 2 0 2 2 2 2 2 0]
   [2 2 2 2 2 2 3 2 0 2 2 2 2 2 0 2 2 2 2 2 0 2 2 2 2 2 0]
   [2 2 2 2 2 2 4 2 0 2 2 2 2 2 0 2 2 2 2 2 0 2 2 2 2 2 0]
   [2 2 2 2 2 2 2 2 0 2 2 2 2 2 2 2 2 2 2 2 0 2 2 2 2 2 0]
   [2 2 2 2 2 2 2 2 0 2 2 2 2 2 2 2 3 2 2 2 0 2 2 2 2 2 0]
   [2 2 2 2 2 3 2 2 0 2 2 2 2 2 2 2 4 2 2 2 0 2 2 2 2 2 0]
   [2 2 2 2 2 4 2 2 0 2 2 2 2 2 2 2 2 2 2 2 0 2 2 2 2 2 0]
   [2 2 5 6 2 2 2 2 2 2 2 2 2 2 2 2 2 2 2 2 0 2 2 2 2 2 0]
   [2 2 2 2 2 2 2 2 2 2 2 2 2 2 2 2 2 2 2 2 0 2 2 3 2 2 0]
   [2 2 2 2 2 2 2 2 2 2 2 2 2 2 2 2 3 2 2 2 12 2 2 4 2 2 0]
   [2 2 2 2 2 2 2 2 2 2 2 2 2 2 2 2 4 2 2 2 12 2 2 2 2 2 0]
   [2 2 2 2 2 2 3 2 2 2 2 2 2 2 2 2 2 2 2 2 0 2 2 2 2 2 0]
   [2 2 2 2 2 2 4 2 2 2 2 2 2 2 2 2 2 2 2 2 2 2 2 2 2 2 0]
   [2 2 2 2 2 2 2 2 2 2 2 2 2 2 2 2 2 2 2 2 2 2 2 2 2 2 0]
   [2 2 2 2 2 2 2 2 2 2 2 2 2 2 2 2 2 2 2 2 2 2 2 2 2 2 0]
   [2 2 2 2 2 2 2 2 2 2 2 2 2 2 2 2 2 2 2 2 2 2 2 2 2 2 0]])

(def ptmap2
  "地图 2 的图样阵列：37 列 × 27 行，按 [x][y] 索引"
  [[0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 7]
   [0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 7]
   [0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 7]
   [0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 7]
   [0 0 0 0 0 0 0 0 0 0 0 0 0 0 12 0 0 0 0 0 12 0 0 0 0 0 7]
   [0 0 0 0 0 0 0 0 0 0 0 0 0 17 17 17 17 17 17 17 12 0 0 0 0 0 7]
   [0 0 0 0 0 0 0 0 0 0 0 0 0 18 18 18 18 18 18 18 12 0 0 0 0 0 7]
   [0 0 0 0 0 0 0 0 0 0 0 0 0 0 12 0 0 0 0 0 12 0 0 0 0 0 7]
   [0 0 0 0 0 0 0 0 0 0 0 0 0 0 12 0 0 0 0 0 12 0 0 0 0 0 7]
   [0 0 0 0 0 0 0 0 0 0 0 0 0 0 12 0 0 0 0 0 12 0 0 0 0 0 7]
   [0 0 0 0 0 0 0 0 0 0 0 0 0 0 12 0 0 0 0 0 12 0 0 0 0 0 7]
   [0 0 0 0 0 0 0 0 0 0 0 0 0 0 12 0 0 0 0 0 12 0 0 0 0 0 7]
   [0 0 0 0 0 0 0 0 0 0 0 0 0 0 12 0 0 0 0 0 12 0 0 0 0 0 7]
   [0 0 0 0 0 0 0 0 0 0 0 0 0 0 12 0 0 0 0 0 12 0 0 0 0 0 7]
   [0 0 0 0 0 0 0 0 0 0 0 0 0 0 12 0 0 0 0 0 12 0 0 0 0 0 7]
   [0 0 0 0 0 0 0 0 12 0 0 0 0 0 12 0 0 0 0 0 12 0 0 0 0 0 7]
   [0 0 0 0 0 0 0 0 12 0 0 0 0 0 12 0 0 0 0 0 12 0 0 0 0 0 7]
   [0 0 0 0 0 0 0 17 17 17 17 17 17 17 12 0 0 0 0 0 12 0 0 0 0 0 7]
   [0 0 0 0 0 0 0 18 18 18 18 18 18 18 12 0 0 0 0 0 12 0 0 0 0 0 7]
   [0 0 0 0 0 0 0 0 12 0 0 0 0 0 12 0 0 0 0 0 12 0 0 0 0 0 7]
   [0 0 0 0 0 0 0 0 12 0 0 0 0 0 12 0 0 0 0 0 12 0 0 0 0 0 7]
   [0 0 0 0 0 0 0 0 12 0 0 0 0 0 12 0 0 0 0 0 12 0 0 0 0 0 7]
   [0 0 0 0 0 0 0 0 12 0 0 0 0 0 12 0 0 0 0 0 12 0 0 0 0 0 7]
   [0 0 0 0 0 0 0 0 12 0 0 0 0 0 12 0 0 0 0 0 12 0 0 0 0 0 7]
   [0 0 0 0 0 0 0 0 12 0 0 0 0 0 0 0 0 0 0 0 12 0 0 0 0 0 7]
   [0 0 17 17 17 17 17 17 12 0 0 0 0 0 0 0 0 0 0 0 12 0 0 0 0 0 7]
   [0 0 18 18 18 18 18 18 12 0 0 0 0 0 0 0 0 0 0 0 12 0 0 0 0 0 7]
   [0 0 0 0 0 0 0 0 12 0 0 0 0 0 0 0 0 0 0 0 12 0 0 0 0 0 7]
   [0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 12 0 0 0 0 0 7]
   [0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 12 0 0 0 0 0 7]
   [0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 17 17 17 17 17 17 17 7]
   [0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 18 18 18 18 18 18 18 7]
   [0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 12 0 0 0 0 0 7]
   [0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 7]
   [0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 7]
   [0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 7]
   [0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 7]])

;; ==================== 舞台拼装 ====================

(def ^BufferedImage tile-sheet
  "图样表：启动时加载一次缓存"
  (load-image "/ex03/pat-sample.bmp"))

(defn- draw-tile
  "把图样编号 tile-no 的源块贴到画布 g 的 (dx dy) 处：编号换算成图样表上的 16×16 源块"
  [^Graphics2D g ^BufferedImage sheet tile-no dx dy]
  (let [sx (* (mod tile-no 16) tile-size)
        sy (* (quot tile-no 16) tile-size)]
    (.drawImage g sheet dx dy (+ dx tile-size) (+ dy tile-size) sx sy (+ sx tile-size) (+ sy tile-size) nil)))

(defn- draw-map
  "把一张地图的图样逐格贴到画布上：0 号跳过，其余图样按编号取源块"
  [g sheet ptmap]
  (doseq [x (range yoko)
          y (range tate)
          :let [tile-no (nth (nth ptmap x) y)]
          :when (pos? tile-no)]
    (draw-tile g sheet tile-no (* x tile-size) (* y tile-size))))

(defn- map-canvas
  "新建画布并用一张地图铺满：空格保留指定底色"
  [color ptmap]
  (let [img (BufferedImage. (* yoko tile-size) (* tate tile-size) BufferedImage/TYPE_INT_RGB)
        g (.createGraphics img)]
    (.setColor g color)
    (.fillRect g 0 0 (.getWidth img) (.getHeight img))
    (draw-map g tile-sheet ptmap)
    (.dispose g)
    img))

(defn- copy-of
  "复制一张画布"
  [^BufferedImage src]
  (let [img (BufferedImage. (.getWidth src) (.getHeight src) BufferedImage/TYPE_INT_RGB)
        g (.createGraphics img)]
    (.drawImage g src 0 0 nil)
    (.dispose g)
    img))

(def mask
  "去除用模板：图样表中的白色像素变黑，其余像素变白"
  (let [img (BufferedImage. (* tile-size 16) (* tile-size 16) BufferedImage/TYPE_INT_RGB)]
    (doseq [y (range (.getHeight img))
            x (range (.getWidth img))]
      (let [transparent (= white (bit-and (.getRGB tile-sheet x y) 0xFFFFFF))]
        (.setRGB img x y (if transparent (.getRGB Color/BLACK) (.getRGB Color/WHITE)))))
    img))

(def base-image
  "底图：地图 1 用原色图样表逐格贴出"
  (map-canvas Color/BLACK ptmap1))

(def map2-layer
  "地图 2 单层：地图 2 用原色图样表逐格贴出，黑底方便看清将要叠加的图样"
  (map-canvas Color/BLACK ptmap2))

(defn- combine
  "把 src 逐像素合并到 dest 的 area 区域：src 与 area 等大，像素按 op 计算"
  [^BufferedImage dest ^Rectangle area ^BufferedImage src op]
  (let [x (.x area)
        y (.y area)]
    (doseq [yy (range (.height area))
            xx (range (.width area))]
      (.setRGB dest (+ x xx) (+ y yy)
               (unchecked-int (op (.getRGB dest (+ x xx) (+ y yy)) (.getRGB src xx yy)))))))

(def punched-image
  "打洞图：底图的副本上，按地图 2 的格子把模板中对应的黑白块与底图做或运算"
  (let [img (copy-of base-image)]
    (doseq [x (range yoko)
            y (range tate)
            :let [tile-no (nth (nth ptmap2 x) y)
                  sx (* (mod tile-no 16) tile-size)
                  sy (* (quot tile-no 16) tile-size)]
            :when (pos? tile-no)]
      (combine img (Rectangle. (* x tile-size) (* y tile-size) tile-size tile-size)
               (.getSubimage mask sx sy tile-size tile-size)
               bit-or))
    img))

(def stage
  "舞台：打洞图的副本上，按地图 2 的同一批格子与地图 2 单层做与运算"
  (let [img (copy-of punched-image)]
    (doseq [x (range yoko)
            y (range tate)
            :when (pos? (nth (nth ptmap2 x) y))]
      (combine img (Rectangle. (* x tile-size) (* y tile-size) tile-size tile-size)
               (.getSubimage map2-layer (* x tile-size) (* y tile-size) tile-size tile-size)
               bit-and))
    img))

;; ==================== 游戏循环 ====================

(defn- on-key
  "按键 1-5 依次查看模板、底图、地图 2 单层、打洞图、舞台，其余按键保持原状态"
  [s ^KeyEvent e]
  (let [key-code (.getKeyCode e)]
    (if (<= KeyEvent/VK_1 key-code KeyEvent/VK_5)
      (- key-code KeyEvent/VK_0)
      s)))

(defn- render
  "按状态把对应阶段的图贴到窗体左上角"
  [^Graphics2D g s]
  (let [page (case s
               1 mask
               2 base-image
               3 map2-layer
               4 punched-image
               stage)]
    (.drawImage g page 0 0 nil)))

;; ==================== 运行入口 ====================

(defn -main
  [& _]
  (let [w (* yoko tile-size)
        h (* tate tile-size)]
    (form/launch {:title      "例 3：图样的重叠与多重地图"
                  :background [w h Color/BLACK]
                  :interval   100
                  :init       5                    ; 初始状态：显示舞台
                  :update     identity
                  :render     render
                  :on-key     on-key})))
