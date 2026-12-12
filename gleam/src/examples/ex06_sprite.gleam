//// 例 6：角色的重叠显示与多方向移动，三个复合图案在背景上按各自的方向移动
//// 运行：打开 index.html?ex=ex06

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

// 角色的边长（像素），四块图样排成两列两行，边长是两个图样
const sprite_size = 32

// 每拍的间隔（毫秒）
const interval = 20

// ==================== 移动常量 ====================

// 角色左上角的起始横坐标与纵坐标（像素），三个角色都从这里出发
const start_x = 279
const start_y = 199

// 角色整体走出左边或上边之后的判定坐标
const outside = -31

// ==================== 状态 ====================

// 角色：一块由四块图样拼成的小图，按像素移动
pub type Sprite {
  Sprite(
    // 左上角的横坐标（像素）
    x: Int,
    // 左上角的纵坐标（像素）
    y: Int,
    // 移动编号：0 停住，1 向右，2 向上，3 向左，4 向下
    move: Int,
    // 左上角那块图样的编号，其余三块依次向右、向下排开
    tile: Int,
  )
}

// 状态：舞台上的三个角色
pub type Model {
  Model(
    // 按绘制次序排开的三个角色，后面的叠在前面的上面
    sprites: List(Sprite),
  )
}

// 初始状态：三个角色叠在舞台中央，从静止、向右、向上开始
pub fn init() -> Model {
  Model([
    // 黑色圆脸：停在原地
    Sprite(start_x, start_y, 0, 24),
    // 粉色笑脸：从向右开始绕一圈
    Sprite(start_x, start_y, 1, 28),
    // 绿色怪物：从向上开始绕一圈
    Sprite(start_x, start_y, 2, 32),
  ])
}

// ==================== 游戏循环 ====================

// 每拍让三个角色各走一步
pub fn update(model: Model) -> Model {
  Model(list.map(model.sprites, step))
}

// 按移动编号走一步，走出边界后回到起点并换成下一个方向
fn step(sprite: Sprite) -> Sprite {
  let draw.Size(width, height) = tilelayer.size(stage)
  case sprite.move {
    // 停住：一直留在原地
    0 -> sprite
    // 向右一像素，越过右端后回到起点改向上
    1 -> {
      let x = sprite.x + 1
      case x > width {
        True -> Sprite(..sprite, x: start_x, move: 2)
        False -> Sprite(..sprite, x: x)
      }
    }
    // 向上两像素，越过上端后回到起点改向左
    2 -> {
      let y = sprite.y - 2
      case y < outside {
        True -> Sprite(..sprite, y: start_y, move: 3)
        False -> Sprite(..sprite, y: y)
      }
    }
    // 向左三像素，越过左端后回到起点改向下
    3 -> {
      let x = sprite.x - 3
      case x < outside {
        True -> Sprite(..sprite, x: start_x, move: 4)
        False -> Sprite(..sprite, x: x)
      }
    }
    // 向下四像素，越过下端后回到起点改向右
    _ -> {
      let y = sprite.y + 4
      case y > height {
        True -> Sprite(..sprite, y: start_y, move: 1)
        False -> Sprite(..sprite, y: y)
      }
    }
  }
}

// ==================== 画面 ====================

// 背景的图样编号：外围用 14 号，中圈用 12 号，中心用 7 号
fn backdrop_tile(col: Int, row: Int) -> Int {
  case col < 14 || col > 22 || row < 9 || row > 17 {
    True -> 14
    False ->
      case col < 16 || col > 20 || row < 11 || row > 15 {
        True -> 12
        False -> 7
      }
  }
}

// 背景：按编号铺满整个舞台，角色走后由它补上空出的位置
fn backdrop() -> imagelayer.ImageLayer {
  tilelayer.to_imagelayer_with(stage, backdrop_tile)
}

// 角色的四块图样：从左上角那块起排成两列两行
fn sprite_layer(sprite: Sprite) -> imagelayer.ImageLayer {
  let draw.Rect(left, top, _, _) = tilesheet.rect(sheet, sprite.tile)
  imagelayer.from_source(
    sprite_size,
    sprite_size,
    sheet.source,
    draw.rect(left, top, sprite_size, sprite_size),
  )
}

// 把一个角色叠到画面上，图样里白色的地方保留画面原样
// 先贴白色轮廓，再用图样相与，内容按原色留下，白色底下的画面不动
fn paint(canvas: imagelayer.ImageLayer, sprite: Sprite) -> imagelayer.ImageLayer {
  let area = draw.rect(sprite.x, sprite.y, sprite_size, sprite_size)
  let picture = sprite_layer(sprite)
  let region =
    imagelayer.copy(canvas, area)
    |> imagelayer.or(imagelayer.mask(picture))
    |> imagelayer.and(picture)
  imagelayer.paste(canvas, region, draw.pos(sprite.x, sprite.y))
}

// 画面：先铺背景，再把三个角色依次贴上去
pub fn render(model: Model) -> scene.Scene {
  model.sprites
  |> list.fold(backdrop(), paint)
  |> imagelayer.draw
}

// ==================== 运行入口 ====================

pub fn main() {
  let draw.Size(width, height) = tilelayer.size(stage)
  launch(
    Form(
      title: "例 6：角色的重叠显示与多方向移动",
      background: #(width, height, draw.black),
      interval: interval,
      init: init(),
      update: update,
      render: render,
      on_key: None,
      on_mouse: None,
      hint: "三个角色按各自的方向在背景上移动",
      assets: [#("tiles", "assets/ex06/pat-sample.bmp")],
    ),
  )
}
