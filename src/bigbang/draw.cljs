(ns bigbang.draw
  "绘制助手：画到当前目标（bigbang.target/*surface*）（ARCHITECTURE.md 第 4 章）。
   set-then-draw 约定：助手自带样式，画完不清理（下一助手自己设）。
   将来数据化时，本 ns 是命令构造器 + render! 解释器的家（L2）。"
  (:require [bigbang.canvas :as canvas]
            [bigbang.target :as target]))

(defn- ctx []
  (canvas/ctx-of target/*surface*))

(defn rect
  "矩形，画到当前目标。opts: {:fill :stroke :line-width}。"
  ([x y w h] (rect x y w h {}))
  ([x y w h {:keys [fill stroke line-width]}]
   (let [ctx (ctx)]
     (when fill (set! (.-fillStyle ctx) fill))
     (when stroke (set! (.-strokeStyle ctx) stroke))
     (when line-width (set! (.-lineWidth ctx) line-width))
     (when fill (.fillRect ctx x y w h))
     (when stroke (.strokeRect ctx x y w h)))))

(defn text
  "文本，画到当前目标。opts: {:font :fill :align :baseline}。"
  ([s x y] (text s x y {}))
  ([s x y {:keys [font fill align baseline]}]
   (let [ctx (ctx)]
     (set! (.-font ctx) (or font "16px monospace"))
     (set! (.-fillStyle ctx) (or fill "#fff"))
     (when align (set! (.-textAlign ctx) align))
     (when baseline (set! (.-textBaseline ctx) baseline))
     (.fillText ctx s x y))))

(defn sprite
  "贴图，画到当前目标。src 可以是：
   - preload 素材 map {:img :w :h}（给 w/h 则缩放）
   - HTMLImageElement
   - 另一个 Surface（离屏盖章回主画布——把画布当图源）。"
  [src x y]
  (let [ctx (ctx)]
    (cond
      (instance? canvas/Surface src)
      (.drawImage ctx (canvas/element src) x y)

      (map? src)
      (let [{:keys [img w h]} src]
        (if (and w h)
          (.drawImage ctx img x y w h)
          (.drawImage ctx img x y)))

      :else
      (.drawImage ctx src x y))))
