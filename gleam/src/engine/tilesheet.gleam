//// 图样表：一张按行列排好的图，按图样编号取出其中的一小格
////
//// 编号从左上角开始，按行从左往右数，每行 columns 格
//// 表上每格宽 tile_w 高 tile_h，例题只管给编号，不必自己算行列

import engine/draw
import engine/scene

/// 图样表：图源、每行的格数、每格的长宽
pub type TileSheet {
  TileSheet(source: draw.Source, columns: Int, tile_w: Int, tile_h: Int)
}

/// 用图源 source 造一张图样表：每行 columns 格，每格宽 tile_w 高 tile_h
pub fn create(
  source: draw.Source,
  columns: Int,
  tile_w: Int,
  tile_h: Int,
) -> TileSheet {
  TileSheet(source: source, columns: columns, tile_w: tile_w, tile_h: tile_h)
}

/// 编号为 tile_id 的图样在图样表上的位置
pub fn rect(sheet: TileSheet, tile_id: Int) -> draw.Rect {
  let col = tile_id % sheet.columns
  let row = tile_id / sheet.columns
  draw.rect(col * sheet.tile_w, row * sheet.tile_h, sheet.tile_w, sheet.tile_h)
}

/// 把编号为 tile_id 的图样原样贴到画布上的 to 处
pub fn copy(
  scene: scene.Scene,
  sheet: TileSheet,
  tile_id: Int,
  to: draw.Position,
) -> scene.Scene {
  scene |> scene.copy(sheet.source, to, rect(sheet, tile_id))
}

/// 把编号为 tile_id 的图样贴到画布上的 to 处，按合成模式 op 与画面上已有的像素合并
pub fn copy_with(
  scene: scene.Scene,
  op: draw.RasterOp,
  sheet: TileSheet,
  tile_id: Int,
  to: draw.Position,
) -> scene.Scene {
  scene |> scene.copy_with(op, sheet.source, to, rect(sheet, tile_id))
}
