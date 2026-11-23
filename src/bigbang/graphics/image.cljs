(ns bigbang.graphics.image
  "名词组合层：Image = 命令清单（IR）片段（透明数据），empty-scene 舞台 + place 叠加（ADR #22）。
   三层管线：名词（\"图是什么\"）→ 翻译成动词表（命令清单 IR）→ 翻译成绘制函数
   （interpreter/render! → ISurface）——本 ns 是管线的第一层纯函数编译器，
   产物就是 IR 向量，与动词直写同语言、可逐行混排。
   - 锚定约定：所有图元以外接框**左上角**为锚（对齐 canvas/Delphi 坐标习惯，
     有别于 2htdp 的中心对齐——ADR #22 记录）；
   - Image 不携带尺寸元数据（place 用显式坐标，无需边界推算）；
     需要中心对齐/尺寸感知的组合（overlay/beside）等例题逼出来再加；
   - [:draw f] 不可定位、不可变换，进不了名词层（叶子级旁路，与 raw-ctx 同规则）。")

;; ---- 图元（锚点 = 外接框左上角，产 IR 片段）----

(defn rect
  "图：矩形（w×h，锚在 (0,0)）。opts: {:fill :stroke :line-width}。"
  [w h opts]
  [[:rect 0 0 w h opts]])

(defn circle
  "图：圆（半径 r，外接框左上角锚在 (0,0)，即圆心在 (r,r)）。"
  [r opts]
  [[:circle r r r opts]])

(defn text
  "图：文本（锚在 (0,0)）。opts: {:font :fill :align :baseline}。"
  ([s] (text s {}))
  ([s opts]
   [[:text s 0 0 opts]]))

(defn draw-image
  "图：外部图像（锚在 (0,0)）——内容来自现成像素（区别于 rect 等程序生成）。
   命名对齐 HTML5 drawImage。参数 image：HTMLImageElement / ISurface /
   assets 条目 {:img …}。
   opts 可选：{:sx :sy :sw :sh} 源裁剪（取源图 (sx,sy) 起 sw×sh 一块——
   对应 drawImage 的九参形式；图样表场景，ADR #25）。"
  ([image] (draw-image image nil))
  ([image opts]
   [[:draw-image image 0 0 opts]]))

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
     [[:rect 0 0 w h {:fill fill}]])))

;; ---- 组合（关系写进函数名，产物仍是 IR 片段）----

(defn place
  "把 img 放到 (x,y)（外接框左上角对齐），垫在 under 之上（后画盖前画）。
   under 通常以 (img/empty-scene w h opts) 起底（可带底色），也可以是另一个组合产物。"
  [img x y under]
  (into (vec under)
        [[:translate x y img]]))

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
