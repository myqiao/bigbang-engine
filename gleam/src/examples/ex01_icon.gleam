//// 例 1：图标弹跳，图标在底板范围内移动，碰到边缘就反弹
//// 运行：打开 index.html?ex=ex01

import engine.{Form, launch}
import engine/draw.{Asset, rect}
import engine/imagelayer.{type ImageLayer, empty, fill, from_source, paste}
import engine/scene.{type Scene}
import gleam/option.{None}

// ==================== 尺寸常量 ====================

// 画布宽高
const width = 640
const height = 480

// 图标的边长（像素），图标是正方形
pub const icon_size = 32

// 底板在画布中的位置和大小
const bg_rect = draw.Rect(24, 24, 592, 432)

// 例 1 的静态层：底板和图标
type Assets {
  Assets(panel: ImageLayer, icon: ImageLayer)
}

// 预先造好底板和图标，渲染时只贴图标
fn assets() -> Assets {
  let draw.Rect(left, top, w, h) = bg_rect

  // 底板层按 bg_rect 的尺寸拉伸图源
  let bg = from_source(w, h, Asset("panel"), rect(0, 0, 240, 180))

  let panel =
    empty(width, height)
    |> fill(draw.silver)
    |> paste(bg, draw.pos(left, top))

  let icon =
    from_source(
      icon_size,
      icon_size,
      Asset("icon"),
      rect(0, 0, icon_size, icon_size),
    )
  Assets(panel, icon)
}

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

// 造一次静态层，返回每帧只贴图标的渲染函数
pub fn renderer() -> fn(Model) -> Scene {
  let Assets(panel, icon) = assets()
  fn(model: Model) -> Scene {
    // 每帧把图标贴到当前坐标
    panel
    |> paste(icon, draw.pos(model.x, model.y))
    |> imagelayer.draw
  }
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
      render: renderer(),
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
