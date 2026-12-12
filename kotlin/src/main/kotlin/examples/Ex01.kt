package examples

import common.Background
import common.FormConfig
import common.Picture
import common.launch
import java.awt.Color
import java.awt.Graphics2D

/* 例 1：图标弹跳，图标在背景区域内移动，碰到边界反向
 *
 * 运行：gradle ex01
 */

// 状态：图标的位置与方向
data class State(val x: Int, val y: Int, val dx: Int, val dy: Int)

// ==================== 尺寸常量 ====================
private const val WIDTH = 640     // 客户区宽度（像素）
private const val HEIGHT = 480    // 客户区高度（像素）
private const val MARGIN = 24     // 背景与客户区边缘的间距（像素）
private const val ICON_SIZE = 32  // 图标边长（像素）

// ==================== 图像资源 ====================

// 背景图片：拉伸到背景区域大小
private val bgImage = run {
    val w = WIDTH - 2 * MARGIN
    val h = HEIGHT - 2 * MARGIN
    Picture("/ex01/image1.png").scale(w, h)
}

// 图标图片：保持原始尺寸
private val icon = Picture("/ex01/image2.png").toImage()

// ==================== 游戏循环 ====================

// 计算单个方向的移动量：触到边界反向，否则保持原方向
private fun bounce(position: Int, direction: Int, low: Int, high: Int, size: Int): Int = when {
    position <= low -> 1
    position + size >= high -> -1
    else -> direction
}

// 图标前进一步：碰壁反向，否则保持方向
private fun update(s: State): State {
    val dx = bounce(s.x, s.dx, MARGIN, WIDTH - MARGIN, ICON_SIZE)
    val dy = bounce(s.y, s.dy, MARGIN, HEIGHT - MARGIN, ICON_SIZE)
    return State(s.x + dx, s.y + dy, dx, dy)
}

// 画面渲染：把背景图片贴到背景区域，再在当前位置画图标
private fun render(g: Graphics2D, s: State) {
    g.drawImage(bgImage, MARGIN, MARGIN, null)
    g.drawImage(icon, s.x, s.y, ICON_SIZE, ICON_SIZE, null)
}

// ==================== 运行入口 ====================
fun main() {
    // 初始状态：图标在窗体中央，每步横向纵向各走 1 像素
    val init = run {
        val x = WIDTH / 2 - ICON_SIZE / 2
        val y = HEIGHT / 2 - ICON_SIZE / 2
        State(x, y, 1, 1)
    }
    launch(
        FormConfig(
            title = "例 1：图标弹跳",
            background = Background(WIDTH, HEIGHT, Color.BLACK),
            interval = 50,
            init = init,
            update = ::update,
            render = ::render,
        )
    )
}
