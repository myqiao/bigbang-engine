//// 舞台：按行列排好的图样编号，铺成整幅画面
////
//// 舞台只管编号怎么排，贴图交给图样表；编号按行从左往右数，每行长度相同

import engine/draw
import engine/scene
import engine/tilesheet
import gleam/list

/// 舞台：按行排好的图样编号
pub type Stage {
  Stage(data: List(List(Int)))
}

/// 用按行排好的图样编号造一张舞台
pub fn create(data: List(List(Int))) -> Stage {
  Stage(data)
}

/// 舞台的横向图样数，空舞台按 0 算
pub fn columns(stage: Stage) -> Int {
  case list.first(stage.data) {
    Ok(row) -> list.length(row)
    Error(_) -> 0
  }
}

/// 舞台的纵向图样数
pub fn rows(stage: Stage) -> Int {
  list.length(stage.data)
}

/// 舞台铺成画面后的像素尺寸
pub fn size(stage: Stage, tile_size: Int) -> draw.Size {
  draw.size(columns(stage) * tile_size, rows(stage) * tile_size)
}

/// 序号为 index 的格子左上角的像素位置
pub fn position(stage: Stage, index: Int, tile_size: Int) -> draw.Position {
  let column_count = columns(stage)
  draw.pos(
    index % column_count * tile_size,
    index / column_count * tile_size,
  )
}

/// 把舞台铺成一幅画面：编号按行排开，逐个交给图样表贴成一笔
pub fn to_scene(stage: Stage, sheet: tilesheet.TileSheet) -> scene.Scene {
  stage.data
  |> list.flatten
  |> list.index_map(fn(tile_id, index) {
    tilesheet.tile(sheet, tile_id, position(stage, index, sheet.tile_size))
  })
}

/// 把舞台连同图样表包成一张离屏位图
pub fn to_bitmap(stage: Stage, sheet: tilesheet.TileSheet) -> draw.Source {
  draw.Bitmap(size(stage, sheet.tile_size), to_scene(stage, sheet))
}
