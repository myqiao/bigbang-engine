//// 例 1：图标弹跳，图标在底板范围内移动，碰到边缘就反弹
//// 运行：打开 index.html?ex=ex01

import engine.{Form, launch}
import engine/draw.{Asset, pos, rect}
import engine/scene.{type Scene, copy, empty, fill, stretch}
import gleam/option.{None}

// ==================== 尺寸常量 ====================

// 画布的宽和高（像素）
pub const width = 640

pub const height = 480

// 底板的位置和尺寸（像素）：横坐标、纵坐标、宽、高，在画布上居中
pub fn panel_rect() -> draw.Rect {
  draw.rect(24, 24, 592, 432)
}

// 图标的边长（像素），图标是正方形
pub const icon_size = 32

// 状态：图标左上角的位置和每拍移动的方向
pub type Model {
  Model(x: Int, y: Int, x_add: Int, y_add: Int)
}

// ==================== 游戏循环 ====================

// 每拍先按图标所在位置调整移动方向，再把图标移动一步
pub fn update(model: Model) -> Model {
  let draw.Rect(left, top, w, h) = panel_rect()
  let x_add = bounce(model.x, model.x_add, left, left + w - icon_size)
  let y_add = bounce(model.y, model.y_add, top, top + h - icon_size)
  Model(model.x + x_add, model.y + y_add, x_add, y_add)
}

// 图标左上角到达 low 时改成正向，到达 high 时改成反向，其余情况保持原方向
fn bounce(position: Int, direction: Int, low: Int, high: Int) -> Int {
  case position <= low || position >= high {
    True -> -direction
    False -> direction
  }
}

// ==================== 绘制 ====================

// 底色和拉伸到底板位置的底板
fn background() -> Scene {
  // 底板原图在整个图片里的位置和尺寸（像素）
  let src_rect = rect(0, 0, 240, 180)
  empty()
  |> fill(rect(0, 0, width, height), draw.Solid(draw.silver))
  |> stretch(Asset("panel"), panel_rect(), src_rect)
}

// 先铺背景，再画处于当前位置的图标
pub fn render(model: Model) -> Scene {
  background()
  |> copy(
    Asset("icon"),
    pos(model.x, model.y),
    rect(0, 0, icon_size, icon_size),
  )
}

// ==================== 运行入口 ====================

pub fn main() {
  launch(
    Form(
      title: "例 1：图标弹跳",
      background: #(width, height, draw.black),
      interval: 50,
      init: Model(320, 240, 1, 1),
      update: update,
      render: render,
      on_key: None,
      on_mouse: None,
      hint: "例 1：图标弹跳",
      assets: [
        #("panel", "assets/ex01/image1.png"),
        #("icon", "assets/ex01/image2.png"),
      ],
    ),
  )
}
