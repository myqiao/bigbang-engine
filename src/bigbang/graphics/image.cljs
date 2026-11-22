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

(defn image
  "图：贴图（锚在 (0,0)）。src：HTMLImageElement / ISurface / assets 条目 {:img …}。"
  [src]
  [[:image src 0 0]])

;; ---- 舞台（组合的起点，2htdp empty-scene 同名同角色）----

(defn empty-scene
  "舞台：w×h 的底板——图层往它上面放，place 的坐标都以整帧为参照。
   它本身不画任何东西（清屏/底色归 :clear-mode 与画布 CSS），
   尺寸是作者的构图锚点（不进 IR，故绑定为 _w/_h）。"
  [_w _h]
  [])

;; ---- 组合（关系写进函数名，产物仍是 IR 片段）----

(defn place
  "把 img 放到 (x,y)（外接框左上角对齐），垫在 under 之上（后画盖前画）。
   under 通常以 (img/empty-scene w h) 起底，也可以是另一个组合产物。"
  [img x y under]
  (into (vec under)
        [[:translate x y img]]))
