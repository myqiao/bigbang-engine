(ns examples.ex01-icon
  "例 1：弹跳图标。
   32×32 的图标在居中的边框区域内每 tick 走 1px，碰边反弹。
   状态 = 纯 CLJS map；:draw! 数据/命令混用示范
   （静态底图走命令数据，动态图标直接用 Surface 方法）。"
  (:require [bigbang.core :as bb]
            [bigbang.graphics.command :as cmd]
            [bigbang.graphics.surface :as surface]))

(def frame       ; 640×480 画布里居中的 592×432 边框区域
  {:left 24 :top 24 :right 616 :bottom 456})

(def icon-size 32)

;; 静态部分：提取成命令常量（纯数据，零副作用，node 可测）
;; 每帧由解释器重放——不烘焙位图，成本与逐帧内联完全一样
(def bg-cmds
  [(cmd/rect (:left frame) (:top frame)
             (- (:right frame) (:left frame)) (- (:bottom frame) (:top frame))
             {:fill "#101018" :stroke "#4a9" :line-width 2})])

(defn- bounce
  "位置 pos 到达边界时给新方向，否则保持当前方向 cur。"
  [pos cur low high size]
  (cond
    (<= pos low) 1
    (>= (+ pos size) high) -1
    :else cur))

(defn- on-tick
  [{:keys [x y dx dy] :as s}]
  (let [dx (bounce x dx (:left frame) (:right frame) icon-size)
        dy (bounce y dy (:top frame) (:bottom frame) icon-size)]
    (assoc s :x (+ x dx) :y (+ y dy) :dx dx :dy dy)))

(defn- draw!
  "把世界画到主画布 c 上：数据式静态底图（bg-cmds 重放）+ 命令式动态图标"
  [s _assets c]
  (cmd/render! c bg-cmds)                              ; 数据式：静态底图（常量重放）
  (surface/rect! c (:x s) (:y s) icon-size icon-size {:fill "#f60"}))  ; 命令式：动态图标

(def example
  {:init      (fn [_rng] {:x 304 :y 224 :dx 1 :dy 1})  ; 从画布中心 (320,240) 出发
   :surface   [640 480]
   :tick-rate 20
   :on-tick   on-tick
   :draw!     draw!})

;; 独立页面入口：public/ex01.html 的 <div id="app">（shadow-cljs :init-fn 调用）
(defn main []
  (bb/start! example (js/document.getElementById "app")))
