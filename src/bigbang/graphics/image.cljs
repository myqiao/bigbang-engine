(ns bigbang.graphics.image
  "名词组合层：Image = 命令清单（IR）片段（透明数据），empty-scene 舞台 +
   place 叠加 + overlay 中心叠加（ADR #22/#26）。
   三层管线：名词（\"图是什么\"）→ 翻译成动词表（命令清单 IR）→ 翻译成绘制函数
   （interpreter/render! → ISurface）——本 ns 是管线的第一层纯函数编译器，
   产物就是 IR 向量，与动词直写同语言、可逐行混排。
   - 锚定约定：图元以外接框**左上角**为锚（对齐 canvas/Delphi 坐标习惯）；
     overlay 的对齐使用**中心**（2htdp 语义）；
   - 尺寸元数据：图元产物以向量 meta 携带 {:width :height}——meta 不参与
     结构相等（断言零影响），供尺寸感知组合（overlay）读取；
     text 无法静态推算尺寸，不携带（overlay 遇到即报错）；
     place/scene 产物是定位片段（不携带，不可再参与 overlay）；
   - [:draw f] 不可定位、不可变换，进不了名词层（叶子级旁路，与 raw-ctx 同规则）。"
  (:require [bigbang.graphics.surface :as surface]))

;; ---- 尺寸元数据 ----

(defn- sized
  "给 IR 片段附加尺寸元数据（meta 不参与结构相等，断言零影响）。"
  [width height cmds]
  (with-meta cmds {:width width :height height}))

(defn- require-dims
  "读取图的尺寸元数据，缺失即响亮失败（overlay 需要尺寸感知）。"
  [img]
  (let [m (meta img)]
    (or (and (:width m) (:height m) m)
        (throw (ex-info "overlay 需要尺寸已知的图——请用 rect/circle/draw-image/empty-scene 构造（text 无法静态推算尺寸）"
                        {:img img})))))

(defn- image-size
  "解析图源尺寸（像素）：assets 条目 / ISurface / HTMLImageElement。"
  [image]
  (cond
    (map? image) [(:w image) (:h image)]
    (satisfies? surface/ISurface image) (surface/size image)
    :else [(.-naturalWidth image) (.-naturalHeight image)]))

;; ---- 图元（锚点 = 外接框左上角，产 IR 片段 + 尺寸元数据）----

(defn rect
  "图：矩形（w×h，锚在 (0,0)）。opts: {:fill :stroke :line-width}。"
  [w h opts]
  (sized w h [[:rect 0 0 w h opts]]))

(defn circle
  "图：圆（半径 r，外接框左上角锚在 (0,0)，即圆心在 (r,r)）。"
  [r opts]
  (sized (* 2 r) (* 2 r) [[:circle r r r opts]]))

(defn text
  "图：文本（锚在 (0,0)）。opts: {:font :fill :align :baseline}。
   注意：无法静态推算尺寸，不携带尺寸元数据——不可用于 overlay。"
  ([s] (text s {}))
  ([s opts]
   [[:text s 0 0 opts]]))

(defn image
  "图：外部图像（锚在 (0,0)）——内容来自现成像素（区别于 rect 等程序生成）。
   img：HTMLImageElement / ISurface / assets 条目 {:img …}。
   crop 可选：{:x y w h}——取源图 (x,y) 处 w×h 一块（源裁剪；图样表场景，
   ADR #25）。构造为 IR 条目 [:draw-image … {:sx :sy :sw :sh}]——
   IR 是动词表，目标位 (x,y) 与源区 (sx,sy) 双参照系需 s 前缀区分。"
  ([img] (image img nil))
  ([img crop]
   (let [[w h] (image-size img)
         sx (:x crop)
         sy (:y crop)
         sw (:w crop)
         sh (:h crop)]
     (sized (or sw w) (or sh h)
            [[:draw-image img 0 0
              (when crop {:sx sx :sy sy :sw sw :sh sh})]]))))

;; ---- 舞台（组合的起点，2htdp empty-scene 同名同角色）----

(def backdrop
  "默认底色 = 默认背景色（与例题页画布 CSS 约定一致）。"
  "#000")

(defn empty-scene
  "舞台：w×h 的底板矩形——必画，默认底色 = backdrop（默认背景色），
   opts {:fill …} 可覆盖。图层往它上面放，place 的坐标都以整帧为参照。
   注意：底板每帧不透明重画——:fade 残影例题不适用（拖尾会被盖掉）。"
  ([w h] (empty-scene w h nil))
  ([w h opts]
   (let [{:keys [fill] :or {fill backdrop}} opts]
     (sized w h [[:rect 0 0 w h {:fill fill}]]))))

;; ---- 组合（关系写进函数名，产物仍是 IR 片段）----

(defn place
  "把 img 放到 (x,y)（外接框左上角对齐），垫在 under 之上（后画盖前画）。
   under 通常以 (img/empty-scene w h opts) 起底（可带底色），也可以是另一个组合产物。"
  [img x y under]
  (into (vec under)
        [[:translate x y img]]))

(defn overlay
  "把若干图**中心对齐**叠加（2htdp overlay 同名同语义）：
   第一个参数在最上层，后面的依次垫在下层；产物尺寸 = 各图包围盒的并集
   （宽取最大、高取最大），坐标系原点 = 并集包围盒左上角。
   要求每个参与图携带尺寸元数据（rect/circle/draw-image/empty-scene 构造的图）。
   产物携带并集尺寸——可与 place 组合、可继续参与 overlay。"
  [& imgs]
  (when (empty? imgs)
    (throw (ex-info "overlay 至少需要一个图" {})))
  (let [ms     (mapv require-dims imgs)
        width  (apply max (map :width ms))
        height (apply max (map :height ms))
        ;; 绘制顺序与参数序相反：第一个参数最后画（最上层）
        body   (map (fn [img {w :width h :height}]
                      [:translate (quot (- width w) 2)
                                  (quot (- height h) 2)
                                  img])
                    (reverse imgs)
                    (reverse ms))]
    (sized width height (into [] body))))

(defn overlay-xy
  "i1 叠加到 i2 之上构造新图（2htdp image 库 overlay/xy 的等价实现——
   Clojure 函数名不允许含 /，以短横线拼写）：
   两图起初左上角对齐，然后将 **i2** 向右移动 x 像素、向下移动 y 像素；
   i1 在顶层（i1 留在锚位不动，i2 被平移）。
   产物 = 两图并集包围盒（可向四个方向扩展），原点归一到包围盒左上角；
   产物携带尺寸元数据，可继续参与组合。
   官方等价式：与 (underlay-xy i2 (- x) (- y) i1) 相同。"
  [i1 x y i2]
  (let [m1    (require-dims i1)
        m2    (require-dims i2)
        min-x (min 0 x)
        min-y (min 0 y)
        max-x (max (:width m1) (+ x (:width m2)))
        max-y (max (:height m1) (+ y (:height m2)))]
    (sized (- max-x min-x) (- max-y min-y)
           ;; 绘制顺序：i2 先（底层，位于 (x,y)），i1 后（顶层，锚位原点）
           [[:translate (- x min-x) (- y min-y) i2]
            [:translate (- 0 min-x) (- 0 min-y) i1]])))

(defn underlay-xy
  "i1 垫到 i2 之下构造新图（2htdp image 库 underlay/xy 的等价实现）：
   overlay-xy 的反函数（z-order 反转）。按官方等价式实现——
   (underlay-xy i1 x y i2) = (overlay-xy i2 (- x) (- y) i1)。"
  [i1 x y i2]
  (overlay-xy i2 (- x) (- y) i1))

(defn underlay
  "i1 垫在 i2 之下（2htdp underlay = (overlay i2 i1)）：中心对齐，i1 在底层。"
  [i1 i2]
  (overlay i2 i1))

(defn composite
  "图：混合模式作用域包装的子图（mode：multiply≈位 AND、lighter≈位 OR——
   配合 mask 图精确等效，例 3 的软件 sprite）。执行时由解释器 save/composite/restore 配对。"
  [mode img]
  [[:composite mode img]])

(defn scene
  "舞台 w×h 上叠加一组定位图——游戏场景的标准名词书写。
   placed = [[img x y] …]，顺序 = z-order（后者在上）；底板 = empty-scene，
   fill 可指定（默认 #000，例 5 天蓝舞台）。
   例 2 的 tile 世界：placed 由地图数据循环生成（数据 → 图值）。"
  ([w h placed] (scene w h "#000" placed))
  ([w h fill placed]
   (into (empty-scene w h {:fill fill})
         (map (fn [[img x y]] [:translate x y img]) placed))))
