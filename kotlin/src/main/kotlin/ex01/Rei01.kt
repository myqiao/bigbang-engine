package ex01

import common.Background
import common.FormConfig
import common.launch
import common.loadImage
import common.scaleTo
import java.awt.Color
import java.awt.Dimension
import java.awt.Graphics2D
import java.awt.Rectangle

/**
 * 例题 1：图标弹跳（原书 Rei_01）
 *
 * 原书参数（自二进制 DFM 还原）：TTimer Interval=50；背景 Stretch=True 拉伸到 592x432 居中；
 * 图标 32x32 初始在窗体中央。
 * 原书用全局变量 Xadd/Yadd 与 TImage 元件；这里把"图标位置 + 移动方向"建模成不可变状态
 * Bounce：update 纯函数推进，render 纯函数渲染，两个函数都挂在 FormConfig 上，launch 驱动循环。
 */

// —— 状态：图标位置与移动方向（对应原书 Left/Top 与全局变量 Xadd/Yadd）——
data class Bounce(val x: Int, val y: Int, val xAdd: Int, val yAdd: Int)

// 几何（来自 DFM）：640x480 客户区里背景 592x432 居中 => 偏移 (24, 24)；图标 32x32
private val bg = Rectangle(24, 24, 592, 432)
private val iconSize = Dimension(32, 32)

// 对应原书元件 Image1 与 Image2：背景 Stretch=True 拉伸一次缓存；icon 会动，保持原始尺寸
private val background = scaleTo(loadImage("/ex01/image1.png"), bg.width, bg.height)
private val icon = loadImage("/ex01/image2.png")

/** 单轴碰壁方向：触到下壁返回 1，触到上壁返回 -1，否则保持原方向 dir。 */
private fun delta(pos: Int, size: Int, wallLow: Int, wallHigh: Int, dir: Int): Int = when {
    pos <= wallLow -> 1
    pos + size >= wallHigh -> -1
    else -> dir
}

/** 状态推进：碰壁反向，否则保持方向。对应原书 Timer1Timer 的计算部分。 */
fun update(s: Bounce): Bounce {
    val xAdd = delta(s.x, iconSize.width, bg.x, bg.x + bg.width, s.xAdd)
    val yAdd = delta(s.y, iconSize.height, bg.y, bg.y + bg.height, s.yAdd)
    return Bounce(s.x + xAdd, s.y + yAdd, xAdd, yAdd)
}

/** 画面渲染：贴已拉伸的背景（静态层，启动时已合成），再在状态位置画图标（动态层，每帧画）。 */
fun render(g: Graphics2D, s: Bounce) {
    g.drawImage(background, bg.x, bg.y, null)
    g.drawImage(icon, s.x, s.y, iconSize.width, iconSize.height, null)
}

fun main() {
    launch(FormConfig(
        title = "例 1：图标弹跳",
        // 原书 Form 640x480 按客户区处理（DFM 未设窗体色，这里用黑底）
        background = Background(640, 480, Color.BLACK),
        interval = 50,
        initial = Bounce(x = 320, y = 240, xAdd = 1, yAdd = 1),
        update = ::update,
        render = ::render,
    ))
}
