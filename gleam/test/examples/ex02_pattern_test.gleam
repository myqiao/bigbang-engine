//// 例 2 测试：两张地图的贴图位置、按键、画面清单

import engine/draw
import examples/ex02_pattern as example
import gleam/list

// 数字键 1 把第一张地图的 999 个图样贴上，第一块图样在第 0 格
pub fn first_map_test() {
  let model = example.on_key(example.Model([]), "1")
  assert list.length(model.stage) == 999
  let assert Ok(first) = list.first(model.stage)
  assert first
    == draw.Copy(draw.SrcCopy, draw.Asset("tiles"), #(112, 0, 16, 16), #(0, 0))
}

// 第二张地图的图样在图样表里的位置和舞台上的位置都对得上列排列的编号表
pub fn second_map_test() {
  let model = example.on_key(example.Model([]), "2")
  assert list.length(model.stage) == 999
  // 第 6 列第 4 行是 3 号图样，第 7 列第 4 行是 4 号图样
  let three =
    draw.Copy(draw.SrcCopy, draw.Asset("tiles"), #(48, 0, 16, 16), #(96, 64))
  let four =
    draw.Copy(draw.SrcCopy, draw.Asset("tiles"), #(64, 0, 16, 16), #(112, 64))
  assert list.contains(model.stage, three)
  assert list.contains(model.stage, four)
}

// 不认识的按键不改状态，后按的键把图样接着贴上去
pub fn keys_test() {
  let blank = example.Model([])
  assert example.on_key(blank, "x") == blank
  let twice = blank |> example.on_key("1") |> example.on_key("2")
  assert list.length(twice.stage) == 1998
}

// 画面是把舞台点阵图整张贴到左上角
pub fn frame_test() {
  let stage = draw.Bitmap(#(592, 432), [])
  assert example.render(example.Model([]))
    == [
      draw.Copy(draw.SrcCopy, stage, draw.whole(592, 432), #(0, 0)),
    ]
}
