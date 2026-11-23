(ns bigbang.graphics.interpreter
  "命令解释器：把命令清单（IR）逐条落到 ISurface 上（\"怎么落\"的动词，全项目唯一落笔点）。
   IR 是多方消费的公共交接面（断言/回放/换后端/优化窗口/名词层产物），本 ns 只是最大的消费者。
   词汇规范：本 ns 的 case 表 = 可执行规范（权威）；ARCHITECTURE §5.1 = 人读版。
   命令为 [:关键词 参数 ...] 向量，由名词层（image.cljs）或动词直写产生——
   - 一条命令可调多次接口方法（映射在解释器，见 ADR #10）
   - 递归处理嵌套（[:translate dx dy [子清单]]）
   - 未知命令忽略（前向兼容，词汇随例题生长）+ 开发期警告兜底 typo（ADR #23）
   - [:composite mode 子清单]：混合模式作用域（multiply≈AND、lighter≈OR）
   - [:draw f]：逃生口——临时直绘（ADR #21）"
  (:require [bigbang.graphics.surface :as surface]))

(defn render!
  "把命令画到 surface 上（surface 为 ISurface 任意实现）。返回 surface（便于链式）。
   命令为 nil/空时不做任何事；未知命令忽略 + 开发期警告。"
  [surface cmds]
  (doseq [c cmds]
    (case (first c)
      :rect      (let [[_ x y w h opts] c]
                   (surface/rect! surface x y w h opts))
      :circle    (let [[_ cx cy r opts] c]
                   (surface/circle! surface cx cy r opts))
      :text      (let [[_ s x y opts] c]
                   (surface/text! surface s x y opts))
      :draw-image (let [[_ src x y opts] c]
                   (when (nil? src)                     ; assets 忘声明/键名写错 → 精确报错
                     (throw (ex-info "draw-image 命令的图源为 nil——检查 :assets 是否声明、键名是否正确" {})))
                   (surface/draw-image! surface
                                   (if (map? src) (:img src) src)  ; assets 条目 {:img :w :h} 解包
                                   x y opts))
      :translate (let [[_ dx dy sub] c]
                   (surface/save! surface)
                   (surface/translate! surface dx dy)
                   (render! surface sub)          ; 递归：嵌套命令树
                   (surface/restore! surface))
      :composite (let [[_ mode sub] c]            ; 混合模式作用域（例 3 AND/OR 合成）
                   (surface/save! surface)
                   (surface/composite! surface mode)
                   (render! surface sub)          ; 递归：子清单在混合模式下渲染
                   (surface/restore! surface))
      :draw      (let [[_ f] c]                   ; 逃生口：临时直绘（罕见）
                   (f surface))
      ;; 未知命令：忽略（前向兼容）+ 警告兜底 typo（旧数据兼容靠忽略，代码 typo 靠警告可见）
      (js/console.warn "bigbang: 未知命令已忽略——" (pr-str c))))
  surface)
