(ns bigbang.wiring-test
  "start! 全链路接线测试：假浏览器桩（假 DOM/假 rAF/假时钟），node 直跑。
   覆盖引擎与平台的接线层——init 是否执行、tick 次数、to-draw 注入、
   stop-when 生效、stop 拆装、按键分发。init 丢失这类 bug 当场爆红。"
  (:require [cljs.test :refer [deftest is testing async]]
            [bigbang.core :as bb]
            [bigbang.input :as input]))

;; ---- 假浏览器桩 ----

(defn- fresh-fake-browser!
  "装一套假环境：document/canvas(ctx 记录调用)/window 事件/rAF 队列/可控时钟。
   返回各记录器。"
  []
  (let [fake-time   (atom 0)          ; performance.now 的返回值
        raf-q       (atom '())        ; 排队的 rAF 回调
        win-events  (atom {})         ; window 上注册的事件处理器
        win-removed (atom [])
        ctx-calls   (atom [])         ; 假 ctx 收到的绘图指令 [:fillRect x y w h]
        appended    (atom [])         ; mount.appendChild 收到的元素
        ctx         (let [rec (fn [name]
                                (fn [& args]
                                  (swap! ctx-calls conj (into [name] args))))]
                      #js {:clearRect  (rec "clearRect")
                           :fillRect   (rec "fillRect")
                           :strokeRect (rec "strokeRect")
                           :fillText   (rec "fillText")
                           :drawImage  (rec "drawImage")})
        canvas      #js {:width               0
                         :height              0
                         :getContext          (fn [_] ctx)
                         :addEventListener    (fn [_ _] nil)
                         :removeEventListener (fn [_ _] nil)}
        mount       #js {:innerHTML  ""
                         :appendChild (fn [c] (swap! appended conj c))}]
    (aset js/globalThis "window" js/globalThis)
    (aset js/globalThis "addEventListener"    (fn [ev f] (swap! win-events assoc ev f)))
    (aset js/globalThis "removeEventListener" (fn [ev _f] (swap! win-removed conj ev)))
    (aset js/globalThis "performance" #js {:now (fn [] @fake-time)})
    (aset js/globalThis "requestAnimationFrame" (fn [cb] (swap! raf-q conj cb)))
    (aset js/globalThis "document" #js {:createElement (fn [_] canvas)
                                        :getElementById (fn [_] mount)})
    {:fake-time fake-time :raf-q raf-q :win-events win-events
     :win-removed win-removed :ctx-calls ctx-calls :appended appended :mount mount}))

(defn- drive-frame!
  "触发一帧：时钟前进 ms，执行排队的 rAF 回调。"
  [{:keys [fake-time raf-q]} ms]
  (when-let [cb (first @raf-q)]
    (swap! raf-q rest)
    (swap! fake-time + ms)
    (cb @fake-time)))

(defn- counter-example
  "带独立绘制记录的测试例题：每 tick :n+1。"
  []
  (let [drawn (atom [])]
    {:drawn drawn
     :example {:init      (fn [_rng] {:n 0})
               :tick-rate 20
               :on-tick   (fn [s] (update s :n inc))
               :to-draw   (fn [s _assets] (swap! drawn conj s))
               :canvas    {:width 32 :height 32}}}))

(defn- safe-done [done]
  (fn [e]
    (is false (str "启动失败: " (.-stack e)))
    (done)))

;; ---- 接线测试 ----

(deftest start!-runs-init-and-first-frame-uses-it
  (async done
    (let [fb (fresh-fake-browser!)
          {:keys [example drawn]} (counter-example)]
      (-> (bb/start! example (:mount fb))
          (.then (fn [stop-fn]
                   (testing "canvas 已装入 mount"
                     (is (= 1 (count @(:appended fb)))))
                   (testing "第一帧画的就是 :init 产生的状态（init 丢失当场爆红）"
                     (is (= [{:n 0}] @drawn)))
                   (testing "solid 清屏已执行"
                     (is (some #(= "clearRect" (first %)) @(:ctx-calls fb))))
                   (stop-fn)
                   (done)))
          (.catch (safe-done done))))))

(deftest start!-ticks-at-fixed-rate
  (async done
    (let [fb (fresh-fake-browser!)
          {:keys [example drawn]} (counter-example)]
      (-> (bb/start! example (:mount fb))
          (.then (fn [stop-fn]
                   ;; 60 帧 × 16ms（60fps）= 960ms → 960/20 = 48 步
                   (dotimes [_ 60]
                     (drive-frame! fb 16))
                   (is (= 48 (:n (last @drawn))))
                   (stop-fn)
                   (done)))
          (.catch (safe-done done))))))

(deftest stop-when-stops-the-loop
  (async done
    (let [fb (fresh-fake-browser!)
          {:keys [example drawn]} (counter-example)
          example (assoc example :stop-when (fn [s] (>= (:n s) 3)))]
      (-> (bb/start! example (:mount fb))
          (.then (fn [_stop]
                   (dotimes [_ 20]
                     (drive-frame! fb 16))
                   (testing "到达条件后循环停止：不再有排队的帧"
                     (is (empty? @(:raf-q fb))))
                   (testing "状态停在触发那一刻"
                     (is (= 3 (:n (last @drawn)))))
                   (done)))
          (.catch (safe-done done))))))

(deftest stop-fn-tears-down-and-silences-loop
  (async done
    (let [fb (fresh-fake-browser!)
          {:keys [example drawn]} (counter-example)]
      (-> (bb/start! example (:mount fb))
          (.then (fn [stop-fn]
                   (stop-fn)
                   (testing "stop 后驱动帧：循环已死，不再绘制、不再排帧"
                     (drive-frame! fb 16)
                     (is (empty? @(:raf-q fb)))
                     (is (= 1 (count @drawn))))  ; 只有第一帧那一次
                   (done)))
          (.catch (safe-done done))))))

(deftest on-key-swaps-state
  (async done
    (let [fb (fresh-fake-browser!)
          drawn (atom [])
          example {:init      (fn [_rng] {:count 0})
                   :tick-rate 20
                   :on-key    (fn [s _k] (update s :count inc))
                   :to-draw   (fn [s _a] (swap! drawn conj s))
                   :canvas    {:width 32 :height 32}}]
      (-> (bb/start! example (:mount fb))
          (.then (fn [stop-fn]
                   (let [kd (get @(:win-events fb) "keydown")]
                     (testing "keydown 处理器已注册"
                       (is (fn? kd)))
                     (testing "按键事件分发进纯函数并换出新状态"
                       (kd #js {:key "ArrowLeft" :preventDefault (fn [])})
                       (drive-frame! fb 16)  ; 下一帧把新状态画出来
                       (is (= {:count 1} (last @drawn)))))
                   (stop-fn)
                   (done)))
          (.catch (safe-done done))))))

(deftest blur-clears-stuck-keys
  (async done
    (let [fb (fresh-fake-browser!)
          {:keys [example]} (counter-example)]
      (-> (bb/start! example (:mount fb))
          (.then (fn [stop-fn]
                   (let [kd   (get @(:win-events fb) "keydown")
                         blur (get @(:win-events fb) "blur")]
                     (testing "失焦处理器已注册"
                       (is (fn? blur)))
                     (kd #js {:key "ArrowLeft" :preventDefault (fn [])})
                     (testing "按键进入 keys-down 集合"
                       (is (= #{"ArrowLeft"} (input/keys-down))))
                     (testing "窗口失焦：卡住的键全部清空（否则回来后图标自己飘）"
                       (blur)
                       (is (empty? (input/keys-down)))))
                   (stop-fn)
                   (done)))
          (.catch (safe-done done))))))
