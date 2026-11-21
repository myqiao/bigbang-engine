(ns bigbang.graphics.canvas
  "L1 画布接口：ICanvas —— 同一套绘制命令，任意实现执行（绘图子系统）。
   解释器（bigbang.graphics.command/render!）只依赖本接口，
   不认识任何具体实现——加一种后端 = 加一个实现（子模块）。
   现有实现（各自独立，互相零依赖）：
   - canvas/bitmap    真画布：可挂载、每帧渲染、raw-ctx 逃生口
   - canvas/svg       命令 → <svg>：可挂载实时显示，svg-str 导出
   - canvas/recorder  记录命令调用（测试断言，零渲染）")

(defprotocol ICanvas
  "绘图目标接口：同一套绘制命令，任意实现执行。"
  (mount!     [this parent] "挂载：位图实现挂元素；svg 实现注入实时快照；recorder no-op。换宿主重挂 = 自动移动。")
  (unmount!   [this] "从宿主撤下（不可见），位图/内容保留在对象里，可再 mount。")
  (element    [this] "背后的 DOM 元素（仅位图实现返回非 nil）。")
  (size       [this] "画布尺寸 [w h]。")
  (save!      [this] "压入绘制状态（作用域命令的边界）。")
  (restore!   [this] "弹出绘制状态。")
  (translate! [this dx dy] "平移坐标系。")
  (clear!     [this] "清空画布。")
  (rect!      [this x y w h opts] "矩形。opts: {:fill :stroke :line-width}。")
  (circle!    [this cx cy r opts] "圆。opts: {:fill :stroke :line-width}。")
  (text!      [this s x y opts] "文本。opts: {:font :fill :align :baseline}。")
  (image!     [this src x y] "贴图：HTMLImageElement / canvas / 另一个 ICanvas。")
  (raw-ctx    [this] "逃生口：原始 ctx（仅位图实现返回非 nil）。"))
