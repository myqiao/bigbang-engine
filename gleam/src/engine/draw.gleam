//// 绘制的词汇：位置、颜色、图源、一笔怎么画
////
//// 这里只定义值类型和一笔 Draw，不负责画面次序；画面由 scene 模块按次序拼起来
//// 例题用这些类型描述一笔画什么，真正落笔在 render 模块

import gleam/option.{type Option}

// ==================== 值类型 ====================

/// 点：横坐标、纵坐标
pub type Position {
  Position(x: Int, y: Int)
}

/// 长宽：宽、高
pub type Size {
  Size(w: Int, h: Int)
}

/// 矩形：横坐标、纵坐标、宽、高
pub type Rect {
  Rect(left: Int, top: Int, w: Int, h: Int)
}

/// 横坐标 x、纵坐标 y 的点
pub fn pos(x: Int, y: Int) -> Position {
  Position(x, y)
}

/// 宽 w、高 h 的长宽
pub fn size(w: Int, h: Int) -> Size {
  Size(w, h)
}

/// 左上角在 (left top)、宽 w、高 h 的矩形
pub fn rect(left: Int, top: Int, w: Int, h: Int) -> Rect {
  Rect(left, top, w, h)
}

// ==================== 换算 ====================

/// 矩形左上角的点
pub fn top_left(rect: Rect) -> Position {
  pos(rect.left, rect.top)
}

/// 序号为 index 的格子所在的矩形：每行 columns 个格子，格子边长 side，从左上角起按行数
pub fn cell(index: Int, columns: Int, side: Int) -> Rect {
  let x = index % columns * side
  let y = index / columns * side
  rect(x, y, side, side)
}

// ==================== 颜色 ====================

/// 颜色：红、绿、蓝三个分量，各取 0 至 255
pub type Colour {
  Rgb(r: Int, g: Int, b: Int)
}

// 16 种标准颜色，分深浅两组
// 深色的 8 种：红、绿、蓝三个分量各取 0 或 128

/// 黑色
pub const black = Rgb(0, 0, 0)

/// 栗色
pub const maroon = Rgb(128, 0, 0)

/// 绿色
pub const green = Rgb(0, 128, 0)

/// 橄榄色
pub const olive = Rgb(128, 128, 0)

/// 藏青色
pub const navy = Rgb(0, 0, 128)

/// 紫色
pub const purple = Rgb(128, 0, 128)

/// 蓝绿色
pub const teal = Rgb(0, 128, 128)

/// 灰色
pub const gray = Rgb(128, 128, 128)

// 浅色的 8 种：红、绿、蓝三个分量各取 0 或 255，银色是 192

/// 银色，也是窗体的底色
pub const silver = Rgb(192, 192, 192)

/// 红色
pub const red = Rgb(255, 0, 0)

/// 亮绿色
pub const lime = Rgb(0, 255, 0)

/// 黄色
pub const yellow = Rgb(255, 255, 0)

/// 蓝色
pub const blue = Rgb(0, 0, 255)

/// 紫红色
pub const fuchsia = Rgb(255, 0, 255)

/// 浅绿色
pub const aqua = Rgb(0, 255, 255)

/// 白色
pub const white = Rgb(255, 255, 255)

// 淡色的 7 种：在原色里掺入白色，整体更浅

/// 淡灰色
pub const lightgray = Rgb(211, 211, 211)

/// 淡紫色
pub const plum = Rgb(221, 160, 221)

/// 淡蓝色
pub const lightblue = Rgb(173, 216, 230)

/// 淡绿色
pub const lightgreen = Rgb(144, 238, 144)

/// 淡黄色
pub const lightyellow = Rgb(255, 255, 224)

/// 浅红色
pub const lightcoral = Rgb(240, 128, 128)

/// 淡青色
pub const lightcyan = Rgb(224, 255, 255)

// ==================== 图源 ====================

/// 图源：贴图时取像素的地方
pub type Source {
  /// 按登记的名字引用一张图片
  Asset(name: String)
  /// 离屏位图：按步骤画出内容后当作一张图使用，新位图是黑色的
  Bitmap(size: Size, steps: List(Draw))
}

// ==================== 合成模式 ====================

/// 合成模式：新画上的像素怎样与画面上原有的像素合并
/// 用到图案的几种模式下，图案按新画上的颜色计算
pub type RasterOp {
  /// 新像素直接覆盖
  SrcCopy
  /// 新像素与原像素按位与
  SrcAnd
  /// 新像素与原像素按位或
  SrcPaint
  /// 新像素与原像素按位异或
  SrcInvert
  /// 新像素与原像素取反后按位与
  SrcErase
  /// 新像素取反后覆盖
  NotSrcCopy
  /// 新像素与原像素按位或以后整体取反
  NotSrcErase
  /// 新像素取反后与原像素按位或
  MergePaint
  /// 原像素与图案按位与
  MergeCopy
  /// 图案直接覆盖
  PatCopy
  /// 图案、原像素、新像素取反三者按位或
  PatPaint
  /// 图案与原像素按位异或
  PatInvert
  /// 原像素取反
  DstInvert
  /// 全部涂黑
  Blackness
  /// 全部涂白
  Whiteness
}

// ==================== 笔 ====================

/// 填充内容
pub type Paint {
  /// 纯色
  Solid(colour: Colour)
  /// 图案：用一张小位图反复平铺
  Pattern(source: Source)
}

/// 画笔：颜色、线宽、合成模式，线宽 0 按 1 像素算
pub type Pen {
  Pen(colour: Colour, width: Int, mode: RasterOp)
}

/// 形状
pub type Shape {
  /// 矩形
  Rectangle(area: Rect)
  /// 椭圆，画在外接矩形里
  Oval(area: Rect)
  /// 多边形：各顶点依次相连后首尾闭合
  Polygon(points: List(Position))
  /// 折线：各顶点依次相连，首尾不闭合
  Polyline(points: List(Position))
}

/// 泛洪填充的边界
pub type FloodStyle {
  /// 填到出现这种颜色的像素为止
  Boundary(colour: Colour)
  /// 只填与这种颜色相同的连通区域
  Surface(colour: Colour)
}

// ==================== 一笔 ====================

/// 一笔：往画面上做的一笔
pub type Draw {
  /// 空笔：不画任何东西，用来占位
  Empty
  /// 取图源 source 上 from 那一块，按原尺寸贴到画布的 to 处
  /// 按合成模式与画面上已有的像素合并
  Copy(op: RasterOp, source: Source, to: Position, from: Rect)
  /// 取图源 source 上 from 那一块，缩放后贴满画布上的 to
  Stretch(source: Source, to: Rect, from: Rect)
  /// 贴图时把图源里的一种颜色换成另一种
  Recolour(
    source: Source,
    to: Position,
    from: Rect,
    key: Colour,
    colour: Colour,
  )
  /// 贴图时把图源里除 key 以外的颜色都换成 colour
  RecolourExcept(
    source: Source,
    to: Position,
    from: Rect,
    key: Colour,
    colour: Colour,
  )
  /// 把一块矩形涂成纯色或图案，按合成模式合并
  Fill(area: Rect, paint: Paint, op: RasterOp)
  /// 用画笔画一条线段
  Line(from: Position, to: Position, pen: Pen)
  /// 画一个形状，可以带填充，也可以只描边
  Shape(shape: Shape, fill: Option(Paint), pen: Option(Pen))
  /// 从一点开始向四周填充成一种颜色，填到哪儿为止由 FloodStyle 决定
  Flood(seed: Position, colour: Colour, style: FloodStyle)
  /// 写一行字，位置是字的左上角
  Text(text: String, at: Position, font_size: Int, colour: Colour)
}


