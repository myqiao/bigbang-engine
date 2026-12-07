//// 例 4 测试：世界地图的图样编号、卷动、回绕、按键、画面清单

import engine/draw
import examples/ex04_scroll as example
import gleam/list

// 世界地图的图样编号按判定条件的次序取第一条成立的
pub fn world_tile_test() {
  // 最外一圈
  assert example.tile_id_at(0, 100) == 2
  assert example.tile_id_at(255, 100) == 2
  assert example.tile_id_at(100, 0) == 2
  // 正中心的那个格子
  assert example.tile_id_at(128, 128) == 2
  // 离边 5 格以内
  assert example.tile_id_at(4, 100) == 12
  // 离边 15 格以内
  assert example.tile_id_at(10, 100) == 15
  // 中心 19×19 的正方形
  assert example.tile_id_at(120, 120) == 15
  // 外面一圈 39×39 的正方形
  assert example.tile_id_at(110, 110) == 14
  // 按两格坐标的乘积判定
  assert example.tile_id_at(150, 150) == 12
  assert example.tile_id_at(200, 200) == 15
  // 都不成立
  assert example.tile_id_at(20, 20) == 2
}

// 停着的时候每拍都不变
pub fn stopped_test() {
  let model = example.Model(109, 114, 16, 16, example.Stopped, example.Stopped)
  assert example.update(model) == model
}

// 朝右滚动时位移每拍加 2，窗口不动
pub fn scroll_test() {
  let model = example.Model(109, 114, 16, 16, example.Right, example.Right)
  let next = example.update(model)
  assert next.dx == 18
  assert next.dy == 16
  assert next.map_x == 109
}

// 位移走到 32 时窗口前进一格，位移回到 16
pub fn cross_edge_test() {
  let model = example.Model(109, 114, 30, 16, example.Right, example.Right)
  let next = example.update(model)
  assert next.dx == 16
  assert next.map_x == 110
  let up = example.Model(109, 114, 16, 2, example.Up, example.Up)
  let next = example.update(up)
  assert next.dy == 16
  assert next.map_y == 113
}

// 窗口从世界的一边走出去，从对面回来
pub fn wrap_test() {
  let right = example.Model(255, 114, 30, 16, example.Right, example.Right)
  assert example.update(right).map_x == 0
  let up = example.Model(109, 0, 16, 2, example.Up, example.Up)
  assert example.update(up).map_y == 255
}

// 方向键定下下一个方向，空格定下到格子边界后停下
pub fn keys_test() {
  let stopped =
    example.Model(109, 114, 16, 16, example.Stopped, example.Stopped)
  assert example.on_key(stopped, "x") == stopped
  // 停着时按方向键立即开始滚动
  let started = example.on_key(stopped, "ArrowLeft")
  assert started.dir == example.Left
  assert started.next_dir == example.Left
  // 滚动中按另一个方向键，走到格子边界才换方向
  let turned = example.on_key(started, "ArrowUp")
  assert turned.dir == example.Left
  assert turned.next_dir == example.Up
  assert example.update(example.Model(..turned, dx: 2)).dir == example.Up
  // 空格不改变当前方向，只改下一个方向
  let halted = example.on_key(turned, " ")
  assert halted.dir == example.Left
  assert halted.next_dir == example.Stopped
  assert example.update(example.Model(..halted, dx: 2)).dir == example.Stopped
}

// 画面只有一笔：从 39×29 格的窗口点阵图上裁出视口，贴到左上角
pub fn frame_test() {
  let model = example.Model(109, 114, 18, 16, example.Right, example.Right)
  let assert [only] = example.render(model)
  let assert draw.Copy(
    draw.SrcCopy,
    draw.Bitmap(draw.Size(624, 464), steps),
    at,
    area,
  ) = only
  assert area == draw.Rect(18, 16, 592, 432)
  assert at == draw.Position(0, 0)
  assert list.length(steps) == 1131
  // 窗口左上角那一格
  let assert Ok(first) = list.first(steps)
  let tile_id = example.tile_id_at(109, 114)
  assert first
    == draw.Copy(
      draw.SrcCopy,
      draw.Asset("tiles"),
      draw.Position(0, 0),
      draw.cell(tile_id, 16, 16),
    )
}
