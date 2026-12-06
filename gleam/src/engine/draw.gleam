//// 画面词汇
////
//// 一帧画面 Scene 是按先后次序排好的一笔笔 Draw，引擎按次序依次画到画布上
//// 例题用管道一行画一笔：从 empty_scene 起步，每个绘制函数收下前面的画面，返回接上新的一笔的画面
//// 例题只用这个模块描述画面，不接触画布

import gleam/list
import gleam/option.{type Option, None, Some}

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

/// 图源：贴图时取像素的地方
pub type Source {
  /// 按登记的名字引用一张图片
  Asset(name: String)
  /// 离屏位图：按步骤画出内容后当作一张图使用，新位图是黑色的
  Bitmap(size: Size, steps: List(Draw))
}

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

/// 一笔：往画面上做的一步
pub type Draw {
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
  /// 把一块矩形涂成纯色或图案，按合成模式合并
  Fill(area: Rect, paint: Paint, op: RasterOp)
  /// 用画笔画一条线段
  Line(from: Position, to: Position, pen: Pen)
  /// 画一个形状，可以带填充，也可以只描边
  Shape(shape: Shape, fill: Option(Paint), pen: Option(Pen))
  /// 从一点开始向四周填充成一种颜色，填到哪儿为止由 FloodStyle 决定
  Flood(seed: Position, colour: Colour, style: FloodStyle)
  /// 写一行字，位置是字的左上角
  Text(text: String, at: Position, size: Int, colour: Colour)
}

// ==================== 画面 ====================

/// 画面：按先后次序排好的一笔笔绘制，后面的盖在前面的上面
pub type Scene =
  List(Draw)

/// 空场景：还没有任何绘制
pub fn empty_scene() -> Scene {
  []
}

/// 贴图，原样覆盖：取图源 source 上 from 那一块，贴到 to 处
pub fn copy(scene: Scene, source: Source, to: Position, from: Rect) -> Scene {
  list.append(scene, [Copy(SrcCopy, source, to, from)])
}

/// 贴图，取图源 source 上 from 那一块，贴到 to 处，按合成模式与画面上已有的像素合并
pub fn copy_with(
  scene: Scene,
  op: RasterOp,
  source: Source,
  to: Position,
  from: Rect,
) -> Scene {
  list.append(scene, [Copy(op, source, to, from)])
}

/// 取图源 source 上 from 那一块，缩放后贴满画布上的 to
pub fn stretch(scene: Scene, source: Source, to: Rect, from: Rect) -> Scene {
  list.append(scene, [Stretch(source, to, from)])
}

/// 贴图，取图源 source 上 from 那一块，贴到 to 处，把其中的 key 色换成 colour
pub fn recolour(
  scene: Scene,
  source: Source,
  to: Position,
  from: Rect,
  key: Colour,
  colour: Colour,
) -> Scene {
  list.append(scene, [Recolour(source, to, from, key, colour)])
}

/// 把一块矩形涂成纯色或图案，原样覆盖
pub fn fill(scene: Scene, area: Rect, paint: Paint) -> Scene {
  list.append(scene, [Fill(area, paint, SrcCopy)])
}

/// 把一块矩形涂成纯色或图案，按合成模式合并
pub fn fill_with(
  scene: Scene,
  area: Rect,
  paint: Paint,
  op: RasterOp,
) -> Scene {
  list.append(scene, [Fill(area, paint, op)])
}

/// 画一条线段
pub fn line(scene: Scene, from: Position, to: Position, pen: Pen) -> Scene {
  list.append(scene, [Line(from, to, pen)])
}

/// 画一个形状，可以带填充，也可以只描边
pub fn shape(
  scene: Scene,
  form: Shape,
  inside: Option(Paint),
  pen: Option(Pen),
) -> Scene {
  list.append(scene, [Shape(form, inside, pen)])
}

/// 泛洪填充
pub fn flood(
  scene: Scene,
  seed: Position,
  colour: Colour,
  style: FloodStyle,
) -> Scene {
  list.append(scene, [Flood(seed, colour, style)])
}

/// 写一行字，位置是字的左上角
pub fn text(
  scene: Scene,
  words: String,
  at: Position,
  size: Int,
  colour: Colour,
) -> Scene {
  list.append(scene, [Text(words, at, size, colour)])
}

/// 把后面的一段画面接到画面上
pub fn paste(scene: Scene, rest: Scene) -> Scene {
  list.append(scene, rest)
}

/// 对每一项各画一笔或几笔，按次序接成一段画面
pub fn each(items: List(a), draw_item: fn(a) -> Scene) -> Scene {
  list.flatten(list.map(items, draw_item))
}

/// 指定尺寸的空白位图：还没有任何绘制，整张是黑色的
pub fn empty_bitmap(size: Size) -> Source {
  Bitmap(size, empty_scene())
}

/// 造一张位图：交给 draw_on 的是一块空白的画面，在上面画完的内容就是这张位图
pub fn create_bitmap(size: Size, draw_on: fn(Scene) -> Scene) -> Source {
  Bitmap(size, draw_on(empty_scene()))
}

/// 矩形左上角的点
pub fn at(rect: Rect) -> Position {
  pos(rect.left, rect.top)
}

/// 序号为 index 的格子所在的矩形：每行 columns 个格子，格子边长 size，从左上角起按行数
pub fn cell(index: Int, columns: Int, size: Int) -> Rect {
  let x = index % columns * size
  let y = index / columns * size
  rect(x, y, size, size)
}

/// 按行列铺满一块区域：对第 x 列第 y 行的格子各画一笔，按行列次序接成一段画面
pub fn grid(columns: Int, rows: Int, draw_cell: fn(Int, Int) -> Draw) -> Scene {
  list.repeat(0, rows)
  |> list.index_map(fn(_, y) {
    list.repeat(0, columns)
    |> list.index_map(fn(_, x) { draw_cell(x, y) })
  })
  |> list.flatten
}

/// 画面里引用到的第一张不在登记表里的图片名，离屏位图里的步骤也算在内
pub fn unknown_asset(
  draws: Scene,
  known: fn(String) -> Bool,
) -> Option(String) {
  list.find_map(draws, fn(step) { unknown_in(step, known) })
  |> option.from_result
}

fn unknown_in(step: Draw, known: fn(String) -> Bool) -> Result(String, Nil) {
  case step {
    Copy(_, source, _, _) -> unknown_source(source, known)
    Stretch(source, _, _) -> unknown_source(source, known)
    Recolour(source, _, _, _, _) -> unknown_source(source, known)
    Fill(_, paint, _) -> unknown_paint(paint, known)
    Line(_, _, _) -> Error(Nil)
    Shape(_, fill, _) ->
      case fill {
        Some(paint) -> unknown_paint(paint, known)
        None -> Error(Nil)
      }
    Flood(_, _, _) -> Error(Nil)
    Text(_, _, _, _) -> Error(Nil)
  }
}

fn unknown_paint(
  paint: Paint,
  known: fn(String) -> Bool,
) -> Result(String, Nil) {
  case paint {
    Solid(_) -> Error(Nil)
    Pattern(source) -> unknown_source(source, known)
  }
}

fn unknown_source(
  source: Source,
  known: fn(String) -> Bool,
) -> Result(String, Nil) {
  case source {
    Asset(name) ->
      case known(name) {
        True -> Error(Nil)
        False -> Ok(name)
      }
    Bitmap(_, steps) ->
      list.find_map(steps, fn(step) { unknown_in(step, known) })
  }
}
