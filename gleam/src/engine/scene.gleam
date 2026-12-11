//// 画面：按先后次序排好的一笔笔绘制
////
//// 这里的函数都只往画面里追加一笔或接上一段，不碰画布；真正落笔在 render 模块
//// 例题用管道一行画一笔：从 empty 起步，每个函数收下前面的画面，返回接上新的一笔的画面

import engine/draw.{
  type Colour, type Draw, type FloodStyle, type Paint, type Pen, type Position,
  type RasterOp, type Rect, type Shape, type Size, type Source, Asset, Bitmap,
  Copy, Empty, Fill, Flood, Line, Oval, Pattern, Polygon, Polyline, Recolour, RecolourExcept, Rectangle, Shape as ShapeOp, Solid,
  SrcCopy,
  Stretch, Text, pos, rect, size,
}
import gleam/list
import gleam/option.{type Option, None, Some, from_result}

/// 画面：按先后次序排好的一笔笔绘制，后面的盖在前面的上面
pub type Scene =
  List(Draw)

/// 空画面：还没有任何绘制
pub fn empty() -> Scene {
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

/// 贴图，取图源 source 上 from 那一块，贴到 to 处，把除 key 以外的颜色换成 colour
pub fn recolour_except(
  scene: Scene,
  source: Source,
  to: Position,
  from: Rect,
  key: Colour,
  colour: Colour,
) -> Scene {
  list.append(scene, [RecolourExcept(source, to, from, key, colour)])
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
  list.append(scene, [ShapeOp(form, inside, pen)])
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
  font_size: Int,
  colour: Colour,
) -> Scene {
  list.append(scene, [Text(words, at, font_size, colour)])
}

/// 把后面的一段画面接到画面上
pub fn paste(scene: Scene, rest: Scene) -> Scene {
  list.append(scene, rest)
}

/// 把整段画面平移：每笔的目标位置和图形都加上 offset，取图区域不变
pub fn shift(scene: Scene, offset: Position) -> Scene {
  list.map(scene, fn(step) { shift_draw(step, offset) })
}

fn shift_draw(step: Draw, offset: Position) -> Draw {
  case step {
    Empty -> Empty
    Copy(op, source, to, from) ->
      Copy(op, source, shift_position(to, offset), from)
    Stretch(source, to, from) ->
      Stretch(source, shift_rect(to, offset), from)
    Recolour(source, to, from, key, colour) ->
      Recolour(source, shift_position(to, offset), from, key, colour)
    RecolourExcept(source, to, from, key, colour) ->
      RecolourExcept(source, shift_position(to, offset), from, key, colour)
    Fill(area, paint, op) -> Fill(shift_rect(area, offset), paint, op)
    Line(from, to, pen) ->
      Line(shift_position(from, offset), shift_position(to, offset), pen)
    ShapeOp(form, fill, pen) -> ShapeOp(shift_shape(form, offset), fill, pen)
    Flood(seed, colour, style) ->
      Flood(shift_position(seed, offset), colour, style)
    Text(words, at, font_size, colour) ->
      Text(words, shift_position(at, offset), font_size, colour)
  }
}

fn shift_position(point: Position, offset: Position) -> Position {
  pos(point.x + offset.x, point.y + offset.y)
}

fn shift_rect(area: Rect, offset: Position) -> Rect {
  rect(area.left + offset.x, area.top + offset.y, area.w, area.h)
}

fn shift_shape(form: Shape, offset: Position) -> Shape {
  case form {
    Rectangle(area) -> Rectangle(shift_rect(area, offset))
    Oval(area) -> Oval(shift_rect(area, offset))
    Polygon(points) ->
      Polygon(list.map(points, fn(point) { shift_position(point, offset) }))
    Polyline(points) ->
      Polyline(list.map(points, fn(point) { shift_position(point, offset) }))
  }
}

/// 对每一项各画一笔或几笔，按次序接成一段画面
pub fn each(items: List(a), draw_item: fn(a) -> Scene) -> Scene {
  list.flatten(list.map(items, draw_item))
}

/// 离屏位图：steps 画在这块空白画布上，之后可当图源用
pub fn bitmap(area: Size, steps: Scene) -> Source {
  Bitmap(area, steps)
}

/// 从 source 的 from 那一块取出一张新图：新图是与 from 等大的离屏位图，这一块原样贴在左上角
pub fn crop(source: Source, from: Rect) -> Source {
  bitmap(size(from.w, from.h), [Copy(SrcCopy, source, pos(0, 0), from)])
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
  |> from_result
}

fn unknown_in(step: Draw, known: fn(String) -> Bool) -> Result(String, Nil) {
  case step {
    Empty -> Error(Nil)
    Copy(_, source, _, _) -> unknown_source(source, known)
    Stretch(source, _, _) -> unknown_source(source, known)
    Recolour(source, _, _, _, _) -> unknown_source(source, known)
    RecolourExcept(source, _, _, _, _) -> unknown_source(source, known)
    Fill(_, paint, _) -> unknown_paint(paint, known)
    Line(_, _, _) -> Error(Nil)
    ShapeOp(_, fill, _) ->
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
