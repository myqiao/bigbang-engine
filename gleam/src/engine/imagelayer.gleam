//// 图像层：固定尺寸的画面，按顺序往上叠加绘制动作
////
//// 每次操作返回新的层，先调用的内容在下，后调用的内容在上

import engine/draw
import engine/scene

/// 图像层：宽、高和已经画上去的内容
pub type ImageLayer {
  ImageLayer(width: Int, height: Int, scene: scene.Scene)
}

/// 造一个指定宽高的空层
pub fn empty(width: Int, height: Int) -> ImageLayer {
  ImageLayer(width, height, scene.empty())
}

/// 从图源的 from 区域拉伸出一个指定宽高的层
pub fn from_source(
  w: Int,
  h: Int,
  source: draw.Source,
  from: draw.Rect,
) -> ImageLayer {
  let steps =
    scene.stretch(scene.empty(), source, draw.rect(0, 0, w, h), from)
  ImageLayer(w, h, steps)
}

/// 层的像素尺寸
pub fn size(layer: ImageLayer) -> draw.Size {
  draw.size(layer.width, layer.height)
}

/// 层覆盖的矩形，从左上角起
pub fn rect(layer: ImageLayer) -> draw.Rect {
  draw.rect(0, 0, layer.width, layer.height)
}

/// 清空层上已有的内容
pub fn clear(layer: ImageLayer) -> ImageLayer {
  ImageLayer(..layer, scene: scene.empty())
}

// ==================== 往层上画 ====================

/// 用纯色铺满整层，追加在已有内容之后
pub fn fill(layer: ImageLayer, colour: draw.Colour) -> ImageLayer {
  let steps = scene.fill(layer.scene, rect(layer), draw.Solid(colour))
  ImageLayer(..layer, scene: steps)
}

/// 一次性把图源的一块按原尺寸贴到层内 to 处
pub fn blit(
  layer: ImageLayer,
  source: draw.Source,
  to: draw.Position,
  from: draw.Rect,
) -> ImageLayer {
  let steps = scene.copy(layer.scene, source, to, from)
  ImageLayer(..layer, scene: steps)
}

/// 把整层拉伸到指定矩形的大小，矩形的位置不参与
pub fn stretch(layer: ImageLayer, to: draw.Rect) -> ImageLayer {
  let source = to_bitmap(layer)
  let target = draw.rect(0, 0, to.w, to.h)
  let steps = scene.stretch(scene.empty(), source, target, rect(layer))
  ImageLayer(to.w, to.h, steps)
}

// ==================== 图像处理 ====================

/// 制作黑白遮罩：白色像素变黑，其余像素变白
pub fn mask(layer: ImageLayer) -> ImageLayer {
  let source = to_bitmap(layer)
  let whole = rect(layer)
  let mask_source =
    scene.bitmap(
      size(layer),
      scene.empty()
      |> scene.copy(source, draw.pos(0, 0), whole)
      |> scene.recolour(source, draw.pos(0, 0), whole, draw.white, draw.black)
      |> scene.copy_with(draw.MergePaint, source, draw.pos(0, 0), whole),
    )
  ImageLayer(
    ..layer,
    scene: scene.copy(scene.empty(), mask_source, draw.pos(0, 0), whole),
  )
}

/// 把层里所有 key 颜色的像素换成 colour
pub fn recolour(
  layer: ImageLayer,
  key: draw.Colour,
  colour: draw.Colour,
) -> ImageLayer {
  let source = to_bitmap(layer)
  let steps =
    scene.recolour(
      scene.empty(),
      source,
      draw.pos(0, 0),
      rect(layer),
      key,
      colour,
    )
  ImageLayer(..layer, scene: steps)
}

/// 把层里所有不是 key 颜色的像素换成 colour
pub fn recolour_except(
  layer: ImageLayer,
  key: draw.Colour,
  colour: draw.Colour,
) -> ImageLayer {
  let source = to_bitmap(layer)
  let steps =
    scene.recolour_except(
      scene.empty(),
      source,
      draw.pos(0, 0),
      rect(layer),
      key,
      colour,
    )
  ImageLayer(..layer, scene: steps)
}

// ==================== 像素运算 ====================

/// 底层与另一层逐像素按位与，结果尺寸取底层
pub fn and(base: ImageLayer, other: ImageLayer) -> ImageLayer {
  bitwise(base, other, draw.SrcAnd)
}

/// 底层与另一层逐像素按位或
pub fn or(base: ImageLayer, other: ImageLayer) -> ImageLayer {
  bitwise(base, other, draw.SrcPaint)
}

/// 底层与另一层逐像素按位异或
pub fn xor(base: ImageLayer, other: ImageLayer) -> ImageLayer {
  bitwise(base, other, draw.SrcInvert)
}

/// 另一层与底层的反码相与，底层被另一层擦除
pub fn erase(base: ImageLayer, other: ImageLayer) -> ImageLayer {
  bitwise(base, other, draw.SrcErase)
}

/// 底层与另一层的反码相或
pub fn merge_paint(base: ImageLayer, other: ImageLayer) -> ImageLayer {
  bitwise(base, other, draw.MergePaint)
}

// 把底层的整幅内容和另一层按合成模式叠起来
fn bitwise(
  base: ImageLayer,
  other: ImageLayer,
  op: draw.RasterOp,
) -> ImageLayer {
  let steps =
    scene.empty()
    |> scene.copy(to_bitmap(base), draw.pos(0, 0), rect(base))
    |> scene.copy_with(op, to_bitmap(other), draw.pos(0, 0), rect(other))
  ImageLayer(..base, scene: steps)
}

// ==================== 复制与粘贴 ====================

/// 从层里复制一块，得到一个独立的小层
pub fn copy(layer: ImageLayer, from: draw.Rect) -> ImageLayer {
  let source = to_bitmap(layer)
  let steps = scene.copy(scene.empty(), source, draw.pos(0, 0), from)
  ImageLayer(from.w, from.h, steps)
}

/// 把子层整体贴到父层的 at 处，追加在父层已有内容之后
pub fn paste(
  parent: ImageLayer,
  child: ImageLayer,
  at: draw.Position,
) -> ImageLayer {
  let steps = scene.paste(parent.scene, scene.shift(child.scene, at))
  ImageLayer(..parent, scene: steps)
}

// ==================== 取出内容 ====================

/// 把层的内容画成同尺寸的离屏位图，超出层范围的部分会被裁掉
pub fn to_bitmap(layer: ImageLayer) -> draw.Source {
  scene.bitmap(size(layer), layer.scene)
}

/// 层里已经画好的内容
pub fn draw(layer: ImageLayer) -> scene.Scene {
  layer.scene
}
