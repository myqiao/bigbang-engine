package common

import java.awt.Color
import java.awt.Dimension
import java.awt.Graphics
import java.awt.Graphics2D
import javax.swing.JFrame
import javax.swing.JPanel
import javax.swing.SwingUtilities
import javax.swing.Timer

/**
 * Delphi VCL 基础件：窗体骨架与"状态-更新-渲染"循环。
 * 一道例题 = 一份 FormConfig（update/render 挂在配置上）+ launch(config)。
 */

/**
 * 窗口背景：客户区尺寸与颜色，对应 Delphi Form 的 ClientWidth/ClientHeight/Color。
 */
data class Background(
    val width: Int,
    val height: Int,
    val color: Color = Color.WHITE,
)

/**
 * 例题配置：窗体基本信息 + 游戏循环三要素。
 * initial/update/render 对应原书的"全局变量 + Timer1Timer + OnPaint"；
 * interval 对应 TTimer.Interval。
 */
data class FormConfig<S>(
    val title: String,
    val background: Background,
    val interval: Int,
    val initial: S,
    val update: (S) -> S,                 // 纯函数：状态推进
    val render: (Graphics2D, S) -> Unit,  // 纯函数：画面渲染
)

/** TPaintBox 的 Swing 对应物：画板元件，paint 时把 Graphics2D 交给回调。 */
class PaintBox(private val onPaint: (Graphics2D) -> Unit) : JPanel() {
    override fun paintComponent(g: Graphics) {
        super.paintComponent(g)
        onPaint(g as Graphics2D)
    }
}

/** 按配置启动窗口：整窗画板 + Timer 驱动 update/render 循环（EDT 上）。 */
fun <S> launch(config: FormConfig<S>) {
    val bg = config.background
    // 当前状态：Timer 与 paintComponent 都在 EDT 上执行，单线程读写无竞争
    var state = config.initial
    val board = PaintBox { g -> config.render(g, state) }
    board.setBounds(0, 0, bg.width, bg.height)
    board.background = bg.color

    SwingUtilities.invokeLater {
        JFrame(config.title).apply {
            contentPane.apply {
                layout = null
                preferredSize = Dimension(bg.width, bg.height)
            }
            defaultCloseOperation = JFrame.EXIT_ON_CLOSE
            add(board)
            pack()
            setLocationRelativeTo(null) // 屏幕居中
            isVisible = true
            // Timer1Timer：每 interval 推进一步并触发重绘（Invalidate）
            Timer(config.interval) {
                state = config.update(state)
                board.repaint()
            }.start()
        }
    }
}
