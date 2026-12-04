package examples

import common.Background
import common.FormConfig
import common.launch
import common.loadImage
import java.awt.Color
import java.awt.Graphics2D
import java.awt.Rectangle
import java.awt.image.BufferedImage

/* 例 3：图样的重叠与多重地图，两张地图叠成一张舞台，可逐键查看中间结果
 *
 * 启动时依次完成五步：
 * 1. 由图样表生成去除用模板：白色底色涂黑、其余像素涂白
 * 2. 用原色图样表逐格贴出地图 1，得到底图
 * 3. 用原色图样表逐格贴出地图 2，得到地图 2 单层，可看清将要叠加的图样
 * 4. 按地图 2 的格子，从模板中切出对应黑白块，在底图上做或运算，内容区变成白色，得到打洞图
 * 5. 按地图 2 的同一批格子，把打洞图与地图 2 单层做与运算，内容区取回图样颜色，透明区保持底图，得到舞台
 * 按键 1 查看去除用模板，按键 2 查看地图 1 底图，按键 3 查看地图 2 单层
 * 按键 4 查看打洞图，按键 5 查看舞台
 *
 * 运行：gradle ex03
 */

// ==================== 尺寸常量 ====================

private const val TILE_SIZE = 16   // 图样边长（像素）
private const val YOKO = 37   // 舞台的横向图样数
private const val TATE = 27   // 舞台的纵向图样数
private const val WHITE = 0xFFFFFF   // 图样表中的透明色

// ==================== 图样数据 ====================

// 地图 1 的图样阵列：37 列 × 27 行，按 [x][y] 索引
// 地图 1 是底层，用原色图样表绘制
private val ptmap1 = arrayOf(
    intArrayOf(2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 0),
    intArrayOf(2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 0),
    intArrayOf(2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 0),
    intArrayOf(2, 2, 2, 2, 2, 3, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 0),
    intArrayOf(2, 2, 2, 2, 2, 4, 2, 2, 2, 2, 2, 2, 2, 2, 0, 2, 2, 3, 2, 2, 0, 2, 2, 2, 2, 2, 0),
    intArrayOf(2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 12, 2, 2, 4, 2, 2, 0, 2, 2, 2, 2, 2, 0),
    intArrayOf(2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 12, 2, 2, 2, 2, 2, 0, 2, 2, 2, 2, 2, 0),
    intArrayOf(2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 3, 2, 2, 2, 0, 2, 2, 2, 2, 2, 0, 2, 2, 2, 2, 2, 0),
    intArrayOf(2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 4, 2, 2, 2, 0, 2, 2, 2, 2, 2, 0, 2, 2, 2, 2, 2, 0),
    intArrayOf(2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 0, 2, 2, 2, 2, 2, 0, 2, 2, 3, 2, 2, 0),
    intArrayOf(2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 0, 2, 2, 2, 2, 2, 0, 2, 2, 4, 2, 2, 0),
    intArrayOf(2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 0, 2, 2, 2, 2, 2, 0, 2, 2, 2, 2, 2, 0),
    intArrayOf(2, 2, 2, 2, 2, 2, 2, 3, 2, 2, 2, 2, 2, 2, 0, 2, 2, 2, 2, 2, 0, 2, 2, 2, 2, 2, 0),
    intArrayOf(2, 2, 2, 2, 2, 2, 2, 4, 2, 2, 2, 2, 2, 2, 0, 2, 2, 2, 2, 2, 0, 2, 2, 2, 2, 2, 0),
    intArrayOf(2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 0, 2, 2, 2, 2, 2, 0, 2, 2, 2, 2, 2, 0),
    intArrayOf(2, 2, 2, 2, 2, 2, 2, 2, 0, 2, 2, 2, 2, 2, 0, 2, 2, 2, 2, 2, 0, 2, 2, 2, 2, 2, 0),
    intArrayOf(2, 2, 2, 2, 2, 2, 2, 2, 0, 2, 2, 2, 2, 2, 0, 2, 2, 2, 2, 2, 0, 2, 2, 2, 2, 2, 0),
    intArrayOf(2, 2, 2, 2, 2, 2, 2, 2, 12, 2, 2, 2, 2, 2, 0, 2, 2, 2, 2, 2, 0, 2, 2, 2, 2, 2, 0),
    intArrayOf(2, 2, 2, 2, 2, 2, 2, 2, 12, 2, 2, 2, 2, 2, 0, 2, 2, 2, 2, 2, 0, 2, 2, 2, 2, 2, 0),
    intArrayOf(2, 2, 2, 2, 2, 2, 2, 2, 0, 2, 2, 2, 2, 2, 0, 2, 2, 2, 2, 2, 0, 2, 2, 2, 2, 2, 0),
    intArrayOf(2, 2, 2, 2, 2, 2, 2, 2, 0, 2, 2, 2, 2, 2, 0, 2, 2, 2, 2, 2, 0, 2, 2, 2, 2, 2, 0),
    intArrayOf(2, 2, 2, 2, 2, 2, 2, 2, 0, 2, 2, 2, 2, 2, 0, 2, 2, 2, 2, 2, 0, 2, 2, 2, 2, 2, 0),
    intArrayOf(2, 2, 2, 2, 2, 2, 3, 2, 0, 2, 2, 2, 2, 2, 0, 2, 2, 2, 2, 2, 0, 2, 2, 2, 2, 2, 0),
    intArrayOf(2, 2, 2, 2, 2, 2, 4, 2, 0, 2, 2, 2, 2, 2, 0, 2, 2, 2, 2, 2, 0, 2, 2, 2, 2, 2, 0),
    intArrayOf(2, 2, 2, 2, 2, 2, 2, 2, 0, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 0, 2, 2, 2, 2, 2, 0),
    intArrayOf(2, 2, 2, 2, 2, 2, 2, 2, 0, 2, 2, 2, 2, 2, 2, 2, 3, 2, 2, 2, 0, 2, 2, 2, 2, 2, 0),
    intArrayOf(2, 2, 2, 2, 2, 3, 2, 2, 0, 2, 2, 2, 2, 2, 2, 2, 4, 2, 2, 2, 0, 2, 2, 2, 2, 2, 0),
    intArrayOf(2, 2, 2, 2, 2, 4, 2, 2, 0, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 0, 2, 2, 2, 2, 2, 0),
    intArrayOf(2, 2, 5, 6, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 0, 2, 2, 2, 2, 2, 0),
    intArrayOf(2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 0, 2, 2, 3, 2, 2, 0),
    intArrayOf(2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 3, 2, 2, 2, 12, 2, 2, 4, 2, 2, 0),
    intArrayOf(2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 4, 2, 2, 2, 12, 2, 2, 2, 2, 2, 0),
    intArrayOf(2, 2, 2, 2, 2, 2, 3, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 0, 2, 2, 2, 2, 2, 0),
    intArrayOf(2, 2, 2, 2, 2, 2, 4, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 0),
    intArrayOf(2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 0),
    intArrayOf(2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 0),
    intArrayOf(2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 0)
)

// 地图 2 的图样阵列：37 列 × 27 行，按 [x][y] 索引
// 地图 2 是上层，按非零格子叠加到底图上
private val ptmap2 = arrayOf(
    intArrayOf(0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 7),
    intArrayOf(0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 7),
    intArrayOf(0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 7),
    intArrayOf(0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 7),
    intArrayOf(0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 12, 0, 0, 0, 0, 0, 12, 0, 0, 0, 0, 0, 7),
    intArrayOf(0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 17, 17, 17, 17, 17, 17, 17, 12, 0, 0, 0, 0, 0, 7),
    intArrayOf(0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 18, 18, 18, 18, 18, 18, 18, 12, 0, 0, 0, 0, 0, 7),
    intArrayOf(0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 12, 0, 0, 0, 0, 0, 12, 0, 0, 0, 0, 0, 7),
    intArrayOf(0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 12, 0, 0, 0, 0, 0, 12, 0, 0, 0, 0, 0, 7),
    intArrayOf(0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 12, 0, 0, 0, 0, 0, 12, 0, 0, 0, 0, 0, 7),
    intArrayOf(0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 12, 0, 0, 0, 0, 0, 12, 0, 0, 0, 0, 0, 7),
    intArrayOf(0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 12, 0, 0, 0, 0, 0, 12, 0, 0, 0, 0, 0, 7),
    intArrayOf(0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 12, 0, 0, 0, 0, 0, 12, 0, 0, 0, 0, 0, 7),
    intArrayOf(0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 12, 0, 0, 0, 0, 0, 12, 0, 0, 0, 0, 0, 7),
    intArrayOf(0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 12, 0, 0, 0, 0, 0, 12, 0, 0, 0, 0, 0, 7),
    intArrayOf(0, 0, 0, 0, 0, 0, 0, 0, 12, 0, 0, 0, 0, 0, 12, 0, 0, 0, 0, 0, 12, 0, 0, 0, 0, 0, 7),
    intArrayOf(0, 0, 0, 0, 0, 0, 0, 0, 12, 0, 0, 0, 0, 0, 12, 0, 0, 0, 0, 0, 12, 0, 0, 0, 0, 0, 7),
    intArrayOf(0, 0, 0, 0, 0, 0, 0, 17, 17, 17, 17, 17, 17, 17, 12, 0, 0, 0, 0, 0, 12, 0, 0, 0, 0, 0, 7),
    intArrayOf(0, 0, 0, 0, 0, 0, 0, 18, 18, 18, 18, 18, 18, 18, 12, 0, 0, 0, 0, 0, 12, 0, 0, 0, 0, 0, 7),
    intArrayOf(0, 0, 0, 0, 0, 0, 0, 0, 12, 0, 0, 0, 0, 0, 12, 0, 0, 0, 0, 0, 12, 0, 0, 0, 0, 0, 7),
    intArrayOf(0, 0, 0, 0, 0, 0, 0, 0, 12, 0, 0, 0, 0, 0, 12, 0, 0, 0, 0, 0, 12, 0, 0, 0, 0, 0, 7),
    intArrayOf(0, 0, 0, 0, 0, 0, 0, 0, 12, 0, 0, 0, 0, 0, 12, 0, 0, 0, 0, 0, 12, 0, 0, 0, 0, 0, 7),
    intArrayOf(0, 0, 0, 0, 0, 0, 0, 0, 12, 0, 0, 0, 0, 0, 12, 0, 0, 0, 0, 0, 12, 0, 0, 0, 0, 0, 7),
    intArrayOf(0, 0, 0, 0, 0, 0, 0, 0, 12, 0, 0, 0, 0, 0, 12, 0, 0, 0, 0, 0, 12, 0, 0, 0, 0, 0, 7),
    intArrayOf(0, 0, 0, 0, 0, 0, 0, 0, 12, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 12, 0, 0, 0, 0, 0, 7),
    intArrayOf(0, 0, 17, 17, 17, 17, 17, 17, 12, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 12, 0, 0, 0, 0, 0, 7),
    intArrayOf(0, 0, 18, 18, 18, 18, 18, 18, 12, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 12, 0, 0, 0, 0, 0, 7),
    intArrayOf(0, 0, 0, 0, 0, 0, 0, 0, 12, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 12, 0, 0, 0, 0, 0, 7),
    intArrayOf(0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 12, 0, 0, 0, 0, 0, 7),
    intArrayOf(0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 12, 0, 0, 0, 0, 0, 7),
    intArrayOf(0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 17, 17, 17, 17, 17, 17, 17, 7),
    intArrayOf(0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 18, 18, 18, 18, 18, 18, 18, 7),
    intArrayOf(0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 12, 0, 0, 0, 0, 0, 7),
    intArrayOf(0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 7),
    intArrayOf(0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 7),
    intArrayOf(0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 7),
    intArrayOf(0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 7)
)

// ==================== 舞台拼装 ====================

// 图样表：启动时加载一次缓存
private val tileSheet = loadImage("/ex03/pat-sample.bmp") as BufferedImage

// 把图样编号 tileNo 对应的 16×16 源块从图样表贴到画布 g 的 (dx dy) 处
private fun drawTile(g: Graphics2D, sheet: BufferedImage, tileNo: Int, dx: Int, dy: Int) {
    val sx = (tileNo % 16) * TILE_SIZE
    val sy = (tileNo / 16) * TILE_SIZE
    g.drawImage(sheet, dx, dy, dx + TILE_SIZE, dy + TILE_SIZE, sx, sy, sx + TILE_SIZE, sy + TILE_SIZE, null)
}

// 把一张地图的图样逐格贴到画布上：0 号跳过，其余图样按编号取源块
private fun drawMap(g: Graphics2D, sheet: BufferedImage, ptmap: Array<IntArray>) {
    for (x in 0 until YOKO)
        for (y in 0 until TATE) {
            val tileNo = ptmap[x][y]
            if (tileNo != 0) drawTile(g, sheet, tileNo, x * TILE_SIZE, y * TILE_SIZE)
        }
}

// 新建画布并用一张地图铺满：空格保留指定底色
private fun mapCanvas(color: Color, ptmap: Array<IntArray>): BufferedImage = run {
    val img = BufferedImage(YOKO * TILE_SIZE, TATE * TILE_SIZE, BufferedImage.TYPE_INT_RGB)
    val g = img.createGraphics()
    g.color = color
    g.fillRect(0, 0, img.width, img.height)
    drawMap(g, tileSheet, ptmap)
    g.dispose()
    img
}

// 复制一张画布
private fun copyOf(src: BufferedImage): BufferedImage = run {
    val img = BufferedImage(src.width, src.height, BufferedImage.TYPE_INT_RGB)
    val g = img.createGraphics()
    g.drawImage(src, 0, 0, null)
    g.dispose()
    img
}

// 去除用模板：图样表的白色底色涂黑、其余像素涂白
// 叠加上层地图时参与或、与运算，按键 1 时整张显示以便查看
private val eraseMask = run {
    val img = BufferedImage(TILE_SIZE * 16, TILE_SIZE * 16, BufferedImage.TYPE_INT_RGB)
    for (y in 0 until img.height)
        for (x in 0 until img.width) {
            val transparent = tileSheet.getRGB(x, y) and 0xFFFFFF == WHITE
            img.setRGB(x, y, if (transparent) Color.BLACK.rgb else Color.WHITE.rgb)
        }
    img
}

// 底图：地图 1 用原色图样表逐格贴出
private val baseImage = mapCanvas(Color.BLACK, ptmap1)

// 地图 2 单层：地图 2 用原色图样表逐格贴出，黑底方便看清将要叠加的图样
private val map2Layer = mapCanvas(Color.BLACK, ptmap2)

// 把 src 逐像素合并到 dest 的 area 区域：src 与 area 等大，像素按 op 计算
private fun combine(dest: BufferedImage, area: Rectangle, src: BufferedImage, op: (Int, Int) -> Int) {
    for (y in 0 until area.height)
        for (x in 0 until area.width)
            dest.setRGB(area.x + x, area.y + y, op(dest.getRGB(area.x + x, area.y + y), src.getRGB(x, y)))
}

// 打洞图：底图的副本上，按地图 2 的格子把模板中对应的黑白块与底图做或运算
private val punchedImage = run {
    val img = copyOf(baseImage)
    for (x in 0 until YOKO)
        for (y in 0 until TATE) {
            val tileNo = ptmap2[x][y]
            if (tileNo != 0) {
                val area = Rectangle(x * TILE_SIZE, y * TILE_SIZE, TILE_SIZE, TILE_SIZE)
                val maskTile = eraseMask.getSubimage(
                    (tileNo % 16) * TILE_SIZE, (tileNo / 16) * TILE_SIZE, TILE_SIZE, TILE_SIZE
                )
                combine(img, area, maskTile) { base, mask -> base or mask }
            }
        }
    img
}

// 舞台：打洞图的副本上，按地图 2 的同一批格子与地图 2 单层做与运算
private val stage = run {
    val img = copyOf(punchedImage)
    for (x in 0 until YOKO)
        for (y in 0 until TATE) {
            if (ptmap2[x][y] != 0) {
                val area = Rectangle(x * TILE_SIZE, y * TILE_SIZE, TILE_SIZE, TILE_SIZE)
                val layerTile = map2Layer.getSubimage(area.x, area.y, TILE_SIZE, TILE_SIZE)
                combine(img, area, layerTile) { value, source -> value and source }
            }
        }
    img
}

// ==================== 游戏循环 ====================

// 按键 1-5 依次查看模板、底图、地图 2 单层、打洞图、舞台，其余按键保持原状态
private fun onKey(s: Int, key: String): Int = when (key) {
    "1", "2", "3", "4", "5" -> key.toInt()
    else -> s
}

// 按状态把对应阶段的图贴到窗体左上角
private fun render(g: Graphics2D, s: Int) {
    val page = when (s) {
        1 -> eraseMask
        2 -> baseImage
        3 -> map2Layer
        4 -> punchedImage
        else -> stage
    }
    g.drawImage(page, 0, 0, null)
}

// ==================== 运行入口 ====================
fun main() {
    // 客户区恰好放下舞台：由贴片数量计算
    val w = YOKO * TILE_SIZE
    val h = TATE * TILE_SIZE
    // 初始状态：显示舞台
    val init = 5
    launch(FormConfig(
        title = "例 3：图样的重叠与多重地图",
        background = Background(w, h, Color.BLACK),
        interval = 100,
        init = init,
        update = { s -> s },
        render = ::render,
        onKey = ::onKey,
    ))
}
