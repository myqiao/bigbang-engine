//// 例 1：图标弹跳，图标在底板范围内移动，碰到边缘就反弹
//// 运行：打开 index.html?ex=ex01

import engine.{Background, Form, launch}
import engine/draw.{type Draw}
import gleam/option.{None}

// ==================== 尺寸常量 ====================

// 画布的宽和高（像素）
pub const width = 640

pub const height = 480

// 底板的位置和尺寸（像素）：横坐标、纵坐标、宽、高，在画布上居中
pub const panel = #(24, 24, 592, 432)

// 底板原图的宽和高（像素），显示时拉伸到底板的尺寸
const panel_image = #(240, 180)

// 图标的边长（像素），图标是正方形
pub const icon_size = 32

// 状态：图标左上角的位置和每拍移动的方向
pub type Model {
  Model(x: Int, y: Int, x_add: Int, y_add: Int)
}

// ==================== 游戏循环 ====================

// 每拍先按图标所在位置调整移动方向，再把图标移动一步
pub fn update(model: Model) -> Model {
  let #(left, top, panel_width, panel_height) = panel
  let x_add = bounce(model.x, model.x_add, left, left + panel_width - icon_size)
  let y_add = bounce(model.y, model.y_add, top, top + panel_height - icon_size)
  Model(model.x + x_add, model.y + y_add, x_add, y_add)
}

// 图标左上角到达 low 时改成正向，到达 high 时改成反向，其余情况保持原方向
fn bounce(position: Int, direction: Int, low: Int, high: Int) -> Int {
  case position <= low, position >= high {
    True, _ -> 1
    _, True -> -1
    _, _ -> direction
  }
}

// 先画底板，再画处于当前位置的图标
pub fn render(model: Model) -> List(Draw) {
  let #(left, top, panel_width, panel_height) = panel
  let #(image_width, image_height) = panel_image
  [
    draw.Stretch(draw.Asset("panel"), draw.whole(image_width, image_height), #(
      left,
      top,
      panel_width,
      panel_height,
    )),
    draw.Copy(
      draw.SrcCopy,
      draw.Asset("icon"),
      draw.whole(icon_size, icon_size),
      #(model.x, model.y),
    ),
  ]
}

// ==================== 运行入口 ====================

pub fn main() {
  launch(
    Form(
      title: "例 1：图标弹跳",
      background: Background(width, height, draw.silver),
      interval: 50,
      init: Model(320, 240, 1, 1),
      update: update,
      render: render,
      on_key: None,
      on_mouse: None,
      hint: "",
      assets: [
        #("panel", "assets/ex01/image1.png"),
        #("icon", "assets/ex01/image2.png"),
      ],
    ),
  )
}
