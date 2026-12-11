//// 例 5：复合图案的时间差移动，四个复合图案按各自的间隔向左移动
//// 运行：打开 index.html?ex=ex05

import engine.{Form, launch}
import engine/draw
import engine/imagelayer
import engine/scene
import engine/tilelayer
import engine/tilesheet
import gleam/list
import gleam/option.{None}

// ==================== 尺寸常量 ====================

// 图样边长（像素）
const tile_size = 16

// 图样表：整张图集，每行 16 格，每格 16 像素见方
const sheet = tilesheet.TileSheet(draw.Asset("tiles"), 16, tile_size)

// 舞台：37 列、27 行的图样网格
const stage = tilelayer.TileLayer(37, 27, sheet)

// ==================== 状态 ====================

// 复合图案：一块由若干图样拼成的小图，整体按像素向左移动
pub type Pattern {
  Pattern(
    // 左上角的横坐标（像素），到了移动周期就减一
    x: Int,
    // 左上角的纵坐标（像素），本例四个图案都不上下移动
    y: Int,
    // 横向占几个图样
    columns: Int,
    // 纵向占几个图样
    rows: Int,
    // 按行排列的图样编号，个数等于横向图样数乘纵向图样数
    tiles: List(Int),
    // 每隔几拍左移一像素，单位是每拍的间隔
    period: Int,
  )
}

// 状态：走过的拍数和舞台上的四个复合图案
pub type Model {
  Model(
    // 走过的拍数，每拍加一，用来判断哪些图案该移动
    frame: Int,
    // 舞台上的四个复合图案，各自带着当前的横坐标
    patterns: List(Pattern),
  )
}

// 复合图案的起始横坐标：右端留出两个图样的宽度
// 四个图案都从这里出发，走出左端之后也回到这里
fn start_x() -> Int {
  let draw.Size(width, _) = tilelayer.size(stage)
  width - 2 * tile_size
}

// 初始状态：拍号从 0 开始，四个复合图案都排在右端
pub fn init() -> Model {
  let start_x = start_x()
  Model(0, [
    // 上方的月亮：图样 5、6 纵向拼成，每 2 拍左移一像素
    Pattern(start_x, 50, 1, 2, [5, 6], 2),
    // 上方的白云：图样 3、4 横向拼成，每 3 拍左移一像素
    Pattern(start_x, 150, 2, 1, [3, 4], 3),
    // 下方的月亮：图样 5、6 纵向拼成，每 4 拍左移一像素
    Pattern(start_x, 250, 1, 2, [5, 6], 4),
    // 下方的白云：图样 3、4 横向拼成，每 5 拍左移一像素
    Pattern(start_x, 350, 2, 1, [3, 4], 5),
  ])
}

// ==================== 游戏循环 ====================

// 每拍的间隔（毫秒），四个图案的周期都是它的整数倍
const interval = 25

// 横坐标减一像素，已经走到 0 就回到起点
fn step_left(x: Int) -> Int {
  case x > 0 {
    True -> x - 1
    False -> start_x()
  }
}

// 拍号能被周期整除时，这个复合图案左移一像素，其余图案原样留下
fn move(pattern: Pattern, frame: Int) -> Pattern {
  case frame % pattern.period {
    0 -> Pattern(..pattern, x: step_left(pattern.x))
    _ -> pattern
  }
}

// 每拍推进拍号，按各自的周期更新四个复合图案的横坐标
// 四个图案的周期依次是 2、3、4、5 拍，越往下移动得越慢
pub fn update(model: Model) -> Model {
  let frame = model.frame + 1
  Model(frame, list.map(model.patterns, fn(pattern) { move(pattern, frame) }))
}

// ==================== 画面 ====================

// 复合图案的点阵图：按列数、行数排开图样编号
fn pattern_layer(pattern: Pattern) -> imagelayer.ImageLayer {
  let layer = tilelayer.TileLayer(pattern.columns, pattern.rows, sheet)
  tilelayer.to_imagelayer(layer, pattern.tiles)
}

// 把一个复合图案贴到画布上的当前横坐标处
// 横坐标按像素算，图案不落在格子边界上
fn paint(
  canvas: imagelayer.ImageLayer,
  pattern: Pattern,
) -> imagelayer.ImageLayer {
  imagelayer.paste(
    canvas,
    pattern_layer(pattern),
    draw.pos(pattern.x, pattern.y),
  )
}

// 画面：先铺背景，再把四个复合图案依次贴上去
pub fn render(model: Model) -> scene.Scene {
  // 背景：用 2 号图样铺满整个舞台，图案左移后空出的位置由它补上
  let backdrop = tilelayer.to_imagelayer_with(stage, fn(_, _) { 2 })

  model.patterns
  |> list.fold(backdrop, paint)
  |> imagelayer.draw
}

// ==================== 运行入口 ====================

pub fn main() {
  let draw.Size(width, height) = tilelayer.size(stage)
  launch(
    Form(
      title: "例 5：复合图案的时间差移动",
      background: #(width, height, draw.black),
      interval: interval,
      init: init(),
      update: update,
      render: render,
      on_key: None,
      on_mouse: None,
      hint: "四个复合图案按各自的间隔向左移动",
      assets: [#("tiles", "assets/ex05/pat-sample.bmp")],
    ),
  )
}
