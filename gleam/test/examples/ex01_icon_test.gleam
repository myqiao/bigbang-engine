//// 例 1 测试：移动、反弹、画面清单

import engine/draw
import examples/ex01_icon as example

// 朝右下走的图标一步移动一格
pub fn icon_moves_test() {
  let next = example.update(example.Model(320, 240, 1, 1))
  assert next.x == 321
  assert next.y == 241
}

// 图标左上角碰到底板的四条边时方向反过来
pub fn icon_bounces_test() {
  let draw.Rect(left, top, width, height) = example.panel_rect()
  let size = example.icon_size
  let left_hit = example.update(example.Model(left, 100, -1, 1))
  assert left_hit.x_add == 1
  assert left_hit.x == left + 1
  let right_hit = example.update(example.Model(left + width - size, 100, 1, 1))
  assert right_hit.x_add == -1
  let top_hit = example.update(example.Model(100, top, 1, -1))
  assert top_hit.y_add == 1
  let bottom_hit = example.update(example.Model(100, top + height - size, 1, 1))
  assert bottom_hit.y_add == -1
}

// 离边缘还有一格时方向不变
pub fn icon_keeps_direction_test() {
  let draw.Rect(left, _, _, _) = example.panel_rect()
  let next = example.update(example.Model(left + 1, 100, -1, 1))
  assert next.x_add == -1
}

// 先铺满底色，再画拉伸到底板尺寸的底板，最后画图标
pub fn icon_frame_test() {
  let frame = example.render(example.Model(320, 240, 1, 1))
  assert frame
    == [
      draw.Fill(
        draw.rect(0, 0, example.width, example.height),
        draw.Solid(draw.silver),
        draw.SrcCopy,
      ),
      draw.Stretch(
        draw.Asset("panel"),
        example.panel_rect(),
        draw.rect(0, 0, 240, 180),
      ),
      draw.Copy(
        draw.SrcCopy,
        draw.Asset("icon"),
        draw.pos(320, 240),
        draw.rect(0, 0, 32, 32),
      ),
    ]
}
