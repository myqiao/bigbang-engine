(ns bigbang.graphics.command
  "命令语言：\"画什么\"的数据表达 + 它的解释器（绘图子系统 L2）。
   - 构造器（rect/circle/text/…）：纯函数，产出命令数据——\"画什么\"是一等值，
     可断言、可序列化、构建时与画布无关；
   - render!：唯一副作用出口——消费命令，调用画布对象（ICanvas）执行。
   词汇表与解释器在同一命名空间：加一种命令只改这一处。
   未知命令被忽略（前向兼容，词汇随例题生长）。"
  (:require [bigbang.graphics.canvas :as canvas]))

;; ---- 词汇表（命令构造器，纯函数）----

(defn rect
  "命令：矩形。opts: {:fill :stroke :line-width}。"
  ([x y w h] (rect x y w h {}))
  ([x y w h opts] [:rect x y w h opts]))

(defn circle
  "命令：圆。opts: {:fill :stroke :line-width}。"
  ([cx cy r] (circle cx cy r {}))
  ([cx cy r opts] [:circle cx cy r opts]))

(defn text
  "命令：文本。opts: {:font :fill :align :baseline}。"
  ([s x y] (text s x y {}))
  ([s x y opts] [:text s x y opts]))

(defn image
  "命令：贴图。src：HTMLImageElement / canvas / ICanvas（画布当图源盖章）。"
  [src x y]
  [:image src x y])

(defn translate
  "作用域命令：坐标系平移后渲染子命令，再还原。"
  [dx dy cmds]
  [:translate dx dy cmds])

;; ---- 解释器（命令 → 画布对象）----

(defn render!
  "把命令画到 canvas 上（canvas 为 ICanvas 任意实现）。返回 canvas（便于链式）。
   命令为 nil/空时不做任何事；未知命令忽略（前向兼容）。"
  [canvas cmds]
  (doseq [c cmds]
    (case (first c)
      :rect      (let [[_ x y w h opts] c]
                   (canvas/rect! canvas x y w h opts))
      :circle    (let [[_ cx cy r opts] c]
                   (canvas/circle! canvas cx cy r opts))
      :text      (let [[_ s x y opts] c]
                   (canvas/text! canvas s x y opts))
      :image     (let [[_ src x y] c]
                   (canvas/image! canvas src x y))
      :translate (let [[_ dx dy sub] c]
                   (canvas/save! canvas)
                   (canvas/translate! canvas dx dy)
                   (render! canvas sub)          ; 递归：嵌套命令树
                   (canvas/restore! canvas))
      nil))
  canvas)
