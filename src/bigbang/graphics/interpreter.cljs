(ns bigbang.graphics.interpreter
  "命令解释器：把命令清单（IR）逐条落到 ISurface 上（\"怎么落\"的动词，全项目唯一落笔点）。
   IR 是多方消费的公共交接面（断言/回放/换后端/优化窗口/名词层产物），本 ns 只是最大的消费者。
   词汇规范：本 ns 的 case 表 = 可执行规范（权威）；ARCHITECTURE §5.1 = 人读版。
   命令为 [:关键词 参数 ...] 向量，由名词层（image.cljs）或动词直写产生——
   - 一条命令可调多次接口方法（映射在解释器，见 ADR #10）
   - 递归处理嵌套（[:translate dx dy [子清单]]）
   - 未知命令忽略（前向兼容，词汇随例题生长）+ 开发期警告兜底 typo（ADR #23）
   - [:composite mode 子清单]：混合模式作用域（multiply≈AND、lighter≈OR）
   - [:copy-rect target target-rect source source-rect mode]：
     先把目标图落到原点，再按位运算 mode 把 source 的源矩形合成到目标矩形
     （尺寸不同则拉伸）；target 为图值，source 为图源
   - [:brush-copy target target-rect source source-rect color]：
     同 copy-rect，但 source 中 RGB 等于 color 的像素置透明（色键）
   - [:draw f]：逃生口——临时直绘（ADR #21）"
  (:require [bigbang.graphics.surface :as surface]))

(defn- bit-operation
  "位运算模式 → canvas globalCompositeOperation：:and/:or 用 multiply/lighter
   近似（配合 mask 手法精确等效，例 3）；:copy 整体覆盖目标矩形。"
  [mode]
  (case mode
    :copy "copy"
    :and  "multiply"
    :or   "lighter"
    :xor  "xor"
    (throw (ex-info (str "copy-rect 未知位运算模式：" (pr-str mode)) {:mode mode}))))

(defn- copy-opts
  "源裁剪参数；两矩形尺寸不同才附上 :dw/:dh（拉伸适配目标矩形）。"
  [source-rect target-rect]
  (let [{sx :x sy :y sw :w sh :h} source-rect
        {tw :w th :h} target-rect]
    (cond-> {:sx sx :sy sy :sw sw :sh sh}
      (or (not= sw tw) (not= sh th)) (assoc :dw tw :dh th))))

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
      :copy-rect (let [[_ target target-rect source source-rect mode] c]
                   (when (nil? source)
                     (throw (ex-info "copy-rect 命令的图源为 nil——检查 :assets 是否声明、键名是否正确" {})))
                   (render! surface target)       ; 目标图先落地（原点对齐）
                   (surface/save! surface)
                   (surface/composite! surface (bit-operation mode))
                   (surface/draw-image! surface
                                        (if (map? source) (:img source) source)
                                        (:x target-rect) (:y target-rect)
                                        (copy-opts source-rect target-rect))
                   (surface/restore! surface))
      :brush-copy (let [[_ target target-rect source source-rect color] c]
                    (when (nil? source)
                      (throw (ex-info "brush-copy 命令的图源为 nil——检查 :assets 是否声明、键名是否正确" {})))
                    (render! surface target)
                    (surface/brush-copy! surface
                                         (if (map? source) (:img source) source)
                                         (:x target-rect) (:y target-rect)
                                         (copy-opts source-rect target-rect)
                                         color))
      :draw      (let [[_ f] c]                   ; 逃生口：临时直绘（罕见）
                   (f surface))
      ;; 未知命令：忽略（前向兼容）+ 警告兜底 typo（旧数据兼容靠忽略，代码 typo 靠警告可见）
      (js/console.warn "bigbang: 未知命令已忽略——" (pr-str c))))
  surface)
