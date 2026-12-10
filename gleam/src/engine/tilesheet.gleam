//// 图样表：一张按行列排好的图，按图样编号取出其中的一小格
////
//// 编号从左上角开始，按行从左往右数，每行 columns 格
//// 表上每格边长 tile_size，例题只管给编号，不必自己算行列

import engine/draw

/// 图样表：图源、每行的格数、每格的边长
pub type TileSheet {
  TileSheet(source: draw.Source, columns: Int, tile_size: Int)
}

/// 用图源 source 造一张图样表：每行 columns 格，每格边长 tile_size
pub fn create(source: draw.Source, columns: Int, tile_size: Int) -> TileSheet {
  TileSheet(source: source, columns: columns, tile_size: tile_size)
}

/// 编号为 tile_id 的图样在图样表上的位置
pub fn rect(sheet: TileSheet, tile_id: Int) -> draw.Rect {
  let col = tile_id % sheet.columns
  let row = tile_id / sheet.columns
  let size = sheet.tile_size
  draw.rect(col * size, row * size, size, size)
}

/// 编号为 tile_id 的图样贴到画布上 to 处的那一笔；编号 0 是空格，返回空笔
pub fn tile(sheet: TileSheet, tile_id: Int, to: draw.Position) -> draw.Draw {
  case tile_id {
    0 -> draw.Empty
    _ -> draw.Copy(draw.SrcCopy, sheet.source, to, rect(sheet, tile_id))
  }
}

/// 编号为 tile_id 的图样贴到画布上 to 处、按合成模式 op 合并的那一笔；编号 0 返回空笔
pub fn tile_with(
  op: draw.RasterOp,
  sheet: TileSheet,
  tile_id: Int,
  to: draw.Position,
) -> draw.Draw {
  case tile_id {
    0 -> draw.Empty
    _ -> draw.Copy(op, sheet.source, to, rect(sheet, tile_id))
  }
}
