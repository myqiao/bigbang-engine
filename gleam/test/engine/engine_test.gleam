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
  assert draw.cell(7, 16, 16) == #(112, 0, 16, 16)
  assert draw.cell(16, 16, 16) == #(0, 16, 16, 16)
}

// 按行列铺格子：先横着走完一行再换行
pub fn grid_test() {
  let cells =
    draw.grid(3, 2, fn(x, y) { draw.Text("", #(x, y), 1, draw.black) })
  assert list.length(cells) == 6
  let positions =
    list.map(cells, fn(step) {
      let assert draw.Text(_, at, _, _) = step
      at
    })
  assert positions == [#(0, 0), #(1, 0), #(2, 0), #(0, 1), #(1, 1), #(2, 1)]
}

// 清单引用了没登记的图片时报出名字，离屏位图和图案里的引用也要查
pub fn unknown_asset_test() {
  let inner =
    draw.Bitmap(#(8, 8), [
      draw.Copy(draw.SrcCopy, draw.Asset("missing"), #(0, 0, 8, 8), #(0, 0)),
    ])
  let draws = [
    draw.Copy(draw.SrcCopy, draw.Asset("tiles"), #(0, 0, 8, 8), #(0, 0)),
    draw.Fill(#(0, 0, 8, 8), draw.Pattern(inner), draw.SrcCopy),
  ]
  let known = fn(name) { name == "tiles" }
  let assert [first, _] = draws
  assert draw.unknown_asset(draws, known) == Some("missing")
  assert draw.unknown_asset([first], known) == None
}
