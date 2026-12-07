//// 例 2 测试：两张地图的贴图位置、按键、画面清单

import engine/draw
import examples/ex02_pattern as example
import gleam/list

// 第一张地图有 999 格，第一格是 7 号图样
pub fn first_map_test() {
  let assets = example.make_assets()
  let assert draw.Bitmap(_, steps) = assets.first
  assert list.length(steps) == 999
  let assert Ok(first) = list.first(steps)
  assert first
    == draw.Copy(
      draw.SrcCopy,
      draw.Asset("tiles"),
      draw.Position(0, 0),
      draw.Rect(112, 0, 16, 16),
    )
}

// 3 号图样在第 6 列第 4 行，4 号图样在第 7 列第 4 行
pub fn second_map_test() {
  let assets = example.make_assets()
  let assert draw.Bitmap(_, steps) = assets.second
  assert list.length(steps) == 999
  assert list.contains(
    steps,
    draw.Copy(
      draw.SrcCopy,
      draw.Asset("tiles"),
      draw.Position(96, 64),
      draw.Rect(48, 0, 16, 16),
    ),
  )
  assert list.contains(
    steps,
    draw.Copy(
      draw.SrcCopy,
      draw.Asset("tiles"),
      draw.Position(112, 64),
      draw.Rect(64, 0, 16, 16),
    ),
  )
}

// 不认识的按键不改状态，后按的键把状态换成对应地图编号
pub fn keys_test() {
  let blank = example.init()
  assert example.on_key(blank, "x") == blank
  let twice = blank |> example.on_key("1") |> example.on_key("2")
  assert twice == example.on_key(blank, "2")
}

// 画面按状态编号取对应地图的位图，整张贴到左上角
pub fn frame_test() {
  let assets = example.make_assets()
  let render = example.make_renderer(assets)
  assert render(example.init())
    == [
      draw.Copy(
        draw.SrcCopy,
        assets.first,
        draw.Position(0, 0),
        draw.rect(0, 0, 592, 432),
      ),
    ]
  assert render(example.on_key(example.init(), "2"))
    == [
      draw.Copy(
        draw.SrcCopy,
        assets.second,
        draw.Position(0, 0),
        draw.rect(0, 0, 592, 432),
      ),
    ]
}
