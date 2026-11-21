(ns bigbang.input
  "键鼠平台状态（ARCHITECTURE.md 第 5 章）：
   - keys-down 集合：\"按住方向键持续移动\"语义，供 :on-tick 内查询；
   - 鼠标坐标缓存；
   - 事件监听的安装/拆装由 listen! 完成，分发回调回 bigbang。
   这些是引擎拥有的平台状态，不进例题的不可变 state。")

(defonce ^:private keys-down* (atom #{}))
(defonce ^:private mouse* (atom {:x 0 :y 0 :kind :move}))

(defn keys-down
  "当前按住的键集合（元素为 KeyboardEvent.key 原文）。"
  [] @keys-down*)

(defn down?
  "某键当前是否按住。"
  [k]
  (contains? @keys-down* k))

(defn mouse
  "最近一次鼠标事件坐标 {:x :y :kind}，kind ∈ :move/:down/:up。"
  [] @mouse*)

(defn- canvas-pos
  "事件坐标换算到 canvas 内部坐标系。"
  [cnv e]
  (let [r (.getBoundingClientRect cnv)]
    {:x (- (.-clientX e) (.-left r))
     :y (- (.-clientY e) (.-top r))}))

(defn listen!
  "安装监听：window 上的 keydown/keyup，canvas 上的 mousemove/mousedown/mouseup。
   kbd-fn(k) 在 keydown 时收到按键字符串（引擎分发 :on-key）；
   mouse-fn(pos) 收到 {:x :y :kind}（引擎分发 :on-mouse）。
   返回拆装函数。"
  [cnv kbd-fn mouse-fn]
  (let [kd (fn [e]
             ;; 方向键/空格阻止页面滚动
             (when (contains? #{"ArrowLeft" "ArrowRight" "ArrowUp" "ArrowDown" " "} (.-key e))
               (.preventDefault e))
             (swap! keys-down* conj (.-key e))
             (when kbd-fn (kbd-fn (.-key e))))
        ku (fn [e]
             (swap! keys-down* disj (.-key e)))
        bl (fn [_e]
             ;; 窗口失焦（alt-tab 等）时 keyup 永远不会来，
             ;; 卡住的键全部清空——否则回来后图标自己飘
             (reset! keys-down* #{}))
        mm (fn [e]
             (let [pos (assoc (canvas-pos cnv e) :kind :move)]
               (reset! mouse* pos)
               (when mouse-fn (mouse-fn pos))))
        md (fn [e]
             (let [pos (assoc (canvas-pos cnv e) :kind :down)]
               (reset! mouse* pos)
               (when mouse-fn (mouse-fn pos))))
        mu (fn [e]
             (let [pos (assoc (canvas-pos cnv e) :kind :up)]
               (reset! mouse* pos)
               (when mouse-fn (mouse-fn pos))))]
    (js/window.addEventListener "keydown" kd)
    (js/window.addEventListener "keyup" ku)
    (js/window.addEventListener "blur" bl)
    (.addEventListener cnv "mousemove" mm)
    (.addEventListener cnv "mousedown" md)
    (.addEventListener cnv "mouseup" mu)
    (fn []
      (js/window.removeEventListener "keydown" kd)
      (js/window.removeEventListener "keyup" ku)
      (js/window.removeEventListener "blur" bl)
      (.removeEventListener cnv "mousemove" mm)
      (.removeEventListener cnv "mousedown" md)
      (.removeEventListener cnv "mouseup" mu)
      (reset! keys-down* #{}))))
