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

/* 窗口与游戏循环引擎 */

// 窗口背景：客户区宽高与颜色
data class Background(
    val width: Int,
    val height: Int,
    val color: Color = Color.WHITE,
)

// 例题配置：窗体信息、游戏循环三要素与可选的按键处理
data class FormConfig<S>(
    val title: String,
    val background: Background,
    val interval: Int,
    val init: S,
    val update: (S) -> S,
    val render: (Graphics2D, S) -> Unit,
    val onKey: ((S, String) -> S)? = null,   // 用按键名算出新状态，缺省不响应键盘
)

// 按配置创建窗口，用定时器驱动状态更新与重绘
fun <S> launch(config: FormConfig<S>) {
    val (width, height, color) = config.background
    // 当前状态，只在事件分发线程上读写
    var state = config.init
    // 画板，重绘时用当前状态渲染一帧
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
            // 按键事件：用 onKey 算出新状态并触发重绘
            config.onKey?.let { handle ->
                addKeyListener(object : KeyAdapter() {
                    override fun keyPressed(e: KeyEvent) {
                        state = handle(state, KeyEvent.getKeyText(e.keyCode))
                        board.repaint()
                    }
                })
            }
            // 每 interval 毫秒推进一步并触发重绘
            Timer(config.interval) {
                state = config.update(state)
                board.repaint()
            }.start()
        }
    }
}
