(ns bigbang.core
  "big-bang 内核（新架构）：事件队列 + 画布注入 + 命令解释。
   - 事件队列：键盘/鼠标事件入队（唯一可变桥），每帧开头统一消化——
     顺序确定，可回放；state 纯参数流，无状态指针；
   - 画布注入：主画布由页面用绘图库创建挂载（:surface 注入 ISurface），
     或给 [w h] 由引擎代建+挂载到 :mount（默认 bigbang-app）；
   - 绘制唯一路径：on-draw 产命令清单（数据）→ render! 解释落画布——
     全项目唯一副作用出口；逃生 = 清单里的 [:draw f] 命令（临时直绘，罕见）；
   - accumulate 固定步长（纯函数）+ dt 上限（死亡螺旋保护）。
   契约与设计详见 ARCHITECTURE.md。"
  (:require [bigbang.graphics.interpreter :as interpreter]
            [bigbang.graphics.surface :as surface]
            [bigbang.graphics.surface.bitmap :refer [bitmap]]
            [bigbang.input :as input]))

(def dt-cap 100)            ; 积压上限（ms），超过直接丢弃
(def default-tick-rate 20)  ; 对应书里 TTimer.Interval=20
(def fade-alpha 0.2)        ; :clear-mode :fade 的覆盖强度
(def default-mount "bigbang-app")  ; :mount 缺省挂载点 id

(defn now []
  (js/performance.now))

(defn default-rng
  "随机源。多态：无参给浮点，给 n 给 [0,n) 整数。"
  ([] (js/Math.random))
  ([n] (js/Math.floor (* n (js/Math.random)))))

(defn cap-dt
  "死亡螺旋补丁：切后台回来 rAF 暂停数秒，积压最多补 dt-cap，
   超过直接丢弃，语义为\"暂停后继续\"。"
  [dt]
  (min dt-cap dt))

(defn accumulate
  "固定步长循环的纯数学：把 dt 并入 acc，每 tick-ms 走一步 on-tick，
   直到 acc 不足一步。返回 [state' acc']（acc 保留余数跨帧累计）。
   on-tick 为 nil 或 tick-ms 非正时不走步。"
  [state acc dt tick-ms on-tick]
  (let [acc (+ acc dt)]
    (if (and on-tick (pos? tick-ms))
      (loop [s state, a acc]
        (if (>= a tick-ms)
          (recur (on-tick s) (- a tick-ms))
          [s a]))
      [state acc])))

;; ---- 素材 preload（异步隔离在循环之外）----

(defn- load-image
  "加载一张图片，返回 Promise<HTMLImageElement>。BMP 浏览器可直接解码。"
  [src]
  (js/Promise.
   (fn [resolve reject]
     (let [img (js/Image.)]
       (set! (.-onload img) #(resolve img))
       (set! (.-onerror img) #(reject (str "素材加载失败: " src)))
       (set! (.-src img) src)))))

(defn- load-assets
  "例题声明 {:star \"assets/star.bmp\"} → 全部加载完 →
   返回 Promise<{:star {:img :w :h}}>（正好是 image 命令的图源）。"
  [declared]
  (let [pairs (map (fn [[k src]]
                     (.then (load-image src)
                            (fn [img]
                              [k {:img img
                                  :w   (.-naturalWidth img)
                                  :h   (.-naturalHeight img)}])))
                   declared)]
    (.then (js/Promise.all (into-array pairs))
           (fn [arr] (into {} (js->clj arr))))))

;; ---- 契约归一化（配置项可以是值，也可以是描述）----

(defn- coerce-init
  ":init 双形态：纯数据（常量初始状态）或 fn[rng]→state（随机/计算初值）。"
  [init rng]
  (if (fn? init) (init rng) init))

(defn- coerce-mount
  ":mount 元素 id → 宿主 DOM 元素（仅 :surface 为 [w h] 引擎代建时使用）。
   页面上找不到就响亮失败。"
  [id]
  (or (.getElementById js/document id)
      (throw (ex-info (str "挂载点不存在：<div id=\"" id "\"> —— 请在页面提供该元素，或在契约中用 :mount 指定")
                      {:id id}))))

(defn- coerce-surface
  ":surface 双形态：ISurface 对象（页面创建并挂载，引擎不碰挂载）
   或 [w h]（引擎代建 Surface 并挂载到 :mount 元素，惰性查找——
   注入 ISurface 时完全不碰挂载点）。"
  [s mount-id]
  (if (satisfies? surface/ISurface s)
    s
    (let [c (bitmap (first s) (second s))]
      (surface/mount! c (coerce-mount mount-id))
      c)))

(defn- drain!
  "取走队列中的全部待处理事件（帧内同步执行，事件回调不会穿插）。"
  [queue]
  (let [events @queue]
    (reset! queue [])
    events))

;; ---- 启动 ----

(def frame-error-installed (atom false))

(defn- install-frame-error-reporter!
  "开发期错误可见性：帧循环里的异常（rAF 回调）是 uncaught——静默死循环、
   画面停在半路。装一次全局监听：错误打到 console 并写进页面标题（一眼可见）。"
  []
  (when-not @frame-error-installed
    (reset! frame-error-installed true)
    (js/window.addEventListener
     "error"
     (fn [e]
       (let [msg (str "bigbang 帧异常: " (.-message e))]
         (js/console.error msg (.-error e))
         (set! (.. js/document -title) msg))))))

(defn start!
  "启动一个世界。ex 契约（唯一参数）：
     {:init      初始状态（纯数据）或 fn[rng]→state
      :mount     挂载元素 id（默认 \"bigbang-app\"，通常不设；仅 :surface 为向量时使用）
      :surface   [w h]                          引擎代建+挂载（solid 清屏=透明擦除）
                 [w h fill page-bg]             四元组（ADR #24）：fill=solid 清屏铺的底色
                                                （防透明洞），page-bg=body 页面底色；
                 或 ISurface 对象（页面创建并挂载，页面自管底色）
      :tick-rate 固定步长 ms（默认 20）
      :on-tick   fn[state]→state'             时间推进（纯函数）
      :on-key    fn[state key]→state'         事件经队列，每帧头消化
      :on-mouse  fn[state pos]→state'         pos = {:x :y :kind}
      :on-draw   绘图 handler（唯一绘制路径）：fn[state]→命令清单（纯函数）
                 形参按需声明，assets 永远尾随：用素材才写 fn[state assets]；
                 清单里可放 [:draw f] 命令临时直绘（逃生口，罕见）
      :stop-when fn[state]→bool
      :clear-mode :solid | :fade              fade 为残影（铺底色只属 solid，fade 忽略 fill）
      :assets    {:k \"路径\"}                 素材预加载}
   返回 Promise<stop-fn>（素材异步加载完成后 resolve；stop-fn 停止循环、拆除监听）。
   注意：:on-mouse 需要背后有 DOM 元素的画布（位图）；注入 svg/recorder 时
   无元素可绑，提供 :on-mouse 会响亮报错。"
  [ex]
  (let [{:keys [init on-tick on-key on-mouse on-draw stop-when
                tick-rate surface clear-mode mount]
         :or  {tick-rate default-tick-rate
               clear-mode :solid
               mount    default-mount}} ex
        _       (or on-draw (throw (ex-info "缺 :on-draw——绘图 handler 为 fn[state]→命令清单（清单里可放 [:draw f] 临时直绘）" {})))
        [sw sh fill page-bg] (if (vector? surface) surface [nil nil nil nil])
        _       (when page-bg
                  (set! (.. js/document -body -style -background) page-bg))
        tick-ms  (or tick-rate default-tick-rate)
        _       (install-frame-error-reporter!)
        main     (coerce-surface surface mount)
        _       (when (and on-mouse (nil? (surface/element main)))
                  (throw (ex-info "提供了 :on-mouse，但画布没有 DOM 元素（svg/recorder 实现）——鼠标事件无处绑定，请注入位图画布" {})))]
    (-> (load-assets (:assets ex))
        (.then (fn [assets]
                 (let [queue    (atom [])              ; 事件队列（唯一可变桥）
                       running  (atom true)
                       teardown (input/listen! (surface/element main)
                                               #(swap! queue conj %))
                       stop!    (fn []
                                  (reset! running false)
                                  (teardown))
                       render-frame! (fn [state]
                                       (case clear-mode
                                         :fade (surface/fade! main fade-alpha)
                                         ;; solid：有 fill 铺底色（覆盖上一帧，防透明洞），无 fill 透明擦除
                                         (if fill
                                           (surface/rect! main 0 0 sw sh {:fill fill})
                                           (surface/clear! main)))
                                       (interpreter/render! main (on-draw state assets)))
                       handle-ev (fn [state event]
                                   (case (first event)
                                     :key   (if-let [f on-key]   (f state (second event)) state)
                                     :mouse (if-let [f on-mouse] (f state (second event)) state)
                                     state))]
                   ;; 主循环：state 纯参数流（无状态指针）
                   ((fn frame [state t-last acc]
                      (when @running
                        (let [t   (now)
                              dt  (cap-dt (- t t-last))
                              ;; ① 消化事件队列（按到达顺序，先于 tick）
                              state (reduce handle-ev state (drain! queue))
                              ;; ② 固定步长推进（纯函数 accumulate）
                              [state acc] (accumulate state acc dt tick-ms on-tick)]
                          (render-frame! state)
                          (if (and stop-when (stop-when state))
                            (stop!)
                            (js/requestAnimationFrame #(frame state t acc))))))
                    (coerce-init init default-rng) (now) 0)
                   stop!)))
        (.catch (fn [e] (js/console.error "bigbang 启动失败:" e))))))
