package common

import java.awt.Image
import javax.imageio.ImageIO

/** 从 classpath 读取图片（资源在 src/main/resources/exNN/ 下，路径以 /exNN/ 开头）。 */
fun loadImage(path: String): Image =
    ImageIO.read(FormConfig::class.java.getResource(path)) ?: error("资源缺失：$path")

/** 对应 Delphi TImage 的 Stretch=True：拉伸到指定尺寸。背景这类静态层宜启动时拉伸一次缓存，避免每帧缩放。 */
fun scaleTo(img: Image, w: Int, h: Int): Image =
    img.getScaledInstance(w, h, Image.SCALE_SMOOTH)
