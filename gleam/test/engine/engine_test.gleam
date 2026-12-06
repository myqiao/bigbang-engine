//// 引擎测试：固定步长换算、合成规则、词汇表里的辅助函数

import engine
import engine/draw
import engine/paint
import gleam/list
import gleam/option.{None, Some}

// 不足一拍时不走，时间全部留作余数
pub fn steps_short_test() {
  assert engine.steps(0, 10, 20) == #(0, 10)
}

// 累计 45 毫秒走两拍，余 5 毫秒
pub fn steps_two_test() {
  assert engine.steps(0, 45, 20) == #(2, 5)
}

// 上一帧的余数带到这一帧一起算
pub fn steps_carry_test() {
  assert engine.steps(10, 15, 20) == #(1, 5)
}

// 间隔是 0 时永远不走拍
pub fn steps_no_interval_test() {
  assert engine.steps(3, 100, 0) == #(0, 0)
}

// 画面原色是 0x0F0F0F，新画上的颜色是 0xFF00FF，逐个验证 15 种合成模式
pub fn combine_test() {
  let target = 0x0f0f0f
  let source = 0xff00ff
  assert paint.combine(draw.SrcCopy, target, source) == 0xff00ff
  assert paint.combine(draw.SrcAnd, target, source) == 0x0f000f
  assert paint.combine(draw.SrcPaint, target, source) == 0xff0fff
  assert paint.combine(draw.SrcInvert, target, source) == 0xf00ff0
  assert paint.combine(draw.SrcErase, target, source) == 0xf000f0
  assert paint.combine(draw.NotSrcCopy, target, source) == 0x00ff00
  assert paint.combine(draw.NotSrcErase, target, source) == 0x00f000
  assert paint.combine(draw.MergePaint, target, source) == 0x0fff0f
  assert paint.combine(draw.MergeCopy, target, source) == 0x0f000f
  assert paint.combine(draw.PatCopy, target, source) == 0xff00ff
  assert paint.combine(draw.PatPaint, target, source) == 0xffffff
  assert paint.combine(draw.PatInvert, target, source) == 0xf00ff0
  assert paint.combine(draw.DstInvert, target, source) == 0xf0f0f0
  assert paint.combine(draw.Blackness, target, source) == 0
  assert paint.combine(draw.Whiteness, target, source) == 0xffffff
}

// 换色只动等于 key 的像素
pub fn recolour_test() {
  let swap = paint.recolour(draw.white, draw.black)
  assert swap(0x123456, 0xffffff) == 0x000000
  assert swap(0x123456, 0x123456) == 0x123456
}

// 只有原样覆盖和图案覆盖能直接画上去
pub fn direct_test() {
  assert paint.direct(draw.SrcCopy)
  assert paint.direct(draw.PatCopy)
  assert !paint.direct(draw.SrcAnd)
  assert !paint.direct(draw.MergePaint)
}

// 颜色打包与样式表写法
pub fn colour_test() {
  assert paint.packed(draw.Rgb(1, 2, 3)) == 0x010203
  assert paint.css(draw.Rgb(1, 2, 3)) == "rgb(1,2,3)"
}

// 图样表里序号为 7 的格子在第一行第 7 列，序号为 16 的格子在第二行第一列
pub fn cell_test() {
  assert draw.cell(7, 16, 16) == draw.Rect(112, 0, 16, 16)
  assert draw.cell(16, 16, 16) == draw.Rect(0, 16, 16, 16)
}

// pos、size、rect 把数装进点、长宽、矩形
// at 取矩形左上角的点
pub fn pos_size_rect_test() {
  assert draw.pos(320, 240) == draw.Position(320, 240)
  assert draw.size(592, 432) == draw.Size(592, 432)
  assert draw.rect(24, 24, 592, 432) == draw.Rect(24, 24, 592, 432)
  assert draw.at(draw.Rect(24, 30, 8, 8)) == draw.Position(24, 30)
}

// 按行列铺格子：先横着走完一行再换行
pub fn grid_test() {
  let cells =
    draw.grid(3, 2, fn(x, y) { draw.Text("", draw.pos(x, y), 1, draw.black) })
  assert list.length(cells) == 6
  let positions =
    list.map(cells, fn(step) {
      let assert draw.Text(_, at, _, _) = step
      at
    })
  assert positions
    == [
      draw.Position(0, 0),
      draw.Position(1, 0),
      draw.Position(2, 0),
      draw.Position(0, 1),
      draw.Position(1, 1),
      draw.Position(2, 1),
    ]
}

// 清单引用了没登记的图片时报出名字，离屏位图和图案里的引用也要查
pub fn unknown_asset_test() {
  let cell = draw.rect(0, 0, 8, 8)
  let origin = draw.pos(0, 0)
  let inner =
    draw.Bitmap(draw.Size(8, 8), [
      draw.Copy(draw.SrcCopy, draw.Asset("missing"), origin, cell),
    ])
  let draws = [
    draw.Copy(draw.SrcCopy, draw.Asset("tiles"), origin, cell),
    draw.Fill(cell, draw.Pattern(inner), draw.SrcCopy),
  ]
  let known = fn(name) { name == "tiles" }
  let assert [first, _] = draws
  assert draw.unknown_asset(draws, known) == Some("missing")
  assert draw.unknown_asset([first], known) == None
}

// ==================== 画面 ====================

// 画面从空开始，管道里靠后的绘制排在后面
pub fn scene_test() {
  let area = draw.rect(0, 0, 16, 16)
  let tiles = draw.Asset("tiles")
  assert draw.empty_scene() == []
  let picture =
    draw.empty_scene()
    |> draw.fill(area, draw.Solid(draw.red))
    |> draw.copy(tiles, draw.pos(16, 0), area)
  assert picture
    == [
      draw.Fill(area, draw.Solid(draw.red), draw.SrcCopy),
      draw.Copy(draw.SrcCopy, tiles, draw.Position(16, 0), area),
    ]
}

// 带合成模式的贴图和填充把模式记在这一笔里
pub fn scene_with_test() {
  let area = draw.rect(0, 0, 16, 16)
  let tiles = draw.Asset("tiles")
  let paint = draw.Solid(draw.blue)
  let pasted =
    draw.empty_scene()
    |> draw.copy_with(draw.SrcAnd, tiles, draw.pos(0, 0), area)
  let painted =
    draw.empty_scene() |> draw.fill_with(area, paint, draw.MergeCopy)
  assert pasted == [draw.Copy(draw.SrcAnd, tiles, draw.Position(0, 0), area)]
  assert painted == [draw.Fill(area, paint, draw.MergeCopy)]
}

// 其余几个绘制函数各往画面上接一笔，内容原样记下
pub fn scene_step_test() {
  let area = draw.rect(0, 0, 16, 16)
  let tiles = draw.Asset("tiles")
  let pen = draw.Pen(draw.black, 1, draw.SrcCopy)
  let origin = draw.Position(0, 0)
  let assert [stretched] = draw.empty_scene() |> draw.stretch(tiles, area, area)
  let assert [recoloured] =
    draw.empty_scene()
    |> draw.recolour(tiles, origin, area, draw.white, draw.black)
  let assert [drawn] =
    draw.empty_scene() |> draw.line(origin, draw.pos(1, 1), pen)
  let assert [outlined] =
    draw.empty_scene() |> draw.shape(draw.Rectangle(area), None, Some(pen))
  let assert [poured] =
    draw.empty_scene()
    |> draw.flood(origin, draw.red, draw.Boundary(draw.black))
  let assert [written] =
    draw.empty_scene() |> draw.text("a", origin, 16, draw.white)
  assert stretched == draw.Stretch(tiles, area, area)
  assert recoloured
    == draw.Recolour(tiles, origin, area, draw.white, draw.black)
  assert drawn == draw.Line(origin, draw.Position(1, 1), pen)
  assert outlined == draw.Shape(draw.Rectangle(area), None, Some(pen))
  assert poured == draw.Flood(origin, draw.red, draw.Boundary(draw.black))
  assert written == draw.Text("a", origin, 16, draw.white)
}

// each 对每一项各画一段，paste 把后一段接在前一段后面
pub fn each_test() {
  let block = fn(colour) {
    draw.empty_scene() |> draw.fill(draw.rect(0, 0, 1, 1), draw.Solid(colour))
  }
  let red = block(draw.red)
  let blue = block(draw.blue)
  assert draw.each([draw.red, draw.blue], block) == draw.paste(red, blue)
  assert draw.each([], block) == draw.empty_scene()
  assert draw.paste(red, draw.empty_scene()) == red
}

// 空白位图是指定尺寸、没有任何绘制的一张位图
pub fn empty_bitmap_test() {
  let size = draw.Size(8, 8)
  assert draw.empty_bitmap(size) == draw.Bitmap(size, [])
}

// create_bitmap 交给回调的是一块空白的画面
// 回调画完的内容就是位图的内容
pub fn create_bitmap_test() {
  let size = draw.Size(8, 8)
  let area = draw.rect(0, 0, 8, 8)
  let untouched = draw.create_bitmap(size, fn(bitmap) { bitmap })
  let painted =
    draw.create_bitmap(size, fn(bitmap) {
      bitmap |> draw.fill(area, draw.Solid(draw.red))
    })
  let red = draw.Fill(area, draw.Solid(draw.red), draw.SrcCopy)
  assert untouched == draw.Bitmap(size, [])
  assert painted == draw.Bitmap(size, [red])
}
