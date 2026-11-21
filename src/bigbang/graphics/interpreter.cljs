(ns bigbang.graphics.interpreter
  "解释器：把命令画到画布对象上（绘图子系统唯一的副作用出口）。
   只依赖 ICanvas 接口，不认识任何具体实现——换后端 = 加一个画布实现。
   未知命令忽略（前向兼容，命令集随例题生长）。"
  (:require [bigbang.graphics.canvas :as canvas]))

(defn render!
  "把命令向量画到 canvas 上。返回 canvas（便于链式调用）。
   命令为 nil/空时不做任何事。"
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
