package examples

import common.Background
import common.FormConfig
import common.launch
import common.loadImage
import common.scaleTo
import java.awt.Color
import java.awt.Graphics2D

/**
 * 例 1：图标弹跳——图标在背景区域内移动，碰到边界反向。
 */

/** 状态：图标的位置与方向。 */
data class State(val x: Int, val y: Int, val dx: Int, val dy: Int)

// 客户区尺寸
private const val WIDTH = 640
private const val HEIGHT = 480
// 背景与客户区边缘的间距
private const val MARGIN = 24
// 图标边长
private const val ICON_SIZE = 32

// 背景图片，拉伸到背景指定大小
private val bgImage = run {
    val w = WIDTH - 2 * MARGIN
    val h = HEIGHT - 2 * MARGIN
    scaleTo(loadImage("/ex01/image1.png"), w, h)
}

// 图标图片，保持原始尺寸
private val icon = loadImage("/ex01/image2.png")

/** 触到边界返回反向，否则保持原方向 direction。 */
private fun bounce(position: Int, direction: Int, low: Int, high: Int, size: Int): Int = when {
    position <= low -> 1
    position + size >= high -> -1
    else -> direction
}

/** 更新状态：图标碰壁反向，否则保持方向。 */
private fun update(s: State): State {
    val dx = bounce(s.x, s.dx, MARGIN, WIDTH - MARGIN, ICON_SIZE)
    val dy = bounce(s.y, s.dy, MARGIN, HEIGHT - MARGIN, ICON_SIZE)
    return State(s.x + dx, s.y + dy, dx, dy)
}

/** 画面渲染：贴已拉伸的背景（静态层），再在当前位置画图标（动态层）。 */
private fun render(g: Graphics2D, s: State) {
    g.drawImage(bgImage, MARGIN, MARGIN, null)
    g.drawImage(icon, s.x, s.y, ICON_SIZE, ICON_SIZE, null)
}

fun main() {
    // 初始状态：图标在窗体中央，每步向右向下各走 1 像素
    val init = run {
        val x = WIDTH / 2 - ICON_SIZE / 2
        val y = HEIGHT / 2 - ICON_SIZE / 2
        State(x, y, 1, 1)
    }
    launch(FormConfig(
        title = "例 1：图标弹跳",
        background = Background(WIDTH, HEIGHT, Color.BLACK),
        interval = 50,
        init = init,
        update = ::update,
        render = ::render,
    ))
}
