(ns examples.ex08-multi-scroll
  "例 8：多重滚动——虚拟视差分块循环滚动（ADR #1：无硬件层，靠速度差骗眼睛）。
   四个横向块，各以不同速度向右循环滚动（原书表 8-1）：
   Y 0-159 → 4px/拍（最远最快……原书表格如此）、160-259 → 2、260-339 → 1、
   340-431 → 不动（近景静止）。TITLE 字样固定。
   循环滚动 = 图案水平 wrap：偏移 off 处拆两段拼接（源裁剪 draw-image），
   滚动偏移 = tick × speed（纯派生，on-tick 只推 tick）。"
  (:require [bigbang.core :as bb]
            [bigbang.graphics.image :as img]))

;; ---- 常量（原书 SY1/SY2/SY3）----

(def stage-w 592)
(def stage-h 432)

(def bands
  "四块：Y 起点、块高、滚动速度（原书表 8-1）"
  [{:y 0   :h 160 :speed 4}
   {:y 160 :h 100 :speed 2}
   {:y 260 :h 80  :speed 1}
   {:y 340 :h 92  :speed 0}])

;; ---- 循环滚动（水平 wrap 双段拼接）----

(defn- band-cmds
  "一块 → 命令：图案横条 (0,y,592,h) 以水平偏移 off 循环拼接。
   off=0 单条整贴；off>0 拆两段（视口 [0,592-off) ← 图案 [off,592)，其余 ← [0,off)）。"
  [tick pat {:keys [y h speed]}]
  (let [off (mod (* tick speed) stage-w)]
    (if (zero? off)
      [[:draw-image pat 0 y {:sx 0 :sy y :sw stage-w :sh h}]]
      [[:draw-image pat 0 y {:sx off :sy y :sw (- stage-w off) :sh h}]
       [:draw-image pat (- stage-w off) y {:sx 0 :sy y :sw off :sh h}]])))

(defn- on-tick
  [{:keys [tick] :or {tick 0} :as s}]
  (assoc s :tick (inc tick)))

(defn- on-draw
  "四块循环滚动 + TITLE 字样（双参形态——用素材）。"
  [{:keys [tick] :or {tick 0}} assets]
  (let [pat (:back assets)]
    (into (into (img/empty-scene stage-w stage-h {:fill "#87ceeb"})
                (mapcat (fn [b] (band-cmds tick pat b)) bands))
          (img/place (img/text "TITLE" {:font "48px monospace" :fill "#fff" :align "center"})
                     296 216 []))))

(def example
  {:init      {:tick 0}
   :surface   [640 480 "#000" "#fff"]
   :tick-rate 20
   :assets    {:back "assets/Back_Sample.bmp"}
   :on-tick   on-tick
   :on-draw   on-draw})

(defn main []
  (bb/start! example))
