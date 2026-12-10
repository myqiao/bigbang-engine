//// 例 1 测试：移动、反弹、画面清单

import engine/draw
import examples/ex01_icon as example

// 画布尺寸
const canvas_width = 640
const canvas_height = 480

// 底板在面板中的位置和尺寸，图标在这个范围内反弹
const bg_left = 24
const bg_top = 24
const bg_width = 592
const bg_height = 432

// 朝右下走的图标一步移动一格
pub fn icon_moves_test() {
  let next = example.update(example.Model(320, 240, 1, 1))
  assert next.x == 321
  assert next.y == 241
}

// 图标左上角碰到底板的四条边时方向反过来
pub fn icon_bounces_test() {
  let size = example.icon_size
  let left_hit = example.update(example.Model(bg_left, 100, -1, 1))
  assert left_hit.x_add == 1
  assert left_hit.x == bg_left + 1
  let right_hit =
    example.update(example.Model(bg_left + bg_width - size, 100, 1, 1))
  assert right_hit.x_add == -1
  let top_hit = example.update(example.Model(100, bg_top, 1, -1))
  assert top_hit.y_add == 1
  let bottom_hit =
    example.update(example.Model(100, bg_top + bg_height - size, 1, 1))
  assert bottom_hit.y_add == -1
}

// 离边缘还有一格时方向不变
pub fn icon_keeps_direction_test() {
  let next = example.update(example.Model(bg_left + 1, 100, -1, 1))
  assert next.x_add == -1
}

// 先铺满底色，再画拉伸到面板位置的底板，最后画图标
pub fn icon_frame_test() {
  // 渲染函数只造一次，复用静态底板和图标
  let render = example.renderer()
  let frame = render(example.Model(320, 240, 1, 1))
  assert frame
    == [
      draw.Fill(
        draw.rect(0, 0, canvas_width, canvas_height),
        draw.Solid(draw.silver),
        draw.SrcCopy,
      ),
      draw.Stretch(
        draw.Asset("panel"),
        draw.rect(bg_left, bg_top, bg_width, bg_height),
        draw.rect(0, 0, 240, 180),
      ),
      draw.Stretch(
        draw.Asset("icon"),
        draw.rect(320, 240, example.icon_size, example.icon_size),
        draw.rect(0, 0, example.icon_size, example.icon_size),
      ),
    ]
}
