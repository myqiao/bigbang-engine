(ns examples.ex01-icon
  "例 1：弹跳图标。
   32×32 的图标在居中的边框区域内每 tick 走 1px，碰边反弹。
   状态 = 纯 CLJS map；绘制 = 名词派（书写纪律默认，ADR #23）——
   图是命名一次的值，on-draw 用 place 声明关系，产命令清单（IR）。"
  (:require [bigbang.core :as bb]
            [bigbang.graphics.image :as img]))

(def frame       ; 640×480 画布里居中的 592×432 边框区域
  {:left 24 :top 24 :right 616 :bottom 456})

(def icon-size 32)

(def panel (img/rect 592 432 {:fill "#101018" :stroke "#4a9" :line-width 2}))  ; 图 = 值，命名一次
(def icon  (img/rect icon-size icon-size {:fill "#f60"}))

(defn- bounce
  "位置 pos 到达边界时给新方向，否则保持当前方向 cur。"
  [pos cur low high size]
  (cond
    (<= pos low) 1
    (>= (+ pos size) high) -1
    :else cur))

(defn- on-tick
  [{:keys [x y dx dy] :as s}]
  (let [{:keys [left right top bottom]} frame
        dx (bounce x dx left right icon-size)
        dy (bounce y dy top bottom icon-size)]
    (assoc s :x (+ x dx) :y (+ y dy) :dx dx :dy dy)))

(defn- on-draw
  "名词派：这一帧 = 图标与面板在舞台上的组合（纯函数）。
   未声明 :assets → 形参只写 state（引擎恒传 assets={}，用不上就省略）"
  [{:keys [x y]}]
  (img/place icon x y
             (img/place panel 24 24
                        (img/empty-scene 640 480))))

;; :mount 不设 → 默认挂载点 <div id="bigbang-app">（个别页面 id 不同才配置）
(def example
  {:init      {:x 304 :y 224 :dx 1 :dy 1}   ; 纯数据形态（初值是常量）；随机初值才用 fn[rng]（例 7）
   :surface   [640 480]                     ; 引擎代建并挂载
   :tick-rate 20
   :on-tick   on-tick
   :on-draw   on-draw                       ; 名词派清单 → 引擎 render! 解释
   :background "#fff"})                     ; 页面底色（画布之外，与黑色舞台反差）

;; 独立页面入口：public/ex01.html 的 <div id="bigbang-app">（shadow-cljs :init-fn 调用）
(defn main []
  (bb/start! example))
