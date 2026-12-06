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
import kotlin.random.Random

/* 例 7：星星的出现、闪烁与坠落

运行：gradle ex07
 */

// 星星：是否在场、左上角坐标、图样编号、阶段、计数器、停留拍数
private data class Star(
    val used: Boolean,
    val x: Int,
    val y: Int,
    val pattern: Int,
    val stage: Int,
    val count: Int,
    val life: Int,
)

// 状态：全部星星槽位
private data class StarState(
    val stars: List<Star>,
)

// ==================== 尺寸常量 ====================

private const val TILE_SIZE = 16   // 图样边长（像素）
private const val YOKO = 37   // 舞台的横向图样数
private const val TATE = 27   // 舞台的纵向图样数
private const val WIDTH = YOKO * TILE_SIZE   // 舞台宽度（像素）
private const val HEIGHT = TATE * TILE_SIZE   // 舞台高度（像素）
private const val INTERVAL = 20   // 引擎每拍的间隔（毫秒）

// ==================== 星星常量 ====================

private const val CH_MAX = 30   // 星星槽位的总数
private const val SPAWN_WAIT = 20   // 空槽计数超过此值才尝试出现
private const val SPAWN_CHANCE = 3   // 每次尝试出现的百分比概率
private const val LIFE_MIN = 100   // 出现后停留拍数的最小值
private const val LIFE_RANGE = 80   // 停留拍数的随机范围
private const val BLINK_LIMIT = 16   // 闪烁阶段持续拍数的上限
private const val CHANGE_LIMIT = 5   // 橙色星星停留拍数的上限
private const val STEP_LIMIT = 7   // 每拍下落一像素的拍数上限
private const val WHITE_RGB = 0xFFFFFF   // 星星图样的透明色

private const val PATTERN_NONE = 0   // 不显示，用作闪烁的灭帧
private const val PATTERN_YELLOW = 1   // 黄色星星
private const val PATTERN_ORANGE = 2   // 橙色星星

private const val STAGE_SHINE = 0   // 停在原地显示黄色星星
private const val STAGE_BLINK = 1   // 黄色星星一明一灭
private const val STAGE_CHANGE = 2   // 换成橙色星星
private const val STAGE_STEP = 3   // 每拍下落一像素
private const val STAGE_FALL = 4   // 每拍下落计数器大小的距离，越来越快

// ==================== 图样表与背景 ====================

// 图样表：启动时加载一次
private val tileSheet = loadImage("/ex07/pat-sample.bmp")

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

// 背景：用 2 号图样铺满整个舞台
private val backdrop = BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB).also { img ->
    val g = img.createGraphics()
    for (row in 0 until TATE)
        for (col in 0 until YOKO)
            drawTile(g, 2, col * TILE_SIZE, row * TILE_SIZE)
    g.dispose()
}

// 星星图样表：把白色背景涂成透明，贴图时露出背景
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

// 图样编号按状态编号排列：0 号不显示
private val patterns = intArrayOf(0, 19, 23)

// 把星星的图样贴到画布上
private fun drawStar(g: Graphics2D, star: Star) {
    val tileNo = patterns[star.pattern]
    if (tileNo == 0) return
    val sx = (tileNo % 16) * TILE_SIZE
    val sy = (tileNo / 16) * TILE_SIZE
    g.drawImage(
        spriteSheet,
        Rectangle(star.x, star.y, TILE_SIZE, TILE_SIZE),
        Rectangle(sx, sy, TILE_SIZE, TILE_SIZE),
    )
}

// ==================== 游戏循环 ====================

// 初始状态：所有槽位都空着，计数器从小随机数开始
private val initialState = StarState(
    List(CH_MAX) {
        Star(
            used = false,
            x = 0,
            y = 0,
            pattern = PATTERN_NONE,
            stage = STAGE_SHINE,
            count = Random.nextInt(15),
            life = 0,
        )
    },
)

// 空槽满足条件时生出一颗新星星
private fun checkSpawn(star: Star): Star {
    if (star.count <= SPAWN_WAIT || Random.nextInt(100) >= SPAWN_CHANCE) return star
    return star.copy(
        used = true,
        x = Random.nextInt(WIDTH - TILE_SIZE),
        y = Random.nextInt(HEIGHT - TILE_SIZE),
        pattern = PATTERN_YELLOW,
        stage = STAGE_SHINE,
        count = 0,
        life = Random.nextInt(LIFE_RANGE) + LIFE_MIN,
    )
}

// 在场的星星按阶段推进
private fun moveStar(star: Star): Star = when (star.stage) {
    STAGE_SHINE ->
        if (star.count > star.life) star.copy(stage = STAGE_BLINK, count = 0) else star
    STAGE_BLINK ->
        if (star.count > BLINK_LIMIT) star.copy(stage = STAGE_CHANGE, count = 0, pattern = PATTERN_ORANGE)
        else star.copy(pattern = star.count and 1)
    STAGE_CHANGE ->
        if (star.count > CHANGE_LIMIT) star.copy(stage = STAGE_STEP, count = 0) else star
    STAGE_STEP -> {
        val y = star.y + 1
        if (star.count > STEP_LIMIT) star.copy(y = y, stage = STAGE_FALL, count = 0)
        else star.copy(y = y)
    }
    STAGE_FALL -> star.copy(y = star.y + star.count)
    else -> star
}

// 每个槽位先累加计数器，再按是否在场分别处理
private fun tickStar(star: Star): Star {
    val counted = star.copy(count = star.count + 1)
    if (!counted.used) return checkSpawn(counted)
    val moved = moveStar(counted)
    return if (moved.y > HEIGHT) moved.copy(used = false, count = 0) else moved
}

// 每拍推进所有槽位
private fun update(s: StarState): StarState =
    StarState(s.stars.map { star -> tickStar(star) })

// 先铺背景，再画出所有在场的星星
private fun render(g: Graphics2D, s: StarState) {
    g.drawImage(backdrop, 0, 0, null)
    for (star in s.stars)
        if (star.used) drawStar(g, star)
}

// ==================== 运行入口 ====================

fun main() {
    launch(
        FormConfig(
            title = "例 7：星星的出现、闪烁与坠落",
            background = Background(WIDTH, HEIGHT, Color.BLACK),
            interval = INTERVAL,
            init = initialState,
            update = ::update,
            render = ::render,
        )
    )
}
