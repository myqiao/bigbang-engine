package ex01

import java.awt.Image
import java.awt.Dimension
import javax.imageio.ImageIO
import javax.swing.ImageIcon
import javax.swing.JFrame
import javax.swing.JLabel
import javax.swing.SwingUtilities
import javax.swing.Timer

/**
 * 例题 1：图标弹跳（原书 Rei_01）
 *
 * Delphi 原型：TForm(640x480) + TImage 背景(592x432，Stretch=True 居中)
 *            + TImage 图标(32x32，初始在窗体中央) + TTimer(Interval=50)
 * 每次时钟触发按 Xadd/Yadd 移动图标 1 像素，碰到背景边界即反向。
 *
 * Swing 对应：TForm→JFrame、TImage→JLabel(ImageIcon)、TTimer→javax.swing.Timer、
 * Left/Top→setBounds、客户区→contentPane（布局置 null，沿用绝对坐标）。
 */
class Rei01 : JFrame("例 1：图标弹跳") {

    // 移动时的偏移值（原书全局变量 Xadd / Yadd）
    private var xAdd = 1
    private var yAdd = 1

    // 对应原书元件 Image1（背景）与 Image2（弹跳图标）
    private var image1: JLabel
    private var image2: JLabel

    init {
        contentPane.apply {
            layout = null
            preferredSize = Dimension(640, 480) // 原书 Form.Width/Height 按 640x480 处理
        }

        // —— FormCreate 的设定 ——
        image1 = JLabel(ImageIcon(scale(loadImage("/ex01/image1.png"), 592, 432))).apply {
            // ((640-592)/2, (480-432)/2)：背景在客户区居中
            setBounds(24, 24, 592, 432)
        }
        image2 = JLabel(ImageIcon(loadImage("/ex01/image2.png"))).apply {
            // 初始位置：窗体中央
            setBounds(320, 240, 32, 32)
        }
        contentPane.add(image1)
        contentPane.add(image2)

        // —— Timer1Timer：每 50ms 移动一格 ——
        Timer(50) { onTick() }.start()
    }

    private fun onTick() {
        // 根据图标位置变更移动偏移量
        if (image2.x <= image1.x) {
            xAdd = 1
        } else if (image2.x + image2.width >= image1.x + image1.width) {
            xAdd = -1
        }
        if (image2.y <= image1.y) {
            yAdd = 1
        } else if (image2.y + image2.height >= image1.y + image1.height) {
            yAdd = -1
        }
        // 变更图标位置
        image2.setLocation(image2.x + xAdd, image2.y + yAdd)
    }

    private fun loadImage(path: String): Image =
        ImageIO.read(Rei01::class.java.getResource(path)) ?: error("资源缺失：$path")

    /** 对应 DFM 里背景图的 Stretch=True：拉伸到指定尺寸。 */
    private fun scale(img: Image, w: Int, h: Int): Image =
        img.getScaledInstance(w, h, Image.SCALE_SMOOTH)
}

fun main() {
    SwingUtilities.invokeLater {
        Rei01().apply {
            defaultCloseOperation = JFrame.EXIT_ON_CLOSE
            pack()
            setLocationRelativeTo(null) // 屏幕居中
            isVisible = true
        }
    }
}
