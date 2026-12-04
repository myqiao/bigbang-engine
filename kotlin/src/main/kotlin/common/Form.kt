package common

import java.awt.Color
import java.awt.Dimension
import java.awt.Graphics
import java.awt.Graphics2D
import java.awt.event.KeyAdapter
import java.awt.event.KeyEvent
import javax.swing.JFrame
import javax.swing.JPanel
import javax.swing.SwingUtilities
import javax.swing.Timer

/**
 * 窗体骨架与「状态-更新-渲染」循环：
 * 一道例题 = 一份 config（update/render 挂在配置上）+ launch(config)。
 */

/**
 * 窗口背景：客户区尺寸与颜色。
 */
data class Background(
    val width: Int,
    val height: Int,
    val color: Color = Color.WHITE,
)

/**
 * 例题配置：窗体基本信息 + 游戏循环三要素（init/update/render）+ 可选键盘处理。
 */
data class FormConfig<S>(
    val title: String,
    val background: Background,
    val interval: Int,
    val init: S,
    val update: (S) -> S,
    val render: (Graphics2D, S) -> Unit,
    val onKey: ((S, String) -> S)? = null,   // 按键名（如 "1"、"Left"）返回新状态；缺省不响应键盘
)

/** 按配置启动窗口：整窗画板 + Timer 驱动 update/render 循环（EDT 上）。 */
fun <S> launch(config: FormConfig<S>) {
    val (width, height, color) = config.background
    // 当前状态：Timer 与 paintComponent 都在 EDT 上执行，单线程读写无竞争
    var state = config.init
    // 画板：paint 时用当前状态渲染一帧
    val board = object : JPanel() {
        override fun paintComponent(g: Graphics) {
            super.paintComponent(g)
            config.render(g as Graphics2D, state)
        }
    }
    board.setBounds(0, 0, width, height)
    board.background = color

    SwingUtilities.invokeLater {
        JFrame(config.title).apply {
            contentPane.apply {
                layout = null
                preferredSize = Dimension(width, height)
            }
            defaultCloseOperation = JFrame.EXIT_ON_CLOSE
            add(board)
            pack()
            setLocationRelativeTo(null) // 屏幕居中
            isVisible = true
            // 键盘事件：onKey 返回新状态并触发重绘
            config.onKey?.let { handle ->
                addKeyListener(object : KeyAdapter() {
                    override fun keyPressed(e: KeyEvent) {
                        state = handle(state, KeyEvent.getKeyText(e.keyCode))
                        board.repaint()
                    }
                })
            }
            // 每 interval 推进一步并触发重绘
            Timer(config.interval) {
                state = config.update(state)
                board.repaint()
            }.start()
        }
    }
}
