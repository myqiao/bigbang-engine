package examples

import common.Background
import common.FormConfig
import common.drawImage
import common.launch
import common.loadImage
import java.awt.Color
import java.awt.Graphics2D
import java.awt.Rectangle
import java.awt.image.BufferedImage

/* 例 5：复合图案的时间差移动

运行：gradle ex05
 */

// 复合图案：左上角坐标、横向与纵向的图样数、按行排列的图样编号、每隔几拍左移一像素
private data class CompositePattern(
    val x: Int,
    val y: Int,
    val cols: Int,
    val rows: Int,
    val tiles: List<Int>,
    val period: Int,
)

// 状态：当前拍号与四个复合图案
private data class CompositeState(
    val frame: Int,
    val patterns: List<CompositePattern>,
)

// ==================== 尺寸常量 ====================

private const val TILE_SIZE = 16   // 图样边长（像素）
private const val YOKO = 37   // 舞台的横向图样数
private const val TATE = 27   // 舞台的纵向图样数
private const val WIDTH = YOKO * TILE_SIZE   // 舞台宽度（像素）
private const val HEIGHT = TATE * TILE_SIZE   // 舞台高度（像素）
private const val START_X = WIDTH - 2 * TILE_SIZE   // 复合图案的起始横坐标，右侧留两格
private const val INTERVAL = 25   // 引擎每拍的间隔（毫秒）

// ==================== 图案表与背景 ====================

// 图案表：启动时加载一次
private val tileSheet = loadImage("/ex05/pat-sample.bmp")

// 把指定编号的图样贴到画布的指定位置
private fun drawTile(g: Graphics2D, tileNo: Int, dx: Int, dy: Int) {
    val sx = (tileNo % 16) * TILE_SIZE
    val sy = (tileNo / 16) * TILE_SIZE
    g.drawImage(
        tileSheet,
        Rectangle(dx, dy, TILE_SIZE, TILE_SIZE),
        Rectangle(sx, sy, TILE_SIZE, TILE_SIZE),
    )
}

// 背景：用天蓝色的 2 号图样铺满整个舞台
private val backdrop = BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB).also { img ->
    val g = img.createGraphics()
    for (row in 0 until TATE)
        for (col in 0 until YOKO)
            drawTile(g, 2, col * TILE_SIZE, row * TILE_SIZE)
    g.dispose()
}

// 按复合图案的大小与图样编号逐格贴图
private fun drawPattern(g: Graphics2D, p: CompositePattern) {
    for (row in 0 until p.rows)
        for (col in 0 until p.cols)
            drawTile(
                g,
                p.tiles[row * p.cols + col],
                p.x + col * TILE_SIZE,
                p.y + row * TILE_SIZE
            )
}

// ==================== 游戏循环 ====================

// 上方的月亮由图样 5、6 纵向拼成，每 2 拍（50 毫秒）左移一像素
private val upperMoon = CompositePattern(START_X, 50, 1, 2, listOf(5, 6), 2)

// 上方的白云由图样 3、4 横向拼成，每 3 拍（75 毫秒）左移一像素
private val upperCloud = CompositePattern(START_X, 150, 2, 1, listOf(3, 4), 3)

// 下方的月亮由图样 5、6 纵向拼成，每 4 拍（100 毫秒）左移一像素
private val lowerMoon = CompositePattern(START_X, 250, 1, 2, listOf(5, 6), 4)

// 下方的白云由图样 3、4 横向拼成，每 5 拍（125 毫秒）左移一像素
private val lowerCloud = CompositePattern(START_X, 350, 2, 1, listOf(3, 4), 5)

// 初始状态：拍号为 0，四个复合图案都从起点开始
private val initialState = CompositeState(
    0,
    listOf(upperMoon, upperCloud, lowerMoon, lowerCloud),
)

// 每拍推进拍号，到达各自周期的复合图案向左挪一像素，移出左边后回到起点
private fun update(s: CompositeState): CompositeState {
    val frame = s.frame + 1
    val patterns = s.patterns.map { p ->
        if (frame % p.period != 0) p
        else p.copy(x = if (p.x > 0) p.x - 1 else START_X)
    }
    return CompositeState(frame, patterns)
}

// 先铺背景，再按当前坐标画出四个复合图案
private fun render(g: Graphics2D, s: CompositeState) {
    g.drawImage(backdrop, 0, 0, null)
    for (p in s.patterns) drawPattern(g, p)
}

// ==================== 运行入口 ====================

fun main() {
    launch(
        FormConfig(
            title = "例 5：复合图案的时间差移动",
            background = Background(WIDTH, HEIGHT, Color.BLACK),
            interval = INTERVAL,
            init = initialState,
            update = ::update,
            render = ::render,
        )
    )
}
