(ns examples.ex04
  (:require [common.form :as form]
            [common.images :refer [load-image]])
  (:import [java.awt Color Graphics2D]
           [java.awt.event KeyEvent]
           [java.awt.image BufferedImage]))

;; 例 4：大型图像的四向卷动

;; 运行：clj -M -m examples.ex04

;; ==================== 常量 ====================

(def tile-size
  "图样边长（像素）"
  16)

(def buffer-cols
  "窗口缓冲区的横向图样数，比视口多两列"
  39)

(def buffer-rows
  "窗口缓冲区的纵向图样数，比视口多两行"
  29)

(def view-cols
  "视口的横向图样数"
  (- buffer-cols 2))

(def view-rows
  "视口的纵向图样数"
  (- buffer-rows 2))

(def width
  "视口宽度（像素）"
  (* view-cols tile-size))

(def height
  "视口高度（像素）"
  (* view-rows tile-size))

(def scroll-step
  "每拍滚动的像素数"
  2)

(def scroll-limit
  "像素偏移的限值，到达任一端后窗口换格"
  (* 2 tile-size))

;; ==================== 世界地图 ====================

(defn- tile-no-at
  "返回世界坐标 (x, y) 处的图样编号，坐标已取模到 0 至 255"
  [x y]
  (cond
    (or (= x 0) (= x 255) (= y 0) (= y 255)) 2
    (and (= x 128) (= y 128)) 2
    (or (not (<= 5 x 250)) (not (<= 5 y 250))) 12
    (or (not (<= 15 x 235)) (not (<= 15 y 235))) 15
    (and (<= 119 x 137) (<= 119 y 137)) 15
    (and (<= 109 x 147) (<= 109 y 147)) 14
    (<= 23001 (* x y) 24999) 13
    (<= 20001 (* x y) 27999) 12
    (<= 17001 (* x y) 30999) 15
    (<= 14001 (* x y) 33999) 13
    (<= 11001 (* x y) 36999) 14
    (<= 8001 (* x y) 39999) 12
    (<= 6001 (* x y) 42999) 15
    (<= 4001 (* x y) 46999) 14
    (<= 2001 (* x y) 49999) 13
    (<= 1001 (* x y) 52999) 12
    :else 2))

;; ==================== 窗口缓冲区 ====================

(def tile-sheet
  "图样表：全部图样按编号排成 16 列"
  (load-image "/ex04/pat-sample.bmp"))

(def ^BufferedImage buffer
  "窗口缓冲区：保存视口周围多出两列两行图样的一片画面"
  (BufferedImage. (* buffer-cols tile-size)
                  (* buffer-rows tile-size)
                  BufferedImage/TYPE_INT_RGB))

(def buffer-origin
  "缓冲区当前对应的世界起点，nil 表示还没铺过"
  (atom nil))

(defn- draw-tile
  "把指定编号的图样贴到画布的 (dx dy) 位置"
  [^Graphics2D g tile-no dx dy]
  (let [sx (* (bit-and tile-no 0x0F) tile-size)   ; 图样编号的低 4 位是列号
        sy (bit-and tile-no 0xF0)]                ; 图样编号的高 4 位就是纵坐标
    (.drawImage g tile-sheet dx dy (+ dx tile-size) (+ dy tile-size)
                sx sy (+ sx tile-size) (+ sy tile-size) nil)))

(defn- draw-world
  "从世界坐标 (map-x, map-y) 起，取整片缓冲区大小的图样铺到画布上
   世界坐标按 256 环绕，越过一边从对边接上"
  [^Graphics2D g map-x map-y]
  (doseq [row (range buffer-rows)
          col (range buffer-cols)]
    (let [x (bit-and (+ map-x col) 0xFF)
          y (bit-and (+ map-y row) 0xFF)
          tile-no (tile-no-at x y)]
      (draw-tile g tile-no (* col tile-size) (* row tile-size)))))

(defn- fill-buffer
  "把从 (map-x, map-y) 起的一整片图样铺进缓冲区"
  [map-x map-y]
  (let [g (.createGraphics buffer)]
    (draw-world g map-x map-y)
    (.dispose g)))

;; ==================== 游戏循环 ====================

(defn- update-offset
  "按当前方向挪动视口偏移，其余方向的分量保持不动"
  [{:keys [dir] :as state}]
  (case dir
    :left (update state :delta-x - scroll-step)
    :right (update state :delta-x + scroll-step)
    :up (update state :delta-y - scroll-step)
    :down (update state :delta-y + scroll-step)
    state))

(defn- update-pos
  "窗口换格：地图坐标沿当前方向挪一格，像素偏移量复位，方向换成此前排队的下一方向"
  [{:keys [dir next-dir] :as state}]
  (let [map-x (case dir
                :left (bit-and (dec (:map-x state)) 0xFF)
                :right (bit-and (inc (:map-x state)) 0xFF)
                (:map-x state))
        map-y (case dir
                :up (bit-and (dec (:map-y state)) 0xFF)
                :down (bit-and (inc (:map-y state)) 0xFF)
                (:map-y state))]
    (assoc state
           :map-x map-x
           :map-y map-y
           :delta-x tile-size
           :delta-y tile-size
           :dir next-dir
           :next-dir next-dir)))

(defn- update-state
  "每拍先挪动像素偏移，偏移到达 0 或上限时窗口换格"
  [state]
  (let [moved (update-offset state)
        {:keys [delta-x delta-y]} moved
        at-edge (or (= delta-x 0) (= delta-x scroll-limit)
                    (= delta-y 0) (= delta-y scroll-limit))]
    (if at-edge
      (update-pos moved)
      moved)))

(defn- on-key
  "方向键设定滚动方向，空格停止，其余按键保持原状态"
  [state ^KeyEvent e]
  (let [key-code (.getKeyCode e)
        next-dir (cond
                   (= key-code KeyEvent/VK_UP) :up
                   (= key-code KeyEvent/VK_DOWN) :down
                   (= key-code KeyEvent/VK_LEFT) :left
                   (= key-code KeyEvent/VK_RIGHT) :right
                   (= key-code KeyEvent/VK_SPACE) :stopped
                   :else nil)]
    (if (nil? next-dir)
      state
      (let [dir (if (= :stopped (:dir state)) next-dir (:dir state))]
        (assoc state :dir dir :next-dir next-dir)))))

(defn- render
  "窗口起点变化时重铺缓冲区，再把当前视口从缓冲区贴到窗口左上角"
  [^Graphics2D g {:keys [map-x map-y delta-x delta-y]}]
  (when-not (= [map-x map-y] @buffer-origin)
    (fill-buffer map-x map-y)
    (reset! buffer-origin [map-x map-y]))
  (.drawImage g buffer
              0 0 width height
              delta-x delta-y (+ delta-x width) (+ delta-y height)
              nil))

;; ==================== 运行入口 ====================

(defn -main
  [& _]
  (let [init {:map-x 109
              :map-y 114
              :delta-x tile-size
              :delta-y tile-size
              :dir :stopped
              :next-dir :stopped}]
    (form/launch {:title      "例 4：大型图像的四向卷动"
                  :background [width height Color/BLACK]
                  :interval   20
                  :init       init
                  :update     update-state
                  :render     render
                  :on-key     on-key})))
