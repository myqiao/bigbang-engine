(ns bigbang.graphics.command
  "命令语言：\"画什么\"的数据表达——纯数据词汇表（绘图子系统 L2）。
   - 构造器（rect/circle/text/…）：纯函数，产出命令数据——\"画什么\"是一等值，
     可断言、可序列化、构建时与画布无关；
   - 本 ns 是纯数据侧：零依赖、不碰画布；执行侧在 interpreter.cljs
     （render! 解释器消费这里的产出）——词汇与执行分离。
   命令为向量：[:关键词 参数 ...]；未知命令被解释器忽略（前向兼容，词汇随例题生长）。")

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
  "命令：贴图。src：HTMLImageElement / surface / ISurface（画布当图源盖章）。"
  [src x y]
  [:image src x y])

(defn translate
  "作用域命令：坐标系平移后渲染子命令，再还原。"
  [dx dy cmds]
  [:translate dx dy cmds])

(defn draw
  "命令：临时直绘（逃生口，罕见）——把画布交给 fn[surface] 即时执行。
   本构造不绘制：动作封装进 [:draw f]（数据），解释器解释到它才执行——
   逃生口同样遵守\"先收集、后执行\"。
   函数即指令：该条目不可断言/不可序列化（记录器只保序）；
   fn 只用 ISurface 方法则后端无关，抓 raw-ctx 则 bitmap-only（自担代价）。"
  [f]
  [:draw f])
