(ns bigbang.graphics.surface.bitmap
  "位图实现：真画布——浏览器 canvas 的封装（ISurface 的每帧渲染实现）。

   - mount!：appendChild 自己的 canvas 元素（可见）；unmount!：remove（位图保留）；
   - 所有绘制命令直接落到自己的 ctx——每帧渲染路径，性能最好；
   - raw-ctx：唯一提供原生 ctx 的实现——XOR、逐像素等特殊效果的逃生口；
   - 测试：依赖浏览器 DOM，node 跑不了——在浏览器里手工验收，
     解释器/词汇的逻辑测试用 svg/recorder 实现覆盖。"
  (:require [bigbang.graphics.surface :refer [ISurface element]]))

(defn- apply-style! [ctx {:keys [fill stroke line-width]}]
  (when fill (set! (.-fillStyle ctx) fill))
  (when stroke (set! (.-strokeStyle ctx) stroke))
  (when line-width (set! (.-lineWidth ctx) line-width)))

(defn- color-key-rgb
  "借临时 ctx 把任意 CSS 颜色解析成 [r g b]（浏览器原生解析，不写颜色解析器）。"
  [ctx color]
  (set! (.-fillStyle ctx) color)
  (.fillRect ctx 0 0 1 1)
  (let [px (.-data (.getImageData ctx 0 0 1 1))]
    [(aget px 0) (aget px 1) (aget px 2)]))

(defn- erase-color!
  "把 ImageData 中 RGB 恰等于 [r g b] 的像素 alpha 置 0（色键透明）。"
  [image-data [r g b]]
  (let [px (.-data image-data)]
    (dotimes [i (quot (.-length px) 4)]
      (let [j (* i 4)]
        (when (and (= (aget px j) r)
                   (= (aget px (+ j 1)) g)
                   (= (aget px (+ j 2)) b))
          (aset px (+ j 3) 0)))))
  image-data)

(deftype BitmapSurface [el ctx w h]
  ISurface
  (mount!     [this parent] (.appendChild parent el) this)
  (unmount!   [this] (.remove el) this)
  (element    [_] el)
  (size       [_] [w h])
  (save!      [this] (.save ctx) this)
  (restore!   [this] (.restore ctx) this)
  (translate! [this dx dy] (.translate ctx dx dy) this)
  (clear!     [this] (.clearRect ctx 0 0 w h) this)
  (fade!      [this alpha]
    (set! (.-fillStyle ctx) (str "rgba(0,0,0," alpha ")"))
    (.fillRect ctx 0 0 w h)
    this)
  (rect!      [this x y w h {:keys [fill stroke] :as opts}]
    (apply-style! ctx opts)
    (when fill (.fillRect ctx x y w h))
    (when stroke (.strokeRect ctx x y w h))
    this)
  (circle!    [this cx cy r {:keys [fill stroke] :as opts}]
    (apply-style! ctx opts)
    (.beginPath ctx)
    (.arc ctx cx cy r 0 (* 2 js/Math.PI))
    (when fill (.fill ctx))
    (when stroke (.stroke ctx))
    this)
  (text!      [this s x y {:keys [font fill align baseline]}]
    (set! (.-font ctx) (or font "16px monospace"))
    (set! (.-fillStyle ctx) (or fill "#fff"))
    ;; 每次显式设默认值——否则上一次 text! 的 align/baseline 会泄漏到后续命令
    (set! (.-textAlign ctx) (or align "start"))
    (set! (.-textBaseline ctx) (or baseline "alphabetic"))
    (.fillText ctx s x y)
    this)
  (draw-image!     [this src x y {:keys [sx sy sw sh dw dh] :as opts}]
    (let [img (if (satisfies? ISurface src) (element src) src)]
      (if opts
        (.drawImage ctx img sx sy sw sh x y (or dw sw) (or dh sh))  ; 源裁剪 + 可选缩放
        (.drawImage ctx img x y)))
    this)
  (brush-copy!     [this src x y {:keys [sx sy sw sh dw dh]} transparent-color]
    (when (and src (pos? (or sw 0)) (pos? (or sh 0)))
      (let [img (if (satisfies? ISurface src) (element src) src)
            tmp (js/document.createElement "canvas")]
        (set! (.-width tmp) sw)
        (set! (.-height tmp) sh)
        (let [tctx (.getContext tmp "2d")
              rgb  (color-key-rgb tctx transparent-color)]
          (.clearRect tctx 0 0 sw sh)                     ; 抹掉取色样点
          (.drawImage tctx img sx sy sw sh 0 0 sw sh)     ; 源矩形进离屏缓冲
          (let [data (.getImageData tctx 0 0 sw sh)]
            (.putImageData tctx (erase-color! data rgb) 0 0))
          (.drawImage ctx tmp 0 0 sw sh x y (or dw sw) (or dh sh)))))
    this)
  (composite! [this mode]
    (set! (.-globalCompositeOperation ctx) mode)
    this)
  (raw-ctx    [_] ctx))

(defn bitmap
  "创建位图画布对象（创建自己的 canvas 元素，未挂载——挂载用 mount!）。"
  [w h]
  (let [el (js/document.createElement "canvas")]
    (set! (.-width el) w)
    (set! (.-height el) h)
    (BitmapSurface. el (.getContext el "2d") w h)))
