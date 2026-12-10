//// 例 3 测试：去除模版、七张演示画面、按键切换

import engine/draw
import examples/ex03_overlap as example
import gleam/list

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

// 数字键 1 到 7 把状态换成对应的画面编号
pub fn state_key_test() {
  assert example.on_key(example.init(), "7") == example.Model(7)
  assert example.on_key(example.init(), "x") == example.init()
}

// 第 1 步显示整张图样表
pub fn sheet_state_test() {
  let assert [draw.Copy(_, source, at, from)] = example.render(example.Model(1))
  assert source == draw.Asset("tiles")
  assert at == draw.pos(0, 0)
  assert from == draw.rect(0, 0, 256, 256)
}

// 第 2 步显示整张黑白模版
pub fn mask_state_test() {
  let assert [draw.Copy(_, source, at, from)] = example.render(example.Model(2))
  assert source == example.mask_sheet()
  assert at == draw.pos(0, 0)
  assert from == draw.rect(0, 0, 256, 256)
}

// 第 3 步是第一幅图：背景地图 906 格
pub fn background_state_test() {
  assert list.length(steps_of(3)) == 906
}

// 第 4 步是第二幅图：前景地图 147 格
pub fn foreground_state_test() {
  assert list.length(steps_of(4)) == 147
}

// 第 5 步是第二幅图的遮罩图：同样 147 格
pub fn mask_map_state_test() {
  assert list.length(steps_of(5)) == 147
}

// 第 6 步打洞：背景 906 格，加上前景每个格子的按位与
pub fn holes_state_test() {
  let steps = steps_of(6)
  assert list.length(steps) == 906 + 147
  let background_count =
    steps
    |> list.take_while(fn(step) {
      case step {
        draw.Copy(draw.SrcAnd, _, _, _) -> False
        _ -> True
      }
    })
    |> list.length
  assert background_count == 906
  let assert Ok(draw.Copy(draw.SrcAnd, draw.Bitmap(_, inverse), _, _)) =
    list.find(steps, fn(step) {
      case step {
        draw.Copy(draw.SrcAnd, _, _, _) -> True
        _ -> False
      }
    })
  let assert [draw.Copy(draw.NotSrcCopy, mask, _, _)] = inverse
  assert mask == example.mask_sheet()
}

// 第 7 步合成：背景 906 格，前景每格两步
pub fn composite_state_test() {
  let steps = steps_of(7)
  assert list.length(steps) == 906 + 147 * 2
  let background_count =
    steps
    |> list.take_while(fn(step) {
      case step {
        draw.Copy(draw.SrcPaint, _, _, _) -> False
        _ -> True
      }
    })
    |> list.length
  assert background_count == 906
  let assert Ok(draw.Copy(draw.SrcPaint, draw.Bitmap(_, mask_steps), _, _)) =
    list.find(steps, fn(step) {
      case step {
        draw.Copy(draw.SrcPaint, _, _, _) -> True
        _ -> False
      }
    })
  let assert Ok(draw.Copy(draw.SrcAnd, draw.Asset("tiles"), _, _)) =
    list.find(steps, fn(step) {
      case step {
        draw.Copy(draw.SrcAnd, _, _, _) -> True
        _ -> False
      }
    })
  assert mask_steps == [
    draw.Copy(draw.SrcCopy, draw.Asset("tiles"), draw.Position(0, 0), draw.Rect(0, 0, 256, 256)),
    draw.Recolour(draw.Asset("tiles"), draw.Position(0, 0), draw.Rect(0, 0, 256, 256), draw.white, draw.black),
    draw.Copy(draw.MergePaint, draw.Asset("tiles"), draw.Position(0, 0), draw.Rect(0, 0, 256, 256)),
  ]
}

// 取出第 state 步整图位图里的绘制步骤
fn steps_of(state: Int) -> List(draw.Draw) {
  let assert [draw.Copy(_, draw.Bitmap(_, steps), _, _)] =
    example.render(example.Model(state))
  steps
}
