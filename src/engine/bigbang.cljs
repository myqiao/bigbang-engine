(ns engine.bigbang
  "big-bang 内核（ARCHITECTURE.md 第 2 章）：项目唯一的\"框架\"部分。
   - accumulator 固定步长循环：逻辑每 tick-rate ms 走一步，渲染每帧都跑；
   - dt 上限 100ms：死亡螺旋补丁，切后台回来丢弃积压（\"暂停后继续\"）；
   - 素材 preload：全部加载完才进循环，注入 :to-draw 第 2 参数；
   - 引擎持有全项目唯一的可变点——内部一个指针存当前状态值；
     例题 handler 全是纯函数，返回新状态。"
  (:require [engine.canvas :as c]
            [engine.input :as input]))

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

;; ---- 素材 preload（异步隔离在循环之外，ARCHITECTURE.md 第 4 章）----

(defn- load-assets
  "例题声明 {:star \"assets/star.bmp\"} → 全部加载完 →
   返回 Promise<{:star {:img :w :h}}>（正好是 canvas/sprite 的参数）。"
  [declared]
  (let [pairs (map (fn [[k src]]
                     (.then (c/load-image src)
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
   stop-fn 拆掉监听、停掉循环（hash 路由切换例题时用）。"
  [{:keys [init tick-rate on-tick on-key on-mouse to-draw stop-when
           clear-mode canvas assets]
    :or   {tick-rate default-tick-rate
           clear-mode :solid}}
   mount]
  (let [{:keys [width height]} (or canvas {:width 640 :height 480})
        cnv     (c/make width height)
        ctx     (.getContext cnv "2d")]
    (-> (load-assets assets)
        (.then (fn [loaded]
                 (let [state    (atom (init default-rng))  ; ← 全项目唯一的可变点
                       running  (atom true)
                       teardown-input (atom (fn []))
                       draw!    (fn []
                                  (case clear-mode
                                    :fade (c/fade! ctx width height fade-alpha)
                                    (c/clear! ctx width height))
                                  (when to-draw (to-draw @state loaded ctx)))
                       stop!    (fn []
                                  (reset! running false)
                                  (@teardown-input))]
                   ;; 事件监听：分发进纯函数，换出新状态
                   (reset! teardown-input
                           (input/listen! cnv
                                          (when on-key   (fn [k]   (swap! state on-key k)))
                                          (when on-mouse (fn [pos] (swap! state on-mouse pos)))))
                   (.appendChild mount cnv)
                   ;; 主循环：accumulator 固定步长
                   ((fn frame [t-last acc]
                      (when @running
                        (let [t   (now)
                              dt  (min dt-cap (- t t-last))
                              acc (+ acc dt)
                              ;; 一帧内可能补多步（掉帧恢复）
                              acc (if on-tick
                                    (loop [a acc]
                                      (if (>= a tick-rate)
                                        (do (swap! state on-tick)
                                            (recur (- a tick-rate)))
                                        a))
                                    acc)]
                          (draw!)
                          (if (and stop-when (stop-when @state))
                            (stop!)
                            (js/requestAnimationFrame #(frame t acc))))))
                    (now) 0)
                   stop!)))
        (.catch (fn [e] (js/console.error "bigbang 启动失败:" e))))))
