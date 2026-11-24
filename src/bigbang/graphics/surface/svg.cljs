(ns bigbang.graphics.surface.svg
  "SVG 实现：命令 → <svg>（ISurface 的导出/调试实现）。

   - mount!：把当前快照注入宿主元素，之后每条命令实时刷新宿主（画了就看得见）；
   - svg-str：完整 <svg> 字符串（含 width/height/viewBox）——导出、存文件、调试；
   - 无状态栈（save! no-op）、无像素访问（raw-ctx nil）——它不是渲染后端，
     是\"同一命令语言的矢量投影\"。
   对齐位图语义的细节：不给 fill 的矩形/圆 → fill=\"none\"（不填色）；
   文本转义 & < >；align/baseline 映射 text-anchor / dominant-baseline。
   注意：每条命令都会刷新宿主 innerHTML——别把它放进帧循环高频使用。"
  (:require 
            [bigbang.graphics.surface :refer [ISurface element size]]))

(defn- esc [s]
  (-> (str s)
      (.replace "&" "&amp;")
      (.replace "<" "&lt;")
      (.replace ">" "&gt;")))

(defn- wrap [w h buf]
  (str "<svg xmlns=\"http://www.w3.org/2000/svg\""
       " width=\"" w "\" height=\"" h "\""
       " viewBox=\"0 0 " w " " h "\">"
       buf "</svg>"))

(defn- refresh
  "已挂载时把当前快照注入宿主元素（实时显示）。"
  [^SvgSurface c]
  (when-let [p (.-parent c)]
    (set! (.-innerHTML p) (wrap (.-w c) (.-h c) (.-buf c)))))

(declare draw-image-body!)

(deftype SvgSurface [w h ^:mutable buf ^:mutable parent ^:mutable groups]
  ISurface
  (mount!     [this p]
    (set! parent p)
    (refresh this)
    this)
  (unmount!   [this]
    (when-let [p parent]
      (set! (.-innerHTML p) ""))   ; 撤下注入的快照（宿主即画布容器）
    (set! parent nil)
    this)

  (element    [_] nil)

  (size       [_] [w h])
  (save!      [this] this)          ; no-op（svg 无状态栈）
  (restore!   [this]
    ;; 只闭合 translate!/composite! 打开的 <g>——没有配对时 no-op，
    ;; 不会凭空多出一个 </g>（解释器的 save!/restore! 也走这里）
    (when (pos? groups)
      (set! buf (str buf "</g>"))
      (set! groups (dec groups))
      (refresh this))
    this)
  (translate! [this dx dy]
    (set! buf (str buf "<g transform=\"translate(" dx "," dy ")\">"))
    (set! groups (inc groups))
    this)
  (clear!     [this]
    (set! buf "")
    (set! groups 0)                 ; 缓冲重置，未闭合的组一并丢弃
    (refresh this)
    this)
  (fade!      [this _alpha] this)    ; no-op（svg 非帧渲染后端，无残影概念）
  (rect!      [this x y w h {:keys [fill stroke line-width]}]
    (set! buf (str buf "<rect x=\"" x "\" y=\"" y "\" width=\"" w "\" height=\"" h "\""
                   " fill=\"" (or fill "none") "\""
                   (when stroke (str " stroke=\"" stroke "\""))
                   (when line-width (str " stroke-width=\"" line-width "\""))
                   "/>"))
    (refresh this)
    this)
  (circle!    [this cx cy r {:keys [fill stroke line-width]}]
    (set! buf (str buf "<circle cx=\"" cx "\" cy=\"" cy "\" r=\"" r "\""
                   " fill=\"" (or fill "none") "\""
                   (when stroke (str " stroke=\"" stroke "\""))
                   (when line-width (str " stroke-width=\"" line-width "\""))
                   "/>"))
    (refresh this)
    this)
  (text!      [this s x y {:keys [font fill align baseline]}]
    (set! buf (str buf "<text x=\"" x "\" y=\"" y "\""
                   " fill=\"" (or fill "#fff") "\""   ; 与位图默认色一致
                   (when font (str " style=\"font: " font "\""))
                   (case align "center" " text-anchor=\"middle\""
                         "right" " text-anchor=\"end\"" "")
                   (case baseline "middle" " dominant-baseline=\"middle\""
                         "hanging" " dominant-baseline=\"hanging\"" "")
                   ">" (esc s) "</text>"))
    (refresh this)
    this)
  (draw-image!     [this src x y {:keys [sx sy sw sh dw dh] :as opts}]
    (draw-image-body! this src x y opts)
    this)
  (brush-copy!     [this src x y opts _transparent-color]
    ;; svg 无像素访问：色键无法投影，退化为普通贴图（接口 docstring 已声明）
    (draw-image-body! this src x y opts)
    this)
  (composite! [this mode]
    ;; blend 开标签——由下一个 restore! 的 </g> 闭合（解释器保证配对）。
    ;; 仅 canvas gCO 与 CSS blend 的明确对应才映射：lighter → plus-lighter、
    ;; multiply → multiply；xor 等无对应值的模式开无 style 的 <g>（保证标签配对）。
    (let [css (case mode "lighter" "plus-lighter" "multiply" "multiply" nil)]
      (set! buf (str buf
                     (if css
                       (str "<g style=\"mix-blend-mode:" css "\">")
                       "<g>")))
      (set! groups (inc groups))
      this))
  (raw-ctx    [_] nil))

(defn- draw-image-body!
  "draw-image! / brush-copy! 共用的贴图实现（brush-copy! 无色键能力，退化为普通贴图）。"
  [^SvgSurface c src x y {:keys [sx sy sw sh dw dh] :as opts}]
  (let [href (cond
               (satisfies? ISurface src) (when-let [el (element src)] (.toDataURL el))
               :else (.-src src))
        ;; 源尺寸：ISurface 取逻辑尺寸，HTMLImageElement 取自然尺寸
        [src-w src-h] (if (satisfies? ISurface src)
                        (size src)
                        [(.-naturalWidth src) (.-naturalHeight src)])
        target-w (or dw sw)
        target-h (or dh sh)]
    (when href
      (set! (.-buf c)
            (if opts
              ;; 源裁剪 + 缩放：嵌套 svg 用 viewBox 开窗，外层宽高 = 目标尺寸，
              ;; preserveAspectRatio=none 让源区拉伸铺满（不保持比例）
              (str (.-buf c)
                   "<svg x=\"" x "\" y=\"" y "\" width=\"" target-w "\" height=\"" target-h
                   "\" viewBox=\"" sx " " sy " " sw " " sh "\" preserveAspectRatio=\"none\">"
                   "<image href=\"" href "\" x=\"" (- sx) "\" y=\"" (- sy)
                   "\" width=\"" src-w "\" height=\"" src-h "\"/>"
                   "</svg>")
              (str (.-buf c) "<image href=\"" href "\" x=\"" x "\" y=\"" y "\"/>")))
      (refresh c))))

(defn svg
  "创建 SVG 画布对象（可 mount 实时显示；svg-str 取字符串产物）。"
  [w h]
  (SvgSurface. w h "" nil 0))

(defn svg-str
  "当前内容序列化成完整 <svg> 字符串。"
  [^SvgSurface c]
  (wrap (.-w c) (.-h c) (.-buf c)))
