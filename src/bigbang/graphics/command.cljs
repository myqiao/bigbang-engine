(ns bigbang.graphics.command
  "命令构造器：\"画什么\"的数据表达（纯数据，无副作用）。
   命令 = 向量，首元素为标签；词汇表随例题生长（未知命令被解释器忽略）。
   作用域命令（translate）携带子命令向量，形成嵌套树。
   命令的构建不需要画布——先有命令，后有解释。")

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
  "命令：贴图。src：HTMLImageElement / canvas / ICanvas（离屏盖章）。"
  [src x y]
  [:image src x y])

(defn translate
  "作用域命令：坐标系平移后渲染子命令，再还原。"
  [dx dy cmds]
  [:translate dx dy cmds])
