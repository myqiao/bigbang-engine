(ns bigbang.graphics.interpreter
  "命令解释器：把命令清单（IR）逐条落到 ISurface 上（\"怎么落\"的动词，全项目唯一落笔点）。
   IR 是多方消费的公共交接面（断言/回放/换后端/优化窗口/名词层产物），本 ns 只是最大的消费者。
   词汇规范：本 ns 的 case 表 = 可执行规范（权威）；ARCHITECTURE §5.1 = 人读版。
   命令为 [:关键词 参数 ...] 向量，由名词层（image.cljs）或动词直写产生——
   - 一条命令可调多次接口方法（映射在解释器，见 ADR #10）
   - 嵌套（[:translate dx dy [子清单]]）用**显式任务栈**展开，不靠函数递归：
     图样/精灵按目标累积的命令树可达数百上千层，递归会爆浏览器调用栈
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
   近似（配合 mask 手法精确等效，例 3）；:xor 用 xor。
   :copy 走 source-over：canvas 的 copy 运算符会连矩形外的像素一起擦掉，
   源图不透明时 source-over 才是 CopyRect 想要的覆盖语义。"
  [mode]
  (case mode
    :copy "source-over"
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

(defn- image-source
  "assets 条目 {:img :w :h} → 原始图源；其余原样。"
  [src]
  (if (map? src) (:img src) src))

(defn render!
  "把命令画到 surface 上（surface 为 ISurface 任意实现）。返回 surface（便于链式）。
   命令为 nil/空时不做任何事；未知命令忽略 + 开发期警告。
   任务栈里的任务：[:cmds 清单] 展开、[:cmd 命令] 执行、[:restore] 收作用域，
   其余（save-translate / save-composite / draw-source / brush-source）是
   作用域命令拆出的中间步骤——后进先出保证与原递归顺序完全一致。"
  [surface cmds]
  (loop [tasks (list [:cmds cmds])]
    (if-let [task (first tasks)]
      (let [tasks (rest tasks)]
        (case (first task)
          :cmds
          (recur (into tasks (map (fn [c] [:cmd c]) (reverse (second task)))))

          :cmd
          (let [c (second task)]
            (case (first c)
              :rect      (let [[_ x y w h opts] c]
                           (surface/rect! surface x y w h opts)
                           (recur tasks))
              :circle    (let [[_ cx cy r opts] c]
                           (surface/circle! surface cx cy r opts)
                           (recur tasks))
              :text      (let [[_ s x y opts] c]
                           (surface/text! surface s x y opts)
                           (recur tasks))
              :draw-image (let [[_ src x y opts] c]
                            (when (nil? src)            ; assets 忘声明/键名写错 → 精确报错
                              (throw (ex-info "draw-image 命令的图源为 nil——检查 :assets 是否声明、键名是否正确" {})))
                            (surface/draw-image! surface (image-source src) x y opts)
                            (recur tasks))
              :translate (let [[_ dx dy sub] c]
                           (recur (list* [:save-translate dx dy] [:cmds sub] [:restore] tasks)))
              :composite (let [[_ mode sub] c]          ; 混合模式作用域（例 3 AND/OR 合成）
                           (recur (list* [:save-composite mode] [:cmds sub] [:restore] tasks)))
              :copy-rect (let [[_ target target-rect source source-rect mode] c]
                           (when (nil? source)
                             (throw (ex-info "copy-rect 命令的图源为 nil——检查 :assets 是否声明、键名是否正确" {})))
                           (recur (list* [:cmds target]       ; 目标图先落地（原点对齐）
                                         [:copy-scope target-rect mode]
                                         [:draw-source (image-source source)
                                          (:x target-rect) (:y target-rect)
                                          (copy-opts source-rect target-rect)]
                                         [:restore]
                                         tasks)))
              :brush-copy (let [[_ target target-rect source source-rect color] c]
                            (when (nil? source)
                              (throw (ex-info "brush-copy 命令的图源为 nil——检查 :assets 是否声明、键名是否正确" {})))
                            (recur (list* [:cmds target]
                                          [:brush-source (image-source source)
                                           (:x target-rect) (:y target-rect)
                                           (copy-opts source-rect target-rect) color]
                                          tasks)))
              :draw      (let [[_ f] c]                   ; 逃生口：临时直绘（罕见）
                           (f surface)
                           (recur tasks))
              ;; 未知命令：忽略（前向兼容）+ 警告兜底 typo（旧数据兼容靠忽略，代码 typo 靠警告可见）
              (do (js/console.warn "bigbang: 未知命令已忽略——" (pr-str c))
                  (recur tasks))))

          :save-translate (let [[_ dx dy] task]
                            (surface/save! surface)
                            (surface/translate! surface dx dy)
                            (recur tasks))
          :save-composite (let [[_ mode] task]
                            (surface/save! surface)
                            (surface/composite! surface mode)
                            (recur tasks))
          :copy-scope (let [[_ target-rect mode] task]
                        (surface/save! surface)
                        (surface/composite! surface (bit-operation mode))
                        (recur tasks))
          :draw-source (let [[_ src x y opts] task]
                         (surface/draw-image! surface src x y opts)
                         (recur tasks))
          :brush-source (let [[_ src x y opts color] task]
                          (surface/brush-copy! surface src x y opts color)
                          (recur tasks))
          :restore (do (surface/restore! surface)
                       (recur tasks))))
      surface)))
