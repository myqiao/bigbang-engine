package common

import java.awt.Image
import java.awt.image.BufferedImage
import javax.imageio.ImageIO

/* 图片资源：按路径读取原图，并按指定宽高缩放
 *
 * 用法：
 * val picture = Picture("/ex01/image1.png")
 * val img = picture.toImage()          // 原图
 * val scaled = picture.scale(160, 96)  // 缩放后的新位图
 */

class Picture(private val path: String) {
    // 从 classpath 读取图片原图
    fun toImage(): BufferedImage =
        ImageIO.read(Picture::class.java.getResource(path)) ?: error("资源缺失：$path")

    // 把图片缩放到指定宽高后返回新位图
    fun scale(width: Int, height: Int): BufferedImage = run {
        val scaled = BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB)
        val g = scaled.createGraphics()
        g.drawImage(toImage().getScaledInstance(width, height, Image.SCALE_SMOOTH), 0, 0, null)
        g.dispose()
        scaled
    }
}
