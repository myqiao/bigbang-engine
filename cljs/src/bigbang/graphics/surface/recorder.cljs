(ns bigbang.graphics.surface.recorder
  "记录器实现：把收到的每条绘制调用记成命令向量（ISurface 的测试实现）。

   用法：
     (def c (recorder 100 100))
     (interpreter/render! c cmds)
     (is (= [[:rect 0 0 1 1 {:fill \"#f60\"}]] (calls c)))  ; 调用序列可 == 断言
   mount!/unmount! no-op 且不污染记录；raw-ctx 恒为 nil（没有真 ctx）。"
  (:require [bigbang.graphics.surface :refer [ISurface]]))

(deftype RecorderSurface [w h ^:mutable calls]
  ISurface
  (mount!     [this _] this)
  (unmount!   [this] this)
  (element    [_] nil)
  (size       [_] [w h])
  (save!      [this] (set! calls (conj calls [:save])) this)
  (restore!   [this] (set! calls (conj calls [:restore])) this)
  (translate! [this dx dy] (set! calls (conj calls [:translate dx dy])) this)
  (clear!     [this] (set! calls (conj calls [:clear])) this)
  (fade!      [this alpha] (set! calls (conj calls [:fade alpha])) this)
  (rect!      [this x y w h opts] (set! calls (conj calls [:rect x y w h opts])) this)
  (circle!    [this cx cy r opts] (set! calls (conj calls [:circle cx cy r opts])) this)
  (text!      [this s x y opts] (set! calls (conj calls [:text s x y opts])) this)
  (draw-image!     [this src x y opts] (set! calls (conj calls (if opts [:draw-image src x y opts] [:draw-image src x y]))) this)
  (brush-copy!     [this src x y opts transparent-color]
    (set! calls (conj calls [:brush-copy src x y opts transparent-color]))
    this)
  (composite! [this mode] (set! calls (conj calls [:composite mode])) this)
  (raw-ctx    [_] nil))

(defn recorder
  "创建记录器画布。"
  [w h]
  (RecorderSurface. w h []))

(defn calls
  "记录到的调用序列（命令向量，可 == 断言）。"
  [^RecorderSurface c]
  (.-calls c))
