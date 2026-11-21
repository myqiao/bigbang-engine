(ns bigbang.graphics.canvas.recorder
  "记录器实现：把收到的每条绘制调用记成命令向量（测试断言用，零渲染）。
   同一命令语言喂给本实现 = 得到可 == 比较的调用序列。"
  (:require [bigbang.graphics.canvas :refer [ICanvas]]))

(deftype RecorderCanvas [w h ^:mutable calls]
  ICanvas
  (mount!     [this _] this)
  (unmount!   [this] this)
  (element    [_] nil)
  (size       [_] [w h])
  (save!      [this] (set! calls (conj calls [:save])) this)
  (restore!   [this] (set! calls (conj calls [:restore])) this)
  (translate! [this dx dy] (set! calls (conj calls [:translate dx dy])) this)
  (clear!     [this] (set! calls (conj calls [:clear])) this)
  (rect!      [this x y w h opts] (set! calls (conj calls [:rect x y w h opts])) this)
  (circle!    [this cx cy r opts] (set! calls (conj calls [:circle cx cy r opts])) this)
  (text!      [this s x y opts] (set! calls (conj calls [:text s x y opts])) this)
  (image!     [this src x y] (set! calls (conj calls [:image src x y])) this)
  (raw-ctx    [_] nil))

(defn recorder
  "创建记录器画布。"
  [w h]
  (RecorderCanvas. w h []))

(defn calls
  "记录到的调用序列（命令向量，可 == 断言）。"
  [^RecorderCanvas c]
  (.-calls c))
