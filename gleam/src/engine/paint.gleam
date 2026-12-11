//// 像素合成：新画上的像素怎样并进画面
////
//// 合成规则在这里用纯函数写出来，浏览器只负责对每个像素调用它

import engine/draw.{type Colour, Rgb}
import gleam/int

/// 颜色的三个分量打包成一个整数：红占最高的 8 位，绿居中，蓝最低
pub fn packed(colour: Colour) -> Int {
  let Rgb(r, g, b) = colour
  r * 65_536 + g * 256 + b
}

/// 颜色的层叠样式表写法
pub fn css(colour: Colour) -> String {
  let Rgb(r, g, b) = colour
  "rgb("
  <> int.to_string(r)
  <> ","
  <> int.to_string(g)
  <> ","
  <> int.to_string(b)
  <> ")"
}

/// 按合成模式算出一个像素的新颜色
/// target 是画面上的原色，source 是新画上的颜色，两者都是打包后的整数
pub fn combine(op: draw.RasterOp, target: Int, source: Int) -> Int {
  case op {
    draw.SrcCopy -> source
    draw.SrcAnd -> int.bitwise_and(target, source)
    draw.SrcPaint -> int.bitwise_or(target, source)
    draw.SrcInvert -> int.bitwise_exclusive_or(target, source)
    draw.SrcErase -> int.bitwise_and(source, invert(target))
    draw.NotSrcCopy -> invert(source)
    draw.NotSrcErase -> invert(int.bitwise_or(target, source))
    draw.MergePaint -> int.bitwise_or(target, invert(source))
    draw.MergeCopy -> int.bitwise_and(target, source)
    draw.PatCopy -> source
    draw.PatPaint ->
      int.bitwise_or(source, int.bitwise_or(target, invert(source)))
    draw.PatInvert -> int.bitwise_exclusive_or(source, target)
    draw.DstInvert -> invert(target)
    draw.Blackness -> 0
    draw.Whiteness -> 0xffffff
  }
}

// 颜色取反，高 8 位清掉
fn invert(colour: Int) -> Int {
  int.bitwise_and(0xffffff, int.bitwise_not(colour))
}

/// 交给浏览器的逐像素函数
pub fn merger(op: draw.RasterOp) -> fn(Int, Int) -> Int {
  fn(target, source) { combine(op, target, source) }
}

/// 换色规则：等于 key 的像素换成 colour，其余保持原色
pub fn recolour(key: Colour, colour: Colour) -> fn(Int, Int) -> Int {
  let wanted = packed(key)
  let replacement = packed(colour)
  fn(_, source) {
    case source == wanted {
      True -> replacement
      False -> source
    }
  }
}

/// 反选换色规则：不等于 key 的像素换成 colour，等于 key 的像素保持原色
pub fn recolour_except(key: Colour, colour: Colour) -> fn(Int, Int) -> Int {
  let kept = packed(key)
  let replacement = packed(colour)
  fn(_, source) {
    case source == kept {
      True -> source
      False -> replacement
    }
  }
}

/// 这一笔能否直接盖到画面上
pub fn direct(op: draw.RasterOp) -> Bool {
  case op {
    draw.SrcCopy -> True
    draw.PatCopy -> True
    _ -> False
  }
}
