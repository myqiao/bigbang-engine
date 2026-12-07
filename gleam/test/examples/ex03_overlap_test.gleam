//// 例 3 测试：去除模版、两步合成、按键、画面清单

import engine/draw
import engine/scene
import examples/ex03_overlap as example
import gleam/list
import gleam/option.{type Option, None, Some}

// 模版是一幅 256×256 的离屏位图，分三步做成
pub fn mask_sheet_test() {
  let sheet = draw.rect(0, 0, 256, 256)
  let origin = draw.Position(0, 0)
  assert example.mask_sheet()
    == draw.Bitmap(draw.Size(256, 256), [
      draw.Copy(draw.SrcCopy, draw.Asset("tiles"), origin, sheet),
      draw.Recolour(draw.Asset("tiles"), origin, sheet, draw.white, draw.black),
      draw.Copy(draw.MergePaint, draw.Asset("tiles"), origin, sheet),
    ])
}

// 数字键 1 只把去除模版盖到画面上，舞台不动
pub fn mask_key_test() {
  let model = example.on_key(example.Model(scene.empty(), False), "1")
  assert model.mask_shown
  assert model.stage == []
  assert list.length(example.render(model)) == 2
}

// 数字键 2 贴出背景图样，前景的每个图样贴两笔
pub fn compose_key_test() {
  let model = example.on_key(example.Model(scene.empty(), False), "2")
  assert !model.mask_shown
  // 背景 906 格，前景 147 格每格两笔
  assert list.length(model.stage) == 906 + 147 * 2
}

// 前景里第一列最后一格的图样编号是 7：先和模版按位或，再和图样按位与
pub fn two_steps_test() {
  let model = example.on_key(example.Model(scene.empty(), False), "2")
  let at = draw.pos(0, 26 * example.tile_size)
  let from = draw.rect(112, 0, 16, 16)
  let or_mask = draw.Copy(draw.SrcPaint, example.mask_sheet(), at, from)
  let and_tile = draw.Copy(draw.SrcAnd, draw.Asset("tiles"), at, from)
  let assert Some(first) = position_of(model.stage, or_mask)
  let assert Some(second) = position_of(model.stage, and_tile)
  assert second == first + 1
}

// wanted 在清单里第一次出现的位置，找不到时返回 None
fn position_of(steps: List(draw.Draw), wanted: draw.Draw) -> Option(Int) {
  list.index_fold(steps, None, fn(found, step, index) {
    case step == wanted, found {
      True, None -> Some(index)
      _, _ -> found
    }
  })
}
