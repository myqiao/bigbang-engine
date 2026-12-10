//// 图样表测试：编号换算成表上的位置、贴图指令

import engine/draw
import engine/tilesheet

// 每行 16 格、每格 16×16：0 号在左上角，7 号在第一行第七格，18 号在第二行第三格
pub fn rect_test() {
  let sheet = tilesheet.create(draw.Asset("tiles"), 16, 16)
  assert tilesheet.rect(sheet, 0) == draw.Rect(0, 0, 16, 16)
  assert tilesheet.rect(sheet, 7) == draw.Rect(112, 0, 16, 16)
  assert tilesheet.rect(sheet, 18) == draw.Rect(32, 16, 16, 16)
}

// 贴图：原样贴是 SrcCopy，指定合成模式时指令里的模式随之变化
pub fn tile_test() {
  let sheet = tilesheet.create(draw.Asset("tiles"), 16, 16)
  assert tilesheet.tile(sheet, 7, draw.pos(16, 32))
    == draw.Copy(
      draw.SrcCopy,
      draw.Asset("tiles"),
      draw.Position(16, 32),
      draw.Rect(112, 0, 16, 16),
    )
  assert tilesheet.tile_with(draw.SrcAnd, sheet, 7, draw.pos(16, 32))
    == draw.Copy(
      draw.SrcAnd,
      draw.Asset("tiles"),
      draw.Position(16, 32),
      draw.Rect(112, 0, 16, 16),
    )
  assert tilesheet.tile(sheet, 0, draw.pos(16, 32)) == draw.Empty
  assert tilesheet.tile_with(draw.SrcAnd, sheet, 0, draw.pos(16, 32)) == draw.Empty
}
