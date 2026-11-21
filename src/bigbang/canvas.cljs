(ns bigbang.canvas
  "绘图助手。目标模型（ARCHITECTURE.md 第 4 章）：
   - 引擎持有\"当前绘制目标\" *surface*（动态变量），每帧绑定为主画布；
   - 所有助手隐式画到当前目标——例题代码不接触 ctx；
   - 第二个目标（离屏）：offscreen 显式创建，draw-to! 作用域切换
     （binding 自动恢复、异常安全），盖回主画布时把它当图源传给 sprite；
   - set-then-draw 约定不变：助手自带样式，画完不清理（下一助手自己设）。")

(def ^:dynamic *surface*
  "当前绘制目标（Surface）。引擎每帧绑定为当前例题的主画布；
   离屏绘制经 draw-to! 作用域切换。")

;; 一块可绘制区域：canvas 元素 + 它的 ctx + 尺寸。主画布与离屏同型。
(deftype Surface [element ctx w h])

(defn- s-element [^Surface s] (.-element s))
(defn- s-ctx     [^Surface s] (.-ctx s))
(defn- s-w       [^Surface s] (.-w s))
(defn- s-h       [^Surface s] (.-h s))

(defn surface!
  "创建 canvas 元素并包成 Surface。不挂载——主画布由引擎用 element 挂载，
   离屏永远不挂载。"
  [w h]
  (let [cnv (js/document.createElement "canvas")]
    (set! (.-width cnv) w)
    (set! (.-height cnv) h)
    (Surface. cnv (.getContext cnv "2d") w h)))

(def offscreen
  "创建离屏 Surface——语义别名：例题代码里读起来是\"临时画布\"。"
  surface!)

(defn element
  "Surface 背后的 canvas 元素（只有主画布需要挂载）。"
  [s]
  (s-element s))

(defn draw-to!
  "作用域内把绘制目标切到 surface：binding 自动恢复、异常安全。"
  [surface f]
  (binding [*surface* surface] (f)))

(defn load-image
  "加载一张图片，返回 Promise<HTMLImageElement>。BMP 浏览器可直接解码。"
  [src]
  (js/Promise.
   (fn [resolve reject]
     (let [img (js/Image.)]
       (set! (.-onload img) #(resolve img))
       (set! (.-onerror img) #(reject (str "素材加载失败: " src)))
       (set! (.-src img) src)))))

(defn clear
  "清屏当前目标：恢复干净底板（露出 canvas 的 CSS 背景）。"
  []
  (.clearRect (s-ctx *surface*) 0 0 (s-w *surface*) (s-h *surface*)))

(defn fade
  "fade 清屏当前目标：半透明覆盖产生残影/拖尾（:clear-mode :fade）。"
  [alpha]
  (let [ctx (s-ctx *surface*)]
    (set! (.-fillStyle ctx) (str "rgba(0,0,0," alpha ")"))
    (.fillRect ctx 0 0 (s-w *surface*) (s-h *surface*))))

(defn rect
  "矩形，画到当前目标。opts: {:fill :stroke :line-width}。"
  ([x y w h] (rect x y w h {}))
  ([x y w h {:keys [fill stroke line-width]}]
   (let [ctx (s-ctx *surface*)]
     (when fill (set! (.-fillStyle ctx) fill))
     (when stroke (set! (.-strokeStyle ctx) stroke))
     (when line-width (set! (.-lineWidth ctx) line-width))
     (when fill (.fillRect ctx x y w h))
     (when stroke (.strokeRect ctx x y w h)))))

(defn text
  "文本，画到当前目标。opts: {:font :fill :align :baseline}。"
  ([s x y] (text s x y {}))
  ([s x y {:keys [font fill align baseline]}]
   (let [ctx (s-ctx *surface*)]
     (set! (.-font ctx) (or font "16px monospace"))
     (set! (.-fillStyle ctx) (or fill "#fff"))
     (when align (set! (.-textAlign ctx) align))
     (when baseline (set! (.-textBaseline ctx) baseline))
     (.fillText ctx s x y))))

(defn sprite
  "把图源画到当前目标。src 可以是：
   - preload 素材 map {:img :w :h}（给 w/h 则缩放）
   - HTMLImageElement
   - 另一个 Surface（离屏盖章回主画布——把画布当图源）。"
  [src x y]
  (let [ctx (s-ctx *surface*)]
    (cond
      (instance? Surface src)
      (.drawImage ctx (s-element src) x y)

      (map? src)
      (let [{:keys [img w h]} src]
        (if (and w h)
          (.drawImage ctx img x y w h)
          (.drawImage ctx img x y)))

      :else
      (.drawImage ctx src x y))))
