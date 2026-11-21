(ns bigbang.core
  "big-bang 内核（ARCHITECTURE.md 第 2 章）：项目唯一的\"框架\"部分。
   - accumulator 固定步长循环：逻辑每 tick-rate ms 走一步，渲染每帧都跑；
     循环数学抽成纯函数 accumulate，node 直测无 DOM；
   - dt 上限 100ms：死亡螺旋补丁，切后台回来丢弃积压（\"暂停后继续\"）；
   - 素材 preload：全部加载完才进循环，注入 :to-draw 第 2 参数；
   - 引擎持有全项目唯一的可变点——内部一个指针存当前状态值；
     例题 handler 全是纯函数，返回新状态。"
  (:require [bigbang.canvas :as c]
            [bigbang.target :as t]
            [bigbang.input :as input]))

(def dt-cap 100)            ; 积压上限（ms），超过直接丢弃
(def default-tick-rate 20)  ; 对应书里 TTimer.Interval=20
(def fade-alpha 0.2)        ; :clear-mode :fade 的覆盖强度

(defn now []
  (js/performance.now))

(defn default-rng
  "随机源，:init 收到的注入参数。多态：无参给浮点，给 n 给 [0,n) 整数。
   要复现同一局时替换为固定种子的实现即可。"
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

;; ---- 素材 preload（异步隔离在循环之外，ARCHITECTURE.md 第 4 章）----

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
   返回 Promise<{:star {:img :w :h}}>（正好是 draw/sprite 的参数）。"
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

;; ---- 启动 ----

(defn start!
  "启动一个例题。ex 为例题 map（契约见 ARCHITECTURE.md 第 2 章）：
     {:init :tick-rate :on-tick :on-key :on-mouse :to-draw
      :stop-when :clear-mode :canvas :assets}
   mount 为挂载点 DOM 元素，canvas 由引擎创建并装入。
   返回 Promise<stop-fn>：素材加载完、循环就绪后 resolve；
   stop-fn 拆掉监听、停掉循环（页面切换/测试用）。"
  [{:keys [init tick-rate on-tick on-key on-mouse to-draw stop-when
           clear-mode canvas assets]
    :or   {tick-rate default-tick-rate
           clear-mode :solid}}
   mount]
  (let [{:keys [width height]} (or canvas {:width 640 :height 480})
        surface (c/surface! width height)]
    (-> (load-assets assets)
        (.then (fn [loaded]
                 (let [state    (atom (init default-rng))  ; ← 全项目唯一的可变点
                       running  (atom true)
                       teardown-input (atom (fn []))
                       draw!    (fn []
                                  (binding [t/*surface* surface]  ; 本帧的绘制目标
                                    (case clear-mode
                                      :fade (t/fade fade-alpha)
                                      (t/clear))
                                    (when to-draw (to-draw @state loaded))))
                       stop!    (fn []
                                  (reset! running false)
                                  (@teardown-input))]
                   ;; 事件监听：分发进纯函数，换出新状态
                   (reset! teardown-input
                           (input/listen! (c/element surface)
                                          (when on-key   (fn [k]   (swap! state on-key k)))
                                          (when on-mouse (fn [pos] (swap! state on-mouse pos)))))
                   (.appendChild mount (c/element surface))
                   ;; 主循环：accumulator 固定步长（数学在 accumulate，纯函数）
                   ((fn frame [t-last acc]
                      (when @running
                        (let [t      (now)
                              dt     (cap-dt (- t t-last))
                              [s acc] (accumulate @state acc dt tick-rate on-tick)]
                          (reset! state s)
                          (draw!)
                          (if (and stop-when (stop-when @state))
                            (stop!)
                            (js/requestAnimationFrame #(frame t acc))))))
                    (now) 0)
                   stop!)))
        (.catch (fn [e] (js/console.error "bigbang 启动失败:" e))))))
