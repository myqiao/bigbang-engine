(ns bigbang.input
  "输入层：把 DOM 事件翻译成数据事件并入队（事件队列架构，ARCHITECTURE.md 引擎演进计划）。
   引擎在每帧开头统一消化队列、分派给例题回调——事件不直接改状态
   （顺序确定，可回放；队列是引擎唯一的可变桥）。
   键盘事件绑 window（keydown 自带按住重复语义）；
   鼠标事件绑画布元素（坐标换算到画布内部坐标系）。
   方向键/空格阻止页面滚动。")

(defn- canvas-pos [element e]
  (let [r (.getBoundingClientRect element)]
    {:x (- (.-clientX e) (.-left r))
     :y (- (.-clientY e) (.-top r))}))

(defn listen!
  "安装监听并把事件并入队（enqueue 为单参函数，接收事件数据）。
   事件形态：
     [:key \"ArrowLeft\"]                          键盘按下（含按住重复）
     [:mouse {:x 10 :y 20 :kind :move|:down|:up}]  鼠标（画布内坐标）
   element 为 nil（svg/recorder 等无 DOM 元素的画布）时只绑键盘，不绑鼠标。
   返回拆装函数（拆除全部监听）。"
  [element enqueue]
  (let [kd (fn [e]
             (when (contains? #{"ArrowLeft" "ArrowRight" "ArrowUp" "ArrowDown" " "} (.-key e))
               (.preventDefault e))
             (enqueue [:key (.-key e)]))
        mouse? (some? element)
        mm (when mouse? (fn [e] (enqueue [:mouse (assoc (canvas-pos element e) :kind :move)])))
        md (when mouse? (fn [e] (enqueue [:mouse (assoc (canvas-pos element e) :kind :down)])))
        mu (when mouse? (fn [e] (enqueue [:mouse (assoc (canvas-pos element e) :kind :up)])))]
    (js/window.addEventListener "keydown" kd)
    (when mouse?
      (.addEventListener element "mousemove" mm)
      (.addEventListener element "mousedown" md)
      (.addEventListener element "mouseup" mu))
    (fn []
      (js/window.removeEventListener "keydown" kd)
      (when mouse?
        (.removeEventListener element "mousemove" mm)
        (.removeEventListener element "mousedown" md)
        (.removeEventListener element "mouseup" mu)))))
