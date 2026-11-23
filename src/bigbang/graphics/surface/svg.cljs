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
            [bigbang.graphics.surface :refer [ISurface element]]))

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

(deftype SvgSurface [w h ^:mutable buf ^:mutable parent]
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
  (fade!      [this _alpha] this)    ; no-op（svg 非帧渲染后端，无残影概念）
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
  (draw-image!     [this src x y {:keys [sx sy sw sh] :as opts}]
    (let [href (cond
                 (satisfies? ISurface src) (when-let [el (element src)] (.toDataURL el))
                 :else (.-src src))]
      (when href
        (set! buf
              (if opts
                ;; 源裁剪：嵌套 svg 用 viewBox 开一个 (sx,sy,sw,sh) 的窗，
                ;; 内层 image 负偏移把源图拖回窗内——窗落在 (x,y)，尺寸 sw×sh
                (str buf
                     "<svg x=\"" x "\" y=\"" y "\" width=\"" sw "\" height=\"" sh
                     "\" viewBox=\"" sx " " sy " " sw " " sh "\">"
                     "<image href=\"" href "\" x=\"" (- sx) "\" y=\"" (- sy)
                     "\" width=\"" (.-naturalWidth src) "\" height=\"" (.-naturalHeight src) "\"/>"
                     "</svg>")
                (str buf "<image href=\"" href "\" x=\"" x "\" y=\"" y "\"/>")))
        (refresh this)))
    this)
  (composite! [this mode]
    ;; blend 开标签——由下一个 restore! 的 </g> 闭合（解释器保证配对）。
    ;; canvas gCO 名映射到 CSS blend：lighter → plus-lighter（位 OR 近似）
    (let [css (case mode "lighter" "plus-lighter" mode)]
      (set! buf (str buf "<g style=\"mix-blend-mode:" css "\">"))
      this))
  (raw-ctx    [_] nil))

(defn svg
  "创建 SVG 画布对象（可 mount 实时显示；svg-str 取字符串产物）。"
  [w h]
  (SvgSurface. w h "" nil))

(defn svg-str
  "当前内容序列化成完整 <svg> 字符串。"
  [^SvgSurface c]
  (wrap (.-w c) (.-h c) (.-buf c)))
