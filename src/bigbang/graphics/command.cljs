(ns bigbang.graphics.command
  "命令语言：\"画什么\"的数据表达 + 它的解释器（绘图子系统 L2）。
   - 构造器（rect/circle/text/…）：纯函数，产出命令数据——\"画什么\"是一等值，
     可断言、可序列化、构建时与画布无关；
   - render!：唯一副作用出口——消费命令，调用画布对象（ISurface）执行。
   词汇表与解释器在同一命名空间：加一种命令只改这一处。
   未知命令被忽略（前向兼容，词汇随例题生长）。"
  (:require [bigbang.graphics.surface :as surface]))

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
   函数即指令：该条目不可断言/不可序列化（记录器只保序）；
   fn 只用 ISurface 方法则后端无关，抓 raw-ctx 则 bitmap-only（自担代价）。"
  [f]
  [:draw f])

;; ---- 解释器（命令 → 画布对象）----

(defn render!
  "把命令画到 surface 上（surface 为 ISurface 任意实现）。返回 surface（便于链式）。
   命令为 nil/空时不做任何事；未知命令忽略（前向兼容）。"
  [surface cmds]
  (doseq [c cmds]
    (case (first c)
      :rect      (let [[_ x y w h opts] c]
                   (surface/rect! surface x y w h opts))
      :circle    (let [[_ cx cy r opts] c]
                   (surface/circle! surface cx cy r opts))
      :text      (let [[_ s x y opts] c]
                   (surface/text! surface s x y opts))
      :image     (let [[_ src x y] c]
                   (when (nil? src)                     ; assets 忘声明/键名写错 → 精确报错
                     (throw (ex-info "image 命令的图源为 nil——检查 :assets 是否声明、键名是否正确" {})))
                   (surface/image! surface
                                   (if (map? src) (:img src) src)  ; assets 条目 {:img :w :h} 解包
                                   x y))
      :translate (let [[_ dx dy sub] c]
                   (surface/save! surface)
                   (surface/translate! surface dx dy)
                   (render! surface sub)          ; 递归：嵌套命令树
                   (surface/restore! surface))
      :draw      (let [[_ f] c]                   ; 逃生口：临时直绘（罕见）
                   (f surface))
      nil))
  surface)
