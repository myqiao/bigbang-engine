package common

import java.awt.Color
import java.awt.Graphics2D
import java.awt.Image
import java.awt.Rectangle
import java.awt.image.BufferedImage
import java.awt.image.ImageObserver
import javax.imageio.ImageIO

// 从 classpath 读取图片，路径以 /exNN/ 开头
fun loadImage(path: String): BufferedImage =
    ImageIO.read(FormConfig::class.java.getResource(path)) ?: error("资源缺失：$path")

// 把图像拉伸到指定尺寸
fun scaleTo(img: Image, w: Int, h: Int): Image =
    img.getScaledInstance(w, h, Image.SCALE_SMOOTH)

// 按目标矩形与源矩形贴图
fun Graphics2D.drawImage(img: Image, dest: Rectangle, source: Rectangle, observer: ImageObserver? = null) =
    drawImage(
        img,
        dest.x, dest.y, dest.x + dest.width, dest.y + dest.height,
        source.x, source.y, source.x + source.width, source.y + source.height,
        observer,
    )

// 复制为一张同尺寸的新位图，不保留透明度
fun BufferedImage.copy(): BufferedImage = run {
    val img = BufferedImage(width, height, BufferedImage.TYPE_INT_RGB)
    val g = img.createGraphics()
    g.drawImage(this, 0, 0, null)
    g.dispose()
    img
}

// 生成内容掩码：色键像素涂黑，其余像素涂白
fun BufferedImage.toMask(keyColor: Color): BufferedImage = run {
    // 颜色值的高 8 位是透明度，截掉后只比较颜色
    val key = keyColor.rgb and 0xFFFFFF
    val mask = BufferedImage(width, height, BufferedImage.TYPE_INT_RGB)
    for (y in 0 until height)
        for (x in 0 until width) {
            val hit = getRGB(x, y) and 0xFFFFFF == key
            mask.setRGB(x, y, if (hit) Color.BLACK.rgb else Color.WHITE.rgb)
        }
    mask
}

// 把位图的源区域贴到画布的目标区域，色键像素改用填充色
// 两区域尺寸不同时按比例缩放
fun Graphics2D.brushCopy(dest: Rectangle, img: BufferedImage, source: Rectangle, fromColor: Color, toColor: Color) {
    // 色键同样截掉透明度，只比较颜色
    val from = fromColor.rgb and 0xFFFFFF
    val to = toColor.rgb
    // 先合成一张与源区域等大的成品图
    val patch = BufferedImage(source.width, source.height, BufferedImage.TYPE_INT_RGB)
    for (y in 0 until source.height)
        for (x in 0 until source.width) {
            // 去掉源像素高位的透明度
            val pixel = img.getRGB(source.x + x, source.y + y) and 0xFFFFFF
            // 命中色键的像素换成填充色，其余保留原色
            patch.setRGB(x, y, if (pixel == from) to else pixel)
        }
    // 成品图按目标区域的大小贴回画布
    drawImage(patch, dest, Rectangle(0, 0, source.width, source.height))
}

// 目标区域与源区域重合时的简写
fun Graphics2D.brushCopy(img: BufferedImage, rect: Rectangle, fromColor: Color, toColor: Color) =
    brushCopy(rect, img, rect, fromColor, toColor)

// 把源图的源区域逐像素经 op 合成到自身的区域
// 两区域尺寸不同时按最近邻取样
fun BufferedImage.copyRect(area: Rectangle, src: BufferedImage, source: Rectangle, op: (Int, Int) -> Int) {
    for (y in 0 until area.height) {
        // 目标像素纵向映射到源区域的对应行
        val sy = source.y + y * source.height / area.height
        for (x in 0 until area.width) {
            // 目标像素横向映射到源区域的对应列
            val sx = source.x + x * source.width / area.width
            val base = getRGB(area.x + x, area.y + y)
            setRGB(area.x + x, area.y + y, op(base, src.getRGB(sx, sy)))
        }
    }
}
