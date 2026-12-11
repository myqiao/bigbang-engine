//// 落笔：把一帧的画面清单画到画布上
////
//// 图源的原样覆盖直接画上去，其余的笔画先画到草稿上再逐像素并进画面
//// 离屏位图按内容缓存：这一帧用到的留到下一帧，没用到的不留

import engine/assets.{type Images}
import engine/browser
import engine/draw
import engine/scene
import engine/paint
import gleam/int
import gleam/list
import gleam/option.{type Option, None, Some}
import gleam/result

/// 离屏位图的缓存：记着上一帧画好的位图
pub opaque type Cache {
  Cache(entries: List(#(draw.Source, browser.Bitmap)))
}

type Entries =
  List(#(draw.Source, browser.Bitmap))

// 画一帧的过程中传递的状态
type State {
  State(canvas: browser.Canvas, images: Images, kept: Entries, used: Entries)
}

/// 空缓存
pub fn new_cache() -> Cache {
  Cache([])
}

/// 画一帧：整幅铺上底色，按次序画每一笔
/// 返回值是留给下一帧的缓存
pub fn frame(
  canvas: browser.Canvas,
  size: draw.Size,
  background: draw.Colour,
  images: Images,
  cache: Cache,
  draws: scene.Scene,
) -> Cache {
  let draw.Size(width, height) = size
  browser.fill_rect(canvas, 0, 0, width, height, paint.css(background))
  let state =
    list.fold(draws, State(canvas, images, cache.entries, []), paint_step)
  Cache(state.used)
}

// ==================== 逐笔执行 ====================

// 清单里的一笔
fn paint_step(state: State, step: draw.Draw) -> State {
  case step {
    draw.Empty -> state
    draw.Copy(op, source, to, from) -> copy(state, op, source, to, from)
    draw.Stretch(source, to, from) -> stretch(state, source, to, from)
    draw.Recolour(source, to, from, key, colour) ->
      recolour(state, source, to, from, key, colour)
    draw.RecolourExcept(source, to, from, key, colour) ->
      recolour_except(state, source, to, from, key, colour)
    draw.Fill(area, fill, op) -> fill_area(state, area, fill, op)
    draw.Line(from, to, pen) -> line(state, from, to, pen)
    draw.Shape(outline, fill, pen) -> shape(state, outline, fill, pen)
    draw.Flood(seed, colour, style) -> flood(state, seed, colour, style)
    draw.Text(text, at, font_size, colour) ->
      write(state, text, at, font_size, colour)
  }
}

fn copy(
  state: State,
  op: draw.RasterOp,
  source: draw.Source,
  to: draw.Position,
  from: draw.Rect,
) -> State {
  let #(state, bitmap) = materialise(state, source)
  let draw.Rect(x, y, width, height) = from
  let draw.Position(dx, dy) = to
  case paint.direct(op) {
    True -> {
      browser.copy_rect(
        state.canvas,
        bitmap,
        x,
        y,
        width,
        height,
        dx,
        dy,
        width,
        height,
      )
      state
    }
    False ->
      blend(
        state,
        draw.rect(dx, dy, width, height),
        False,
        paint.merger(op),
        fn(draft) {
          browser.copy_rect(
            draft,
            bitmap,
            x,
            y,
            width,
            height,
            0,
            0,
            width,
            height,
          )
        },
      )
  }
}

fn stretch(
  state: State,
  source: draw.Source,
  to: draw.Rect,
  from: draw.Rect,
) -> State {
  let #(state, bitmap) = materialise(state, source)
  let draw.Rect(sx, sy, sw, sh) = from
  let draw.Rect(dx, dy, dw, dh) = to
  browser.copy_rect(state.canvas, bitmap, sx, sy, sw, sh, dx, dy, dw, dh)
  state
}

fn recolour(
  state: State,
  source: draw.Source,
  to: draw.Position,
  from: draw.Rect,
  key: draw.Colour,
  colour: draw.Colour,
) -> State {
  let #(state, bitmap) = materialise(state, source)
  let draw.Rect(x, y, width, height) = from
  let draw.Position(dx, dy) = to
  blend(
    state,
    draw.rect(dx, dy, width, height),
    False,
    paint.recolour(key, colour),
    fn(draft) {
      browser.copy_rect(draft, bitmap, x, y, width, height, 0, 0, width, height)
    },
  )
}

fn recolour_except(
  state: State,
  source: draw.Source,
  to: draw.Position,
  from: draw.Rect,
  key: draw.Colour,
  colour: draw.Colour,
) -> State {
  let #(state, bitmap) = materialise(state, source)
  let draw.Rect(x, y, width, height) = from
  let draw.Position(dx, dy) = to
  blend(
    state,
    draw.rect(dx, dy, width, height),
    False,
    paint.recolour_except(key, colour),
    fn(draft) {
      browser.copy_rect(draft, bitmap, x, y, width, height, 0, 0, width, height)
    },
  )
}

fn fill_area(
  state: State,
  area: draw.Rect,
  fill: draw.Paint,
  op: draw.RasterOp,
) -> State {
  let draw.Rect(x, y, width, height) = area
  case fill, paint.direct(op) {
    draw.Solid(colour), True -> {
      browser.fill_rect(state.canvas, x, y, width, height, paint.css(colour))
      state
    }
    draw.Solid(colour), False ->
      blend(state, area, False, paint.merger(op), fn(draft) {
        browser.fill_rect(draft, 0, 0, width, height, paint.css(colour))
      })
    draw.Pattern(source), _ -> {
      let #(state, bitmap) = materialise(state, source)
      blend(state, area, paint.direct(op), paint.merger(op), fn(draft) {
        browser.pattern_fill(draft, x, y, width, height, bitmap)
      })
    }
  }
}

fn line(
  state: State,
  from: draw.Position,
  to: draw.Position,
  pen: draw.Pen,
) -> State {
  let draw.Position(x1, y1) = from
  let draw.Position(x2, y2) = to
  let draw.Pen(colour, width, mode) = pen
  let pad = width / 2 + 2
  let left = int.min(x1, x2) - pad
  let top = int.min(y1, y2) - pad
  let area =
    draw.rect(
      left,
      top,
      int.absolute_value(x2 - x1) + 2 * pad,
      int.absolute_value(y2 - y1) + 2 * pad,
    )
  blend(state, area, False, paint.merger(mode), fn(draft) {
    browser.line(
      draft,
      x1 - left,
      y1 - top,
      x2 - left,
      y2 - top,
      paint.css(colour),
      int.max(1, width),
    )
  })
}

// 形状的填充和描边分两次并进画面：填充按原样覆盖，描边按画笔的合成模式
// 两次各自以草稿上的不透明度过半为界，叠在一起也不会在边缘混出中间色
fn shape(
  state: State,
  shape: draw.Shape,
  fill: Option(draw.Paint),
  pen: Option(draw.Pen),
) -> State {
  // 线宽为 0 表示没有描边
  let #(thickness, stroke) = case pen {
    Some(draw.Pen(colour, width, mode)) -> #(
      int.max(1, width),
      Some(Stroke(colour, paint.merger(mode))),
    )
    None -> #(0, None)
  }
  case bounds(shape, pen) {
    None -> state
    Some(area) -> {
      let draw.Rect(left, top, _, _) = area
      // 填充铺满整个形状，描边再压在上面
      let state = case fill {
        Some(draw.Solid(colour)) ->
          blend(state, area, False, paint.merger(draw.SrcCopy), fn(draft) {
            let _ = trace(draft, shape, left, top, 0)
            browser.path_fill(draft, paint.css(colour))
          })
        Some(draw.Pattern(source)) -> {
          let #(state, design) = materialise(state, source)
          blend(state, area, False, paint.merger(draw.SrcCopy), fn(draft) {
            let _ = trace(draft, shape, left, top, 0)
            browser.path_fill_pattern(draft, left, top, design)
          })
        }
        None -> state
      }
      case stroke {
        Some(Stroke(colour, combine)) ->
          blend(state, area, False, combine, fn(draft) {
            case trace(draft, shape, left, top, thickness) {
              True -> browser.path_close(draft)
              False -> Nil
            }
            browser.path_stroke(draft, paint.css(colour), thickness)
          })
        None -> state
      }
    }
  }
}

// 描边用的画笔参数
type Stroke {
  Stroke(colour: draw.Colour, combine: fn(Int, Int) -> Int)
}

// 边界模式填到边界色为止，表面模式只填与表面色相同的连通区域
fn flood(
  state: State,
  seed: draw.Position,
  colour: draw.Colour,
  style: draw.FloodStyle,
) -> State {
  let draw.Position(x, y) = seed
  let #(kind, reference) = case style {
    draw.Boundary(edge) -> #(0, edge)
    draw.Surface(tone) -> #(1, tone)
  }
  browser.flood_fill(
    state.canvas,
    x,
    y,
    paint.packed(colour),
    kind,
    paint.packed(reference),
  )
  state
}

fn write(
  state: State,
  text: String,
  at: draw.Position,
  font_size: Int,
  colour: draw.Colour,
) -> State {
  let draw.Position(x, y) = at
  browser.write_text(state.canvas, text, x, y, font_size, paint.css(colour))
  state
}

// 形状连同描边在画面上占住的矩形，没有顶点的形状没有范围
fn bounds(shape: draw.Shape, pen: Option(draw.Pen)) -> Option(draw.Rect) {
  let pad = case pen {
    Some(draw.Pen(_, width, _)) -> width / 2 + 2
    None -> 0
  }
  case shape {
    draw.Rectangle(draw.Rect(x, y, width, height)) ->
      Some(draw.rect(x - pad, y - pad, width + 2 * pad, height + 2 * pad))
    draw.Oval(draw.Rect(x, y, width, height)) ->
      Some(draw.rect(x - pad, y - pad, width + 2 * pad, height + 2 * pad))
    draw.Polygon(points) -> span(points, pad)
    draw.Polyline(points) -> span(points, pad)
  }
}

// 一组点连同四周 pad 像素的包围盒，没有点时没有范围
fn span(points: List(draw.Position), pad: Int) -> Option(draw.Rect) {
  case points {
    [] -> None
    [draw.Position(x0, y0), ..] -> {
      let left =
        points |> list.map(fn(point) { point.x }) |> list.fold(x0, int.min)
      let top =
        points |> list.map(fn(point) { point.y }) |> list.fold(y0, int.min)
      let right =
        points |> list.map(fn(point) { point.x }) |> list.fold(x0, int.max)
      let bottom =
        points |> list.map(fn(point) { point.y }) |> list.fold(y0, int.max)
      Some(draw.rect(
        left - pad,
        top - pad,
        right - left + 1 + 2 * pad,
        bottom - top + 1 + 2 * pad,
      ))
    }
  }
}

// 在草稿上描出形状的轮廓，返回轮廓是否还要首尾相连
// 线宽决定矩形和椭圆的轮廓向里收多少，描边整个落在外接矩形之内
fn trace(
  draft: browser.Canvas,
  shape: draw.Shape,
  left: Int,
  top: Int,
  thickness: Int,
) -> Bool {
  case shape {
    draw.Rectangle(draw.Rect(x, y, width, height)) -> {
      browser.rect_path(draft, x - left, y - top, width, height, thickness)
      False
    }
    draw.Oval(draw.Rect(x, y, width, height)) -> {
      browser.oval_path(draft, x - left, y - top, width, height, thickness)
      False
    }
    draw.Polygon(points) -> {
      path(draft, points, left, top, thickness)
      True
    }
    draw.Polyline(points) -> {
      path(draft, points, left, top, thickness)
      False
    }
  }
}

// 顶点依次连成路径，奇数线宽时顶点挪到像素中心上
fn path(
  draft: browser.Canvas,
  points: List(draw.Position),
  left: Int,
  top: Int,
  thickness: Int,
) -> Nil {
  browser.path_begin(draft)
  list.each(points, fn(point) {
    browser.path_point(draft, point.x - left, point.y - top, thickness)
  })
}

// ==================== 草稿与合并 ====================

// 把草稿上画好的一块并进画面
// area 是这块在画面上的位置，paint_draft 负责往草稿左上角画，combine 逐像素算出新颜色
// 画笔和形状一律走这条路：草稿上不透明度不到一半的像素当作没画，边缘是硬边
// 只有图源的原样覆盖才允许整块直接盖上去
fn blend(
  state: State,
  area: draw.Rect,
  direct: Bool,
  combine: fn(Int, Int) -> Int,
  paint_draft: fn(browser.Canvas) -> Nil,
) -> State {
  let draw.Rect(x, y, width, height) = area
  browser.scratch(width, height) |> paint_draft
  browser.merge(state.canvas, x, y, width, height, direct, combine)
  state
}

// ==================== 图源 ====================

// 把图源落实成一张位图
// 图片直接取，离屏位图先用这一帧已经画好的，其次用上一帧留下的，都没有才重画
fn materialise(state: State, source: draw.Source) -> #(State, browser.Bitmap) {
  case source {
    draw.Asset(name) -> #(state, assets.get(state.images, name))
    draw.Bitmap(size, steps) ->
      case lookup(source, state.used) {
        Ok(bitmap) -> #(state, bitmap)
        Error(_) ->
          case lookup(source, state.kept) {
            Ok(bitmap) -> #(keep(state, source, bitmap), bitmap)
            Error(_) -> rasterise(state, source, size, steps)
          }
      }
  }
}

// 按步骤画出一幅离屏位图，新位图先整幅涂黑
fn rasterise(
  state: State,
  source: draw.Source,
  size: draw.Size,
  steps: scene.Scene,
) -> #(State, browser.Bitmap) {
  let draw.Size(width, height) = size
  let canvas = browser.create_canvas(width, height)
  browser.fill_rect(canvas, 0, 0, width, height, paint.css(draw.black))
  let inner = State(canvas, state.images, state.kept, state.used)
  let inner = list.fold(steps, inner, paint_step)
  let bitmap = browser.as_bitmap(canvas)
  let used = [#(source, bitmap), ..inner.used]
  #(State(..state, used: used), bitmap)
}

// 把一幅位图记到这一帧用过的清单里
fn keep(state: State, source: draw.Source, bitmap: browser.Bitmap) -> State {
  State(..state, used: [#(source, bitmap), ..state.used])
}

fn lookup(
  source: draw.Source,
  entries: Entries,
) -> Result(browser.Bitmap, Nil) {
  entries
  |> list.find(fn(entry) { entry.0 == source })
  |> result.map(fn(entry) { entry.1 })
}
