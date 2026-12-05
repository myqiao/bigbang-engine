package examples

import common.Background
import common.FormConfig
import common.drawImage
import common.launch
import common.loadImage
import java.awt.Color
import java.awt.Graphics2D
import java.awt.Rectangle
import java.awt.event.KeyEvent
import java.awt.image.BufferedImage

/* 例 4：大型图像的四向卷动

运行：gradle ex04
 */

// 视口的滚动方向
private enum class Direction { STOPPED, UP, DOWN, LEFT, RIGHT }

// 状态：视口在世界中的格坐标、缓冲区内的像素偏移量、当前方向与下一方向
private data class ScrollState(
    val mapX: Int,
    val mapY: Int,
    val deltaX: Int,
    val deltaY: Int,
    val dir: Direction,
    val nextDir: Direction,
)

// ==================== 尺寸常量 ====================

private const val TILE_SIZE = 16   // 图样边长（像素）
private const val BUFFER_COLS = 39   // 窗口缓冲区的横向图样数，比视口多两列
private const val BUFFER_ROWS = 29   // 窗口缓冲区的纵向图样数，比视口多两行
private const val VIEW_COLS = BUFFER_COLS - 2   // 视口的横向图样数
private const val VIEW_ROWS = BUFFER_ROWS - 2   // 视口的纵向图样数
private const val WIDTH = VIEW_COLS * TILE_SIZE   // 视口宽度（像素）
private const val HEIGHT = VIEW_ROWS * TILE_SIZE   // 视口高度（像素）
private const val SCROLL_STEP = 2   // 每拍滚动的像素数
private const val SCROLL_LIMIT = 2 * TILE_SIZE   // 像素偏移的限值，到达任一端后窗口换格

// ==================== 世界地图 ====================

// 返回世界坐标 (x, y) 处的图样编号，坐标已取模到 0 至 255
private fun getTileNo(x: Int, y: Int): Int = when {
    x == 0 || x == 255 || y == 0 || y == 255 -> 2
    x == 128 && y == 128 -> 2
    x !in 5..250 || y < 5 || y > 250 -> 12
    x !in 15..235 || y < 15 || y > 235 -> 15
    x in 119..137 && y in 119..137 -> 15
    x in 109..147 && y in 109..147 -> 14
    x * y in 23001..24999 -> 13
    x * y in 20001..27999 -> 12
    x * y in 17001..30999 -> 15
    x * y in 14001..33999 -> 13
    x * y in 11001..36999 -> 14
    x * y in 8001..39999 -> 12
    x * y in 6001..42999 -> 15
    x * y in 4001..46999 -> 14
    x * y in 2001..49999 -> 13
    x * y in 1001..52999 -> 12
    else -> 2
}

// ==================== 窗口缓冲区 ====================

// 图样表：全部图样按编号排成 16 列
private val tileSheet = loadImage("/ex04/pat-sample.bmp")

// 窗口缓冲区：保存视口周围多出两列两行图样的一片画面
private val buffer = BufferedImage(
    BUFFER_COLS * TILE_SIZE,
    BUFFER_ROWS * TILE_SIZE,
    BufferedImage.TYPE_INT_RGB,
)

// 缓冲区当前对应的窗口起点，为 -1 表示还没铺过
private var bufferMapX = -1
private var bufferMapY = -1

// 从图样表里取出编号为 tileNo 的图样块
private fun getTile(tileNo: Int): BufferedImage {
    val sx = (tileNo and 0x0F) * TILE_SIZE   // 图样编号的低 4 位是列号
    val sy = tileNo and 0xF0   // 图样编号的高 4 位就是纵坐标
    return tileSheet.getSubimage(sx, sy, TILE_SIZE, TILE_SIZE)
}

// 从世界坐标 (mapX, mapY) 起，取整片缓冲区大小的图样铺到画布上
// 世界坐标按 256 环绕，越过一边从对边接上
private fun drawWorld(g: Graphics2D, mapX: Int, mapY: Int) {
    for (row in 0 until BUFFER_ROWS)
        for (col in 0 until BUFFER_COLS) {
            val x = (mapX + col) and 0xFF
            val y = (mapY + row) and 0xFF
            val tileNo = getTileNo(x, y)
            val tile = getTile(tileNo)
            g.drawImage(tile, col * TILE_SIZE, row * TILE_SIZE, null)
        }
}

// 把从 (mapX, mapY) 起的一整片图样铺进缓冲区
private fun fillBuffer(mapX: Int, mapY: Int) {
    val g = buffer.createGraphics()
    drawWorld(g, mapX, mapY)
    g.dispose()
}

// ==================== 游戏循环 ====================

// 初始状态：视口从 (109, 114) 开始，像素偏移量为一个图样宽度
private val initialScrollState = ScrollState(
    109,
    114,
    TILE_SIZE,
    TILE_SIZE,
    Direction.STOPPED,
    Direction.STOPPED,
)

// 按当前方向挪动视口偏移，其余方向的分量保持不动
private fun updateOffset(s: ScrollState): ScrollState = s.copy(
    deltaX = when (s.dir) {
        Direction.LEFT -> s.deltaX - SCROLL_STEP
        Direction.RIGHT -> s.deltaX + SCROLL_STEP
        else -> s.deltaX
    },
    deltaY = when (s.dir) {
        Direction.UP -> s.deltaY - SCROLL_STEP
        Direction.DOWN -> s.deltaY + SCROLL_STEP
        else -> s.deltaY
    },
)

// 窗口换格：地图坐标沿当前方向挪一格，像素偏移量复位，方向换成此前排队的下一方向
private fun updatePos(s: ScrollState): ScrollState {
    val mapX = when (s.dir) {
        Direction.LEFT -> (s.mapX - 1) and 0xFF
        Direction.RIGHT -> (s.mapX + 1) and 0xFF
        else -> s.mapX
    }
    val mapY = when (s.dir) {
        Direction.UP -> (s.mapY - 1) and 0xFF
        Direction.DOWN -> (s.mapY + 1) and 0xFF
        else -> s.mapY
    }
    return ScrollState(mapX, mapY, TILE_SIZE, TILE_SIZE, s.nextDir, s.nextDir)
}

// 每拍先挪动像素偏移
// 偏移到达 0 或上限时窗口换格
private fun update(s: ScrollState): ScrollState {
    val moved = updateOffset(s)
    val atEdge = moved.deltaX == 0 || moved.deltaX == SCROLL_LIMIT ||
            moved.deltaY == 0 || moved.deltaY == SCROLL_LIMIT
    return if (atEdge) updatePos(moved) else moved
}

// 方向键设定滚动方向，空格停止，其余按键保持原状态
private fun onKey(s: ScrollState, e: KeyEvent): ScrollState {
    val nextDir = when (e.keyCode) {
        KeyEvent.VK_UP -> Direction.UP
        KeyEvent.VK_DOWN -> Direction.DOWN
        KeyEvent.VK_LEFT -> Direction.LEFT
        KeyEvent.VK_RIGHT -> Direction.RIGHT
        KeyEvent.VK_SPACE -> Direction.STOPPED
        else -> return s
    }
    // 停着时立即按新方向起步，滚动中等到换格再转向
    val dir = if (s.dir == Direction.STOPPED) nextDir else s.dir
    return s.copy(dir = dir, nextDir = nextDir)
}

// 窗口起点变化时重铺缓冲区，再把当前视口从缓冲区贴到窗口左上角
private fun render(g: Graphics2D, s: ScrollState) {
    if (s.mapX != bufferMapX || s.mapY != bufferMapY) {
        fillBuffer(s.mapX, s.mapY)
        bufferMapX = s.mapX
        bufferMapY = s.mapY
    }
    val destRect = Rectangle(0, 0, WIDTH, HEIGHT)
    val srcRect = Rectangle(s.deltaX, s.deltaY, WIDTH, HEIGHT)
    g.drawImage(buffer, destRect, srcRect)
}

// ==================== 运行入口 ====================

fun main() {
    launch(
        FormConfig(
            title = "例 4：大型图像的四向卷动",
            background = Background(WIDTH, HEIGHT, Color.BLACK),
            interval = 20,
            init = initialScrollState,
            update = ::update,
            render = ::render,
            onKey = ::onKey,
        )
    )
}
