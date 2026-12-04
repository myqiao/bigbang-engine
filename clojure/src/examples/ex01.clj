(ns examples.ex01
  (:require [common.form :as form]
            [common.images :refer [load-image scale-to]])
  (:import [java.awt Color Graphics2D]))

;; 例 1：图标弹跳，图标在背景区域内移动，碰到边界反向

;; 运行：clj -M -m examples.ex01

;; ==================== 常量 ====================

(def w
  "客户区宽度（像素）"
  640)

(def h
  "客户区高度（像素）"
  480)

(def margin
  "背景与客户区边缘的间距（像素）"
  24)

(def boundary
  "背景区域的像素坐标，也是图标的运动边界"
  {:left   margin
   :top    margin
   :right  (- w margin)
   :bottom (- h margin)})

(def icon-size
  "图标边长（像素）"
  32)

;; ==================== 图像资源 ====================

(def bg-img
  "背景图片，启动时拉伸到背景区域大小缓存"
  (scale-to (load-image "/ex01/image1.png")
            (- (:right boundary) (:left boundary))
            (- (:bottom boundary) (:top boundary))))

(def icon
  "图标图片，保持原始尺寸"
  (load-image "/ex01/image2.png"))

;; ==================== 游戏循环 ====================

(defn- bounce
  "计算单轴碰壁方向：触到边界返回反向，否则保持原方向"
  [position direction low high size]
  (cond
    (<= position low) 1
    (>= (+ position size) high) -1
    :else direction))

(defn- update-state
  "状态向量 [x y dx dy] 前进一步：碰壁反向，否则保持方向"
  [[x y dx dy]]
  (let [{:keys [left right top bottom]} boundary
        dx' (bounce x dx left right icon-size)
        dy' (bounce y dy top bottom icon-size)]
    [(+ x dx') (+ y dy') dx' dy']))

(defn- render
  "渲染当前画面：把背景图片贴到背景区域，再在当前位置画图标"
  [^Graphics2D g [x y]]
  (.drawImage g bg-img (:left boundary) (:top boundary) nil)
  (.drawImage g icon x y icon-size icon-size nil))

;; ==================== 运行入口 ====================

(defn -main
  [& _]
  (let [init [(- (/ w 2) (/ icon-size 2))   ; x：横向居中
              (- (/ h 2) (/ icon-size 2))   ; y：纵向居中
              1                             ; dx：每步向右走 1 像素
              1]]                           ; dy：每步向下走 1 像素
    (form/launch {:init       init
                  :title      "例 1：图标弹跳"
                  :background [w h Color/BLACK]
                  :interval   50
                  :update     update-state
                  :render     render})))
