(ns bigbang.graphics.canvas.bitmap
  "位图实现：真画布——浏览器 canvas 的封装。
   可挂载（mount! appendChild 自己的元素）、每帧渲染；
   raw-ctx 提供原生 ctx 逃生口（XOR/逐像素等特殊效果用）。
   同一命令语言喂给本实现 = 落像素。"
  (:require [bigbang.graphics.canvas :refer [ICanvas element]]))

(defn- apply-style! [ctx {:keys [fill stroke line-width]}]
  (when fill (set! (.-fillStyle ctx) fill))
  (when stroke (set! (.-strokeStyle ctx) stroke))
  (when line-width (set! (.-lineWidth ctx) line-width)))

(deftype BitmapCanvas [el ctx w h]
  ICanvas
  (mount!     [this parent] (.appendChild parent el) this)
  (element    [this] el)
  (size       [this] [w h])
  (save!      [this] (.save ctx))
  (restore!   [this] (.restore ctx))
  (translate! [this dx dy] (.translate ctx dx dy))
  (clear!     [this] (.clearRect ctx 0 0 w h))
  (rect!      [this x y w h {:keys [fill stroke line-width] :as opts}]
    (apply-style! ctx opts)
    (when fill (.fillRect ctx x y w h))
    (when stroke (.strokeRect ctx x y w h)))
  (circle!    [this cx cy r {:keys [fill stroke line-width] :as opts}]
    (apply-style! ctx opts)
    (.beginPath ctx)
    (.arc ctx cx cy r 0 (* 2 js/Math.PI))
    (when fill (.fill ctx))
    (when stroke (.stroke ctx)))
  (text!      [this s x y {:keys [font fill align baseline]}]
    (set! (.-font ctx) (or font "16px monospace"))
    (set! (.-fillStyle ctx) (or fill "#fff"))
    (when align (set! (.-textAlign ctx) align))
    (when baseline (set! (.-textBaseline ctx) baseline))
    (.fillText ctx s x y))
  (image!     [this src x y]
    (.drawImage ctx (if (satisfies? ICanvas src) (element src) src) x y))
  (raw-ctx    [this] ctx))

(defn bitmap
  "创建位图画布对象（创建自己的 canvas 元素，未挂载——挂载用 mount!）。"
  [w h]
  (let [el (js/document.createElement "canvas")]
    (set! (.-width el) w)
    (set! (.-height el) h)
    (BitmapCanvas. el (.getContext el "2d") w h)))
