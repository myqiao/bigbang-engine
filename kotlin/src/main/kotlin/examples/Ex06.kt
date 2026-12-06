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

/* 例 6：角色的重叠显示与多方向移动

运行：gradle ex06
 */

// 角色：复合图案编号、左上角坐标、移动编号
private data class Sprite(
    val pattern: Int,
    val x: Int,
    val y: Int,
    val move: Int,
)

// 状态：三个角色的位置与移动编号
private data class SpriteState(
    val sprites: List<Sprite>,
)

// ==================== 尺寸常量 ====================

private const val TILE_SIZE = 16   // 图样边长（像素）
private const val YOKO = 37   // 舞台的横向图样数
private const val TATE = 27   // 舞台的纵向图样数
private const val WIDTH = YOKO * TILE_SIZE   // 舞台宽度（像素）
private const val HEIGHT = TATE * TILE_SIZE   // 舞台高度（像素）
private const val INTERVAL = 20   // 引擎每拍的间隔（毫秒）

// ==================== 移动常量 ====================

private const val SPRITE_COLS = 2   // 角色的横向图样数
private const val SPRITE_ROWS = 2   // 角色的纵向图样数
private const val START_X = 279   // 角色的起点横坐标
private const val START_Y = 199   // 角色的起点纵坐标
private const val MOVE_STOPPED = 0   // 停在原地
private const val MOVE_RIGHT = 1   // 每拍向右一像素
private const val MOVE_UP = 2   // 每拍向上两像素
private const val MOVE_LEFT = 3   // 每拍向左三像素
private const val MOVE_DOWN = 4   // 每拍向下四像素
private const val OUTSIDE = -31   // 角色越过左边或上边后的复位判定坐标
private const val WHITE_RGB = 0xFFFFFF   // 角色图样的透明色

// ==================== 图样表与背景 ====================

// 图样表：启动时加载一次
private val tileSheet = loadImage("/ex06/pat-sample.bmp")

// 从图样表取指定编号的图样贴到画布
private fun drawTile(g: Graphics2D, sheet: BufferedImage, tileNo: Int, dx: Int, dy: Int) {
    val sx = (tileNo % 16) * TILE_SIZE
    val sy = (tileNo / 16) * TILE_SIZE
    g.drawImage(
        sheet,
        Rectangle(dx, dy, TILE_SIZE, TILE_SIZE),
        Rectangle(sx, sy, TILE_SIZE, TILE_SIZE),
    )
}

// 背景图样编号：外围用 14 号，中圈用 12 号，中心用 7 号
private fun backdropTileNo(col: Int, row: Int): Int = when {
    col !in 14..22 || row < 9 || row > 17 -> 14
    col !in 16..20 || row < 11 || row > 15 -> 12
    else -> 7
}

// 背景：按编号逐格铺满整个舞台
private val backdrop = BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB).also { img ->
    val g = img.createGraphics()
    for (row in 0 until TATE)
        for (col in 0 until YOKO)
            drawTile(g, tileSheet, backdropTileNo(col, row), col * TILE_SIZE, row * TILE_SIZE)
    g.dispose()
}

// 角色图样表：把白色背景涂成透明，贴图时露出下层画面
private val spriteSheet = BufferedImage(
    tileSheet.width,
    tileSheet.height,
    BufferedImage.TYPE_INT_ARGB,
).also { img ->
    for (y in 0 until tileSheet.height)
        for (x in 0 until tileSheet.width) {
            val rgb = tileSheet.getRGB(x, y) and 0xFFFFFF
            img.setRGB(x, y, if (rgb == WHITE_RGB) 0 else 0xFF000000.toInt() or rgb)
        }
}

// 三组复合图案，按行排列图样编号：黑色圆脸、粉色笑脸、绿色怪物
private val patterns = arrayOf(
    intArrayOf(24, 25, 26, 27),
    intArrayOf(28, 29, 30, 31),
    intArrayOf(32, 33, 48, 49),
)

// 把角色的四块图样贴到画布上
private fun drawSprite(g: Graphics2D, sprite: Sprite) {
    val tiles = patterns[sprite.pattern]
    for (row in 0 until SPRITE_ROWS)
        for (col in 0 until SPRITE_COLS) {
            val tileNo = tiles[row * SPRITE_COLS + col]
            val sx = (tileNo % 16) * TILE_SIZE
            val sy = (tileNo / 16) * TILE_SIZE
            g.drawImage(
                spriteSheet,
                Rectangle(
                    sprite.x + col * TILE_SIZE,
                    sprite.y + row * TILE_SIZE,
                    TILE_SIZE,
                    TILE_SIZE,
                ),
                Rectangle(sx, sy, TILE_SIZE, TILE_SIZE),
            )
        }
}

// ==================== 游戏循环 ====================

// 初始状态：三个角色叠在舞台中央，分别静止、向右、向上
private val initialState = SpriteState(
    listOf(
        Sprite(0, START_X, START_Y, MOVE_STOPPED),
        Sprite(1, START_X, START_Y, MOVE_RIGHT),
        Sprite(2, START_X, START_Y, MOVE_UP),
    ),
)

// 按移动编号走一步，到达边界后回到起点并换下一个方向
private fun moveSprite(sprite: Sprite): Sprite = when (sprite.move) {
    MOVE_RIGHT -> {
        val x = sprite.x + 1
        if (x > WIDTH) sprite.copy(x = START_X, move = MOVE_UP) else sprite.copy(x = x)
    }
    MOVE_UP -> {
        val y = sprite.y - 2
        if (y < OUTSIDE) sprite.copy(y = START_Y, move = MOVE_LEFT) else sprite.copy(y = y)
    }
    MOVE_LEFT -> {
        val x = sprite.x - 3
        if (x < OUTSIDE) sprite.copy(x = START_X, move = MOVE_DOWN) else sprite.copy(x = x)
    }
    MOVE_DOWN -> {
        val y = sprite.y + 4
        if (y > HEIGHT) sprite.copy(y = START_Y, move = MOVE_RIGHT) else sprite.copy(y = y)
    }
    else -> sprite
}

// 每拍让每个角色按移动编号走一步
private fun update(s: SpriteState): SpriteState =
    SpriteState(s.sprites.map { sprite -> moveSprite(sprite) })

// 先铺背景，再按绘制顺序叠上三个角色
private fun render(g: Graphics2D, s: SpriteState) {
    g.drawImage(backdrop, 0, 0, null)
    for (sprite in s.sprites) drawSprite(g, sprite)
}

// ==================== 运行入口 ====================

fun main() {
    launch(
        FormConfig(
            title = "例 6：角色的重叠显示与多方向移动",
            background = Background(WIDTH, HEIGHT, Color.BLACK),
            interval = INTERVAL,
            init = initialState,
            update = ::update,
            render = ::render,
        )
    )
}
