(ns bigbang.graphics.image
  "名词组合层：Image = 命令清单（IR）片段（透明数据），组合 = 平移包装拼接（ADR #22）。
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

;; ---- 组合（关系写进函数名，产物仍是 IR 片段）----

(defn at
  "位于 (x,y) 的 img（外接框左上角对齐）——给一张图它自己的位置。
   图静位动：静态图在 def 里用 at 焊死位置，动态位置走 place 参数。"
  [x y img]
  [[:translate x y img]])

(def empty-image
  "空图：组合的单位元——什么都没有的图。
   罕用：有真实底图时 place 的 under 垫它；真的凭空画时 on-draw 直接返回
   at/图元片段即可。清屏由 :clear-mode 负责，底板不画任何东西。"
  [])

(defn place
  "把 img 叠到 under 这张图上，位置 (x,y) 相对整帧（外接框左上角对齐）。
   under 是一张真实存在的图（at/组合的产物）——每个 place 的宾语都真实；
   凭空画（无底图）不需要 place，直接 at。"
  [img x y under]
  (into (vec under)
        [[:translate x y img]]))
