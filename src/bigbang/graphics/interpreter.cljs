(ns bigbang.graphics.interpreter
  "命令解释器：把命令清单逐条落到 ISurface 上（\"怎么落\"的动词，全项目唯一落笔点）。
   词汇表在 command.cljs（纯数据构造器）；本 ns 只执行——
   - 一条命令可调多次接口方法（映射在解释器，见 ADR #10）
   - 递归处理嵌套（[:translate dx dy [子命令]]）
   - 未知命令忽略（前向兼容，词汇随例题生长）
   - [:draw f]：逃生口——临时直绘（ADR #21）"
  (:require [bigbang.graphics.surface :as surface]))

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
