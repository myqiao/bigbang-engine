//// 舞台：按行列排好的图样编号，铺成整幅画面
////
//// 舞台只管编号怎么排，贴图交给图样表；编号按行从左往右数，每行长度相同

import engine/draw
import engine/scene
import engine/tilesheet.{type TileSheet}
import gleam/list

/// 舞台：按行排好的图样编号
pub type Stage {
  Stage(columns: Int, rows: Int)
}

/// 舞台铺成画面后的像素尺寸
pub fn size(stage: Stage, sheet: TileSheet) -> draw.Size {
  draw.size(stage.columns * sheet.tile_size, stage.rows * sheet.tile_size)
}

/// 序号为 index 的格子左上角的像素位置
pub fn position(stage: Stage, index: Int, sheet: TileSheet) -> draw.Position {
  draw.pos(
    index % stage.columns * sheet.tile_size,
    index / stage.columns * sheet.tile_size,
  )
}

/// 把舞台铺成一幅画面：编号按行排开，逐个交给图样表贴成一笔
pub fn to_scene(stage: Stage, data: List(Int), sheet: TileSheet) -> scene.Scene {
  data
  |> list.index_map(fn(tile_id, index) {
    tilesheet.tile(sheet, tile_id, position(stage, index, sheet))
  })
}
