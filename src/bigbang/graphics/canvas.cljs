(ns bigbang.graphics.canvas
  "画布对象：浏览器 canvas 的封装（绘图子系统 L1）。
   每个画布对象持有自己的位图元素、专属 ctx 和尺寸——\"板与笔焊死\"的平台
   绑定被打包成可持有的对象；多实例独立位图，各画各的。
   三种实现：
   - bitmap   真画布：可挂载、每帧渲染
   - svg      命令 → <svg>：可挂载实时显示，svg-str 取字符串（导出/调试）
   - recorder 记录命令调用（测试断言，零渲染）
   解释器（bigbang.graphics.command/render!）只依赖 ICanvas 接口，
   不认识任何具体实现——换后端 = 加一个实现。
   本模块与游戏引擎零依赖。")

(defprotocol ICanvas
  "绘图目标接口：同一套绘制命令，任意实现执行。"
  (mount!    [this parent] "挂载：位图实现挂元素；svg 实现注入实时快照；recorder no-op。")
  (element   [this] "背后的 DOM 元素（仅位图实现返回非 nil）。")
  (size      [this] "画布尺寸 [w h]。")
  (save!     [this] "压入绘制状态（作用域命令的边界）。")
  (restore!  [this] "弹出绘制状态。")
  (translate! [this dx dy] "平移坐标系。")
  (clear!    [this] "清空画布。")
  (rect!     [this x y w h opts] "矩形。opts: {:fill :stroke :line-width}。")
  (circle!   [this cx cy r opts] "圆。opts: {:fill :stroke :line-width}。")
  (text!     [this s x y opts] "文本。opts: {:font :fill :align :baseline}。")
  (image!    [this src x y] "贴图：HTMLImageElement / canvas / 另一个 ICanvas（盖在自己身上）。")
  (raw-ctx   [this] "逃生口：原始 ctx（仅位图实现返回非 nil）。"))

(defn- apply-style! [ctx {:keys [fill stroke line-width]}]
  (when fill (set! (.-fillStyle ctx) fill))
  (when stroke (set! (.-strokeStyle ctx) stroke))
  (when line-width (set! (.-lineWidth ctx) line-width)))

;; ---- 位图实现：真画布，每帧渲染 ----

(deftype BitmapCanvas [element ctx w h]
  ICanvas
  (mount!     [this parent] (.appendChild parent element) this)
  (element    [this] element)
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
  "创建位图画布对象（创建自己的 canvas 元素，未挂载）。"
  [w h]
  (let [el (js/document.createElement "canvas")]
    (set! (.-width el) w)
    (set! (.-height el) h)
    (BitmapCanvas. el (.getContext el "2d") w h)))

;; ---- SVG 实现：命令 → <svg>（可挂载实时显示，svg-str 导出）----

(defn- esc [s]
  (-> (str s)
      (.replace "&" "&amp;")
      (.replace "<" "&lt;")
      (.replace ">" "&gt;")))

(defn- wrap [w h buf]
  (str "<svg xmlns=\"http://www.w3.org/2000/svg\" viewBox=\"0 0 " w " " h "\">"
       buf "</svg>"))

(defn- refresh
  "已挂载时把当前快照注入宿主元素（实时显示）。"
  [^SvgCanvas c]
  (when-let [p (.-parent c)]
    (set! (.-innerHTML p) (wrap (.-w c) (.-h c) (.-buf c)))))

(deftype SvgCanvas [w h ^:mutable buf ^:mutable parent]
  ICanvas
  (mount!     [this p]
    (set! parent p)
    (refresh this)
    this)
  (element    [this] nil)
  (size       [this] [w h])
  (save!      [this] this)          ; no-op（svg 无状态栈）
  (restore!   [this]
    (set! buf (str buf "</g>"))     ; 与 translate! 配对（闭合 <g>）
    (refresh this)
    this)
  (translate! [this dx dy]
    (set! buf (str buf "<g transform=\"translate(" dx "," dy ")\">"))
    this)
  (clear!     [this]
    (set! buf "")
    (refresh this)
    this)
  (rect!      [this x y w h {:keys [fill stroke]}]
    (set! buf (str buf "<rect x=\"" x "\" y=\"" y "\" width=\"" w "\" height=\"" h "\""
                    " fill=\"" (or fill "none") "\""
                    (when stroke (str " stroke=\"" stroke "\""))
                    "/>"))
    (refresh this)
    this)
  (circle!    [this cx cy r {:keys [fill stroke]}]
    (set! buf (str buf "<circle cx=\"" cx "\" cy=\"" cy "\" r=\"" r "\""
                    " fill=\"" (or fill "none") "\""
                    (when stroke (str " stroke=\"" stroke "\""))
                    "/>"))
    (refresh this)
    this)
  (text!      [this s x y {:keys [font fill align baseline]}]
    (set! buf (str buf "<text x=\"" x "\" y=\"" y "\""
                    " fill=\"" (or fill "#000") "\""
                    (when font (str " style=\"font: " font "\""))
                    (case align "center" " text-anchor=\"middle\""
                           "right" " text-anchor=\"end\"" "")
                    (case baseline "middle" " dominant-baseline=\"middle\""
                           "hanging" " dominant-baseline=\"hanging\"" "")
                    ">" (esc s) "</text>"))
    (refresh this)
    this)
  (image!     [this src x y]
    (let [href (cond
                 (satisfies? ICanvas src) (-> src element .toDataURL)
                 (.-src src) (.-src src))]
      (when href
        (set! buf (str buf "<image href=\"" href "\" x=\"" x "\" y=\"" y "\"/>"))
        (refresh this)))
    this)
  (raw-ctx    [this] nil))

(defn svg
  "创建 SVG 画布对象（可 mount 实时显示；svg-str 取字符串产物）。"
  [w h]
  (SvgCanvas. w h "" nil))

(defn svg-str
  "SvgCanvas 的产物：当前内容序列化成完整 <svg> 字符串。"
  [^SvgCanvas c]
  (wrap (.-w c) (.-h c) (.-buf c)))

;; ---- 记录器实现：测试断言用 ----

(deftype RecorderCanvas [w h ^:mutable calls]
  ICanvas
  (mount!     [this parent] this)
  (element    [this] nil)
  (size       [this] [w h])
  (save!      [this] (set! calls (conj calls [:save])) this)
  (restore!   [this] (set! calls (conj calls [:restore])) this)
  (translate! [this dx dy] (set! calls (conj calls [:translate dx dy])) this)
  (clear!     [this] (set! calls (conj calls [:clear])) this)
  (rect!      [this x y w h opts] (set! calls (conj calls [:rect x y w h opts])) this)
  (circle!    [this cx cy r opts] (set! calls (conj calls [:circle cx cy r opts])) this)
  (text!      [this s x y opts] (set! calls (conj calls [:text s x y opts])) this)
  (image!     [this src x y] (set! calls (conj calls [:image src x y])) this)
  (raw-ctx    [this] nil))

(defn recorder
  "创建记录器画布（把收到的每条绘制调用记成命令向量）。"
  [w h]
  (RecorderCanvas. w h []))

(defn calls
  "记录器收到的调用序列（命令向量）。"
  [^RecorderCanvas c]
  (.-calls c))
