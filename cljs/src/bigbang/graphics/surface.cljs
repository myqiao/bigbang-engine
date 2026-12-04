(ns bigbang.graphics.surface
  "L1 画布接口：ISurface —— 同一套绘制命令，任意实现执行（绘图子系统 L1）。

   画布对象 = 浏览器 canvas 的封装：持有自己的位图元素、专属 ctx 和尺寸
   （\"板与笔焊死\"的平台绑定被打包成可持有的值）。多实例独立位图，各画各的。

   用法三步：
     (def c (bitmap 640 480))                         ; 1. 创建（bitmap/svg/recorder 三选一，
                                                      ;    构造器在各自子模块）
     (surface/mount! c host-el)                       ; 2. 挂载（可选——不挂载 = 离屏缓冲）
     (surface/rect! c 0 0 100 100 {:fill \"#f60\"})   ; 3. 画（直接方法，或经解释器）

   三种实现（各自子模块，互相零依赖）：
   - surface/bitmap    真画布：可挂载、每帧渲染、raw-ctx 逃生口
   - surface/svg       命令 → <svg>：可挂载实时显示，svg-str 导出
   - surface/recorder  记录命令调用（测试断言，零渲染）

   解释器（bigbang.graphics.interpreter/render!）只依赖本接口——换后端 = 换实现。
   接口方法逐个讲解与示例：docs/graphics-surface.md")

(defprotocol ISurface
  "绘图目标接口：同一套绘制命令，任意实现执行。"

  (mount!
    [this parent]
    "挂载到 parent DOM 元素下（可见）。返回 this（可链式）。
     - bitmap：appendChild 自己的 canvas 元素；
     - svg：把当前快照注入 parent，之后每条命令实时刷新宿主；
     - recorder：no-op。
     换宿主重挂 = 自动移动（appendChild 语义）。")

  (unmount!
    [this]
    "从宿主撤下（不可见）。内容保留在对象里，可再 mount 继续。返回 this。
     - bitmap：元素从 DOM 移除（位图保留）；
     - svg：清空宿主注入、解除绑定（buf 保留）；
     - recorder：no-op。")

  (element
    [this]
    "背后的 DOM 元素——仅位图实现返回元素；svg/recorder 返回 nil。
     用途：手动挂载到任意位置、drawImage 盖章、toDataURL 导出像素。")

  (size
    [this]
    "画布逻辑尺寸 [w h]。")

  (save!
    [this]
    "压入绘制状态（作用域命令的边界，与 restore! 成对使用）。
     - bitmap：ctx.save()；
     - svg：no-op（无状态栈）；
     - recorder：记录 [:save]。")

  (restore!
    [this]
    "弹出绘制状态（回到 save! 时的状态）。
     - bitmap：ctx.restore()；
     - svg：闭合 translate!/composite! 打开的 <g>（无配对则 no-op）；
     - recorder：记录 [:restore]。")

  (translate!
    [this dx dy]
    "平移坐标系（影响后续绘制，直到 restore!）。
     - bitmap：ctx.translate；
     - svg：开 <g transform>（由 restore! 闭合）；
     - recorder：记录 [:translate dx dy]。")

  (clear!
    [this]
    "清空画布内容（画布还在原地，变空白）。返回 this。
     - bitmap：clearRect 全幅；
     - svg：重置缓冲（svg-str 变空壳）；
     - recorder：记录 [:clear]。")

  (fade!
    [this alpha]
    "残影清屏：以不透明度 alpha 的黑色覆盖（不清空，产生拖尾）。
     :clear-mode :fade 时引擎每帧调用。
     - bitmap：fillRect rgba(0,0,0,alpha)；
     - svg：no-op（非帧渲染后端）；
     - recorder：记录 [:fade alpha]。")

  (rect!
    [this x y w h opts]
    "矩形。opts: {:fill :stroke :line-width}——不给 fill 就不填色
     （svg 侧对齐该语义：fill=none）。")

  (circle!
    [this cx cy r opts]
    "圆（圆心 cx,cy + 半径 r）。opts 同 rect!。")

  (text!
    [this s x y opts]
    "文本（x,y 为文本起点）。opts: {:font :fill :align :baseline}。
     默认：fill 白、align \"start\"、baseline \"alphabetic\"（位图每次显式重置，
     避免上一条命令的状态泄漏；svg 侧以 text-anchor / dominant-baseline 近似对齐）。")

  (draw-image!
    [this src x y opts]
    "绘制图像到 (x,y)。src：HTMLImageElement / canvas 元素 / 另一个 ISurface
     （盖章：位图实现取其 element，svg 实现取快照/源地址）。
     opts 可为 nil，或 {:sx :sy :sw :sh :dw :dh}——从 src 的 (sx,sy) 取
     sw×sh 贴到 (x,y)，尺寸按 :dw/:dh 缩放（缺省 = 不缩放，例 2 的图样贴图）。")

  (composite!
    [this mode]
    "进入混合模式（canvas globalCompositeOperation 语义：multiply=位 AND 近似、
     lighter=位 OR 近似——配合二值 mask 手法精确等效，例 3）。
     注意 canvas 的 copy 运算符会连裁剪区外的像素一起擦掉，解释器的 copy-rect
     :copy 因此走 source-over。
     与 save!/restore! 配对使用（解释器保证）：位图设置 gCO；svg 仅对
     multiply/lighter 输出 <g style=\"mix-blend-mode…\">（其余模式如 xor
     无 CSS 对应值，开无 style 的 <g> 保证标签配对）——xor 等仅位图可用。")

  (brush-copy!
    [this src x y opts transparent-color]
    "色键拷贝：从 src 的 (sx,sy) 取 sw×sh，把 RGB 等于 transparent-color 的
     像素置透明后贴到 (x,y)，尺寸按 :dw/:dh 缩放（缺省不缩放）。
     只有位图后端有像素访问；svg 无色键能力，退化为普通 draw-image!。")

  (raw-ctx
    [this]
    "逃生口：原始 ctx。仅位图实现返回——XOR、逐像素等命令表达不了的效果
     直接 interop，用完自行恢复状态。svg/recorder 返回 nil。"))
