(ns bigbang.canvas
  "绘图助手。约定（ARCHITECTURE.md 第 4 章）：
   - set-then-draw：每个助手自带样式、ctx 永远第一参数，画完不清理；
   - ctx.save()/restore() 只留给相机变换 / 离屏合成，不当样式管理器用。")

(defn make
  "创建指定尺寸的 canvas 元素（不挂载）。"
  [w h]
  (let [cnv (js/document.createElement "canvas")]
    (set! (.-width cnv) w)
    (set! (.-height cnv) h)
    cnv))

(defn clear!
  "solid 清屏：恢复干净底板（露出 canvas 的 CSS 背景）。"
  [ctx w h]
  (.clearRect ctx 0 0 w h))

(defn fade!
  "fade 清屏：半透明覆盖产生残影/拖尾（:clear-mode :fade）。"
  [ctx w h alpha]
  (set! (.-fillStyle ctx) (str "rgba(0,0,0," alpha ")"))
  (.fillRect ctx 0 0 w h))

(defn load-image
  "加载一张图片，返回 Promise<HTMLImageElement>。BMP 浏览器可直接解码。"
  [src]
  (js/Promise.
   (fn [resolve reject]
     (let [img (js/Image.)]
       (set! (.-onload img) #(resolve img))
       (set! (.-onerror img) #(reject (str "素材加载失败: " src)))
       (set! (.-src img) src)))))

(defn rect
  "矩形。opts: {:fill :stroke :line-width}。"
  ([ctx x y w h] (rect ctx x y w h {}))
  ([ctx x y w h {:keys [fill stroke line-width]}]
   (when fill (set! (.-fillStyle ctx) fill))
   (when stroke (set! (.-strokeStyle ctx) stroke))
   (when line-width (set! (.-lineWidth ctx) line-width))
   (when fill (.fillRect ctx x y w h))
   (when stroke (.strokeRect ctx x y w h))))

(defn text
  "文本。opts: {:font :fill :align :baseline}。"
  ([ctx s x y] (text ctx s x y {}))
  ([ctx s x y {:keys [font fill align baseline]}]
   (set! (.-font ctx) (or font "16px monospace"))
   (set! (.-fillStyle ctx) (or fill "#fff"))
   (when align (set! (.-textAlign ctx) align))
   (when baseline (set! (.-textBaseline ctx) baseline))
   (.fillText ctx s x y)))

(defn sprite
  "贴图。m 是 preload 注入的素材 map {:img :w :h}；给 w/h 则缩放绘制。"
  ([ctx {:keys [img w h]} x y]
   (if (and w h)
     (.drawImage ctx img x y w h)
     (.drawImage ctx img x y))))
