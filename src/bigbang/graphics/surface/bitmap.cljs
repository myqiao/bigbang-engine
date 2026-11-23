(ns bigbang.graphics.surface.bitmap
  "位图实现：真画布——浏览器 canvas 的封装（ISurface 的每帧渲染实现）。

   - mount!：appendChild 自己的 canvas 元素（可见）；unmount!：remove（位图保留）；
   - 所有绘制命令直接落到自己的 ctx——每帧渲染路径，性能最好；
   - raw-ctx：唯一提供原生 ctx 的实现——XOR、逐像素等特殊效果的逃生口；
   - 测试：依赖浏览器 DOM，node 跑不了——由演示页 graphics.html 人工验收，
     解释器/词汇的逻辑测试用 svg/recorder 实现覆盖。"
  (:require [bigbang.graphics.surface :refer [ISurface element]]))

(defn- apply-style! [ctx {:keys [fill stroke line-width]}]
  (when fill (set! (.-fillStyle ctx) fill))
  (when stroke (set! (.-strokeStyle ctx) stroke))
  (when line-width (set! (.-lineWidth ctx) line-width)))

(deftype BitmapSurface [el ctx w h]
  ISurface
  (mount!     [this parent] (.appendChild parent el) this)
  (unmount!   [this] (.remove el) this)
  (element    [_] el)
  (size       [_] [w h])
  (save!      [_] (.save ctx))
  (restore!   [_] (.restore ctx))
  (translate! [_ dx dy] (.translate ctx dx dy))
  (clear!     [_] (.clearRect ctx 0 0 w h))
  (fade!      [_ alpha]
    (set! (.-fillStyle ctx) (str "rgba(0,0,0," alpha ")"))
    (.fillRect ctx 0 0 w h))
  (rect!      [_ x y w h {:keys [fill stroke] :as opts}]
    (apply-style! ctx opts)
    (when fill (.fillRect ctx x y w h))
    (when stroke (.strokeRect ctx x y w h)))
  (circle!    [_ cx cy r {:keys [fill stroke] :as opts}]
    (apply-style! ctx opts)
    (.beginPath ctx)
    (.arc ctx cx cy r 0 (* 2 js/Math.PI))
    (when fill (.fill ctx))
    (when stroke (.stroke ctx)))
  (text!      [_ s x y {:keys [font fill align baseline]}]
    (set! (.-font ctx) (or font "16px monospace"))
    (set! (.-fillStyle ctx) (or fill "#fff"))
    (when align (set! (.-textAlign ctx) align))
    (when baseline (set! (.-textBaseline ctx) baseline))
    (.fillText ctx s x y))
  (draw-image!     [_ src x y {:keys [sx sy sw sh] :as opts}]
    (let [img (if (satisfies? ISurface src) (element src) src)]
      (if opts
        (.drawImage ctx img sx sy sw sh x y sw sh)   ; 源裁剪（例 2 图样贴图）
        (.drawImage ctx img x y))))
  (composite! [_ mode]
    (set! (.-globalCompositeOperation ctx) mode))
  (raw-ctx    [_] ctx))

(defn bitmap
  "创建位图画布对象（创建自己的 canvas 元素，未挂载——挂载用 mount!）。"
  [w h]
  (let [el (js/document.createElement "canvas")]
    (set! (.-width el) w)
    (set! (.-height el) h)
    (BitmapSurface. el (.getContext el "2d") w h)))
