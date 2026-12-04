(ns common.form
  "窗体骨架与「状态-更新-渲染」循环：
   一道例题 = 一份 config（update/render 挂在配置上）+ launch。"
  (:import [java.awt Color Dimension Graphics Graphics2D]
           [java.awt.event ActionListener KeyAdapter KeyEvent]
           [javax.swing JFrame JPanel SwingUtilities Timer]))

(defn launch
  "按配置启动窗口：整窗画板 + Timer 驱动 update/render 循环（EDT 上）。
   config：{:title :background :interval :init :update :render :on-key}——
   background 是客户区 [宽 高 底色] 向量（底色可省，缺省白底）；
   init 是初始状态，update 每帧推进一步，render 画一帧，interval 是帧间隔（毫秒）；
   on-key 可选，按键时按（状态、键名）返回新状态并触发重绘，键名同 KeyEvent/getKeyText，缺省不响应键盘。
   Timer 与 paintComponent 都在 EDT 上执行，
   状态单线程读写无竞争。"
  [{:keys [title background interval init update render on-key]}]
  (let [[width height color] background
        color (or color Color/WHITE)
        state (atom init)                     ; 当前状态：Timer 与 paint 同在 EDT，atom 足矣
        board (doto (proxy [JPanel] []
                      (paintComponent [^Graphics g]
                        (proxy-super paintComponent g)
                        (render (cast Graphics2D g) @state)))
                (.setBounds 0 0 width height)
                (.setBackground color))]
    (SwingUtilities/invokeLater
      (fn []
        (let [frame (doto (JFrame. title)
                      (.setDefaultCloseOperation JFrame/EXIT_ON_CLOSE))]
          (doto (.getContentPane frame)
            (.setLayout nil)
            (.setPreferredSize (Dimension. width height)))
          (doto frame
            (.add board)
            (.pack)
            (.setLocationRelativeTo nil)         ; 屏幕居中
            (.setVisible true))
          (when on-key
            (.addKeyListener frame
              (proxy [KeyAdapter] []
                (keyPressed [e]
                  ;; 按键处理：on-key 返回新状态并触发重绘
                  (swap! state on-key (KeyEvent/getKeyText (.getKeyCode e)))
                  (.repaint board)))))
          (doto (Timer. interval
                        (reify ActionListener
                          (actionPerformed [_ _]
                            ;; 每 interval 推进一步并触发重绘
                            (swap! state update)
                            (.repaint board))))
            (.start)))))))
