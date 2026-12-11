//// 图块层：按行列排好的图样编号，铺成一幅画面
////
//// 图块层只管编号怎么排，贴图交给图样表；编号按行从左往右数，每行长度相同

import engine/draw
import engine/imagelayer
import engine/tilesheet.{type TileSheet}
import gleam/list

/// 图块层：列数、行数和图样表
pub type TileLayer {
  TileLayer(columns: Int, rows: Int, sheet: TileSheet)
}

/// 图块层铺成画面后的像素尺寸
pub fn size(layer: TileLayer) -> draw.Size {
  let sheet = layer.sheet
  draw.size(layer.columns * sheet.tile_size, layer.rows * sheet.tile_size)
}

/// 序号为 index 的格子左上角的像素位置
pub fn position(layer: TileLayer, index: Int) -> draw.Position {
  let sheet = layer.sheet
  draw.pos(
    index % layer.columns * sheet.tile_size,
    index / layer.columns * sheet.tile_size,
  )
}

/// 把图块层铺成图像层：编号按行排开，逐个交给图样表贴成一笔
pub fn to_imagelayer(
  layer: TileLayer,
  data: List(Int),
) -> imagelayer.ImageLayer {
  let sheet = layer.sheet
  let layer_size = size(layer)
  let steps =
    data
    |> list.index_map(fn(tile_id, index) {
      tilesheet.tile(sheet, tile_id, position(layer, index))
    })
  imagelayer.ImageLayer(layer_size.w, layer_size.h, steps)
}

/// 把图块层铺成图像层：每个格子的编号由取值函数按列号、行号算出来
pub fn to_imagelayer_with(
  layer: TileLayer,
  tile_id_at: fn(Int, Int) -> Int,
) -> imagelayer.ImageLayer {
  let data =
    range(0, layer.rows * layer.columns)
    |> list.map(fn(index) {
      tile_id_at(index % layer.columns, index / layer.columns)
    })
  to_imagelayer(layer, data)
}

// 从 from 开始每次加一，到 to 之前停下，返回这一串整数
fn range(from: Int, to: Int) -> List(Int) {
  case from < to {
    True -> [from, ..range(from + 1, to)]
    False -> []
  }
}
