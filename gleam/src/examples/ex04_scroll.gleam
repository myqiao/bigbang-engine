//// 例 4：大型图像的四向卷动，一幅 256×256 格的世界地图朝四个方向循环滚动
//// 运行：打开 index.html?ex=ex04，方向键滚动，空格停止

import engine.{Form, launch}
import engine/draw
import engine/imagelayer
import engine/scene
import engine/tilelayer
import engine/tilesheet
import gleam/int
import gleam/list
import gleam/option.{None, Some}

// ==================== 世界地图 ====================

// 世界里第 x 列第 y 行的格子用的图样编号，判定条件自上而下取第一条成立的
pub fn tile_id_at(x: Int, y: Int) -> Int {
  let product = x * y
  let edge = x == 0 || x == 255 || y == 0 || y == 255
  let centre = x == 128 && y == 128
  let near_edge = x < 5 || x > 250 || y < 5 || y > 250
  let inner_edge = x < 15 || x > 235 || y < 15 || y > 235
  // 以世界中心为圆心的两个正方形范围，先判定里层的再判定外层的
  let inner_square = x > 118 && x < 138 && y > 118 && y < 138
  let outer_square = x > 108 && x < 148 && y > 108 && y < 148
  let between = fn(low: Int, high: Int) { product > low && product < high }
  let rules = [
    #(edge, 2),
    #(centre, 2),
    #(near_edge, 12),
    #(inner_edge, 15),
    #(inner_square, 15),
    #(outer_square, 14),
    #(between(23_000, 25_000), 13),
    #(between(20_000, 28_000), 12),
    #(between(17_000, 31_000), 15),
    #(between(14_000, 34_000), 13),
    #(between(11_000, 37_000), 14),
    #(between(8000, 40_000), 12),
    #(between(6000, 43_000), 15),
    #(between(4000, 47_000), 14),
    #(between(2000, 50_000), 13),
    #(between(1000, 53_000), 12),
  ]
  case list.find(rules, fn(rule) { rule.0 }) {
    Ok(rule) -> rule.1
    Error(_) -> 2
  }
}

// ==================== 尺寸常量 ====================

// 图样边长（像素）
pub const tile_size = 16

// 窗口的横向图样数和纵向图样数
pub const window_columns = 39

pub const window_rows = 29

// 视口的横向图样数和纵向图样数
pub const view_columns = 37

pub const view_rows = 27

// 世界每一边的格数
pub const world_size = 256

// 每拍滚动的像素数
const scroll_step = 2

// 位移在 0 和这个像素数之间往返，走满两格就是到了格子的边界
const scroll_limit = 32

// 位移的起始值，正好一格
const scroll_start = 16

// 图样表每行的图样数
const sheet_columns = 16

// 图样表：整张图集，每行 16 格，每格 16 像素见方
const sheet = tilesheet.TileSheet(draw.Asset("tiles"), sheet_columns, tile_size)

// 窗口：39 列、29 行的图样网格，比视口多两格
const window = tilelayer.TileLayer(window_columns, window_rows, sheet)

// ==================== 状态 ====================

// 卷动方向
pub type Direction {
  Stopped
  Up
  Down
  Left
  Right
}

// 状态：窗口左上角在世界里的格坐标、视口在窗口里的像素位移、当前方向、下一个方向
pub type Model {
  Model(
    map_x: Int,
    map_y: Int,
    dx: Int,
    dy: Int,
    dir: Direction,
    next_dir: Direction,
  )
}

// 窗口在世界里的起始格坐标
const start_map_x = 109

const start_map_y = 114

// ==================== 画面 ====================

// 格坐标越过世界的边就从对面接上
fn wrap(cell: Int) -> Int {
  int.bitwise_and(cell, world_size - 1)
}

// 窗口的点阵图：窗口里每个格子的编号按世界坐标算出来
fn window_layer(model: Model) -> imagelayer.ImageLayer {
  tilelayer.to_imagelayer_with(window, fn(x, y) {
    tile_id_at(wrap(model.map_x + x), wrap(model.map_y + y))
  })
}

// 视口：从窗口的点阵图上裁出视口大小的一块
fn viewport(model: Model) -> imagelayer.ImageLayer {
  // 视口在窗口里截取的矩形，左上角是像素位移
  let view_rect =
    draw.rect(
      model.dx,
      model.dy,
      view_columns * tile_size,
      view_rows * tile_size,
    )
  imagelayer.copy(window_layer(model), view_rect)
}

// 画面：把裁好的视口贴到画布左上角
pub fn render(model: Model) -> scene.Scene {
  viewport(model) |> imagelayer.draw
}

// ==================== 游戏循环 ====================

// 位移到了 0 或者 scroll_limit 就是走到了格子的边界
fn at_edge(offset: Int) -> Bool {
  offset == 0 || offset == scroll_limit
}

// 每个方向走一格时的横纵增量，停着时都是 0
fn direction_delta(direction: Direction) -> #(Int, Int) {
  case direction {
    Up -> #(0, -1)
    Down -> #(0, 1)
    Left -> #(-1, 0)
    Right -> #(1, 0)
    Stopped -> #(0, 0)
  }
}

// 每拍把视口位移推进一步；位移走到格子边界时窗口前进一格，并换成下一个方向
pub fn update(model: Model) -> Model {
  let #(step_x, step_y) = direction_delta(model.dir)
  let moved =
    Model(
      ..model,
      dx: model.dx + step_x * scroll_step,
      dy: model.dy + step_y * scroll_step,
    )
  case at_edge(moved.dx) || at_edge(moved.dy) {
    True -> shift(moved)
    False -> moved
  }
}

// 窗口朝当前方向前进一格，两个位移都回到起始值，方向换成下一个方向
fn shift(model: Model) -> Model {
  let #(step_x, step_y) = direction_delta(model.dir)
  Model(
    wrap(model.map_x + step_x),
    wrap(model.map_y + step_y),
    scroll_start,
    scroll_start,
    model.next_dir,
    model.next_dir,
  )
}

// 方向键定下下一个滚动方向，停着的时候立即开始滚动；空格定下滚动到格子边界后停下
pub fn on_key(model: Model, key: String) -> Model {
  case key {
    "ArrowUp" -> steer(model, Up)
    "ArrowDown" -> steer(model, Down)
    "ArrowLeft" -> steer(model, Left)
    "ArrowRight" -> steer(model, Right)
    " " -> Model(..model, next_dir: Stopped)
    _ -> model
  }
}

// 停着时把当前方向换成新方向，滚动中只记下新方向
// 滚动中立即转向会让另一方向的位移停在半格，换格时两个位移都复位到 16，画面会跳一下
fn steer(model: Model, direction: Direction) -> Model {
  let dir = case model.dir {
    Stopped -> direction
    _ -> model.dir
  }
  Model(..model, dir: dir, next_dir: direction)
}

// ==================== 运行入口 ====================

pub fn main() {
  launch(
    Form(
      title: "例 4：大型图像的四向卷动",
      background: #(
        view_columns * tile_size,
        view_rows * tile_size,
        draw.silver,
      ),
      interval: 20,
      init: Model(
        start_map_x,
        start_map_y,
        scroll_start,
        scroll_start,
        Stopped,
        Stopped,
      ),
      update: update,
      render: render,
      on_key: Some(on_key),
      on_mouse: None,
      hint: "方向键滚动，空格停止",
      assets: [#("tiles", "assets/ex04/pat-sample.bmp")],
    ),
  )
}
