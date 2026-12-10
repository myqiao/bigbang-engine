//// 例 1：图标弹跳，图标在底板范围内移动，碰到边缘就反弹
//// 运行：打开 index.html?ex=ex01

import engine.{Form, launch}
import engine/draw.{Asset, rect}
import engine/imagelayer
import engine/scene.{type Scene}
import gleam/option.{None}

// ==================== 尺寸常量 ====================

const width = 640
const height = 480
const bg_rect = draw.Rect(24, 24, 592, 432)

fn bgimage() -> imagelayer.ImageLayer {
    imagelayer.from_source(
      bg_rect.w, bg_rect.h,
      Asset("panel"),
      rect(0, 0, 240, 180)
    )
}

fn panel() -> imagelayer.ImageLayer {
    imagelayer.empty(width, height)
    |> imagelayer.fill(draw.silver)
    |> imagelayer.paste(bgimage(), draw.pos(bg_rect.left, bg_rect.top))
}

fn icon() -> imagelayer.ImageLayer {
    imagelayer.from_source(32, 32, Asset("icon"), rect(0, 0, 32, 32))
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
  let draw.Rect(left, top, w, h) = bg_rect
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


// 先铺背景，再画处于当前位置的图标
pub fn render(model: Model) -> Scene {
  panel()
  |> imagelayer.paste(icon(), draw.pos(model.x, model.y))
  |> imagelayer.draw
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
