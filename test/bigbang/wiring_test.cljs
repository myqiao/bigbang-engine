(ns bigbang.wiring-test
  "引擎接线测试（新架构）：事件队列 + 画布/渲染策略注入 + 数据式绘制。
   假浏览器桩（假 DOM/假 rAF/假时钟）node 直跑——
   覆盖：init 双形态、事件队列顺序消化、tick 对账、stop-when、
   stop 拆装、鼠标事件、fade 模式、:on-draw 唯一绘制路径 + [:draw] 直绘逃生、:mount 挂载点接线。"
  (:require [cljs.test :refer [deftest is testing async]]
            [bigbang.core :as bb]
            [bigbang.graphics.surface :as surface]))

;; ---- 假浏览器桩 ----

(defn- fresh-fake-browser!
  "装一套假环境：document/canvas(ctx 记录调用)/window 事件/rAF 队列/可控时钟。
   返回各记录器。"
  []
  (let [fake-time   (atom 0)          ; performance.now 的返回值
        raf-q       (atom '())        ; 排队的 rAF 回调
        win-events  (atom {})         ; window 上注册的事件处理器
        win-removed (atom [])
        cnv-events  (atom {})         ; canvas 元素上注册的事件处理器
        ctx-calls   (atom [])         ; 假 ctx 收到的绘图指令 [:fillRect x y w h]
        appended    (atom [])         ; mount.appendChild 收到的元素
        mount-ids   (atom [])         ; getElementById 被查询过的 id（:mount 接线验证）
        ctx         (let [rec (fn [name]
                                (fn [& args]
                                  (swap! ctx-calls conj (into [name] args))))]
                      #js {:clearRect  (rec "clearRect")
                           :fillRect   (rec "fillRect")
                           :strokeRect (rec "strokeRect")
                           :fillText   (rec "fillText")
                           :drawImage  (rec "drawImage")})
        canvas      #js {:width                 0
                         :height                0
                         :getContext            (fn [_] ctx)
                         :addEventListener      (fn [ev f] (swap! cnv-events assoc ev f))
                         :removeEventListener   (fn [_ _] nil)
                         :getBoundingClientRect (fn [] #js {:left 0 :top 0})}
        mount       #js {:innerHTML  ""
                         :appendChild (fn [c] (swap! appended conj c))}]
    (aset js/globalThis "window" js/globalThis)
    (aset js/globalThis "addEventListener"    (fn [ev f] (swap! win-events assoc ev f)))
    (aset js/globalThis "removeEventListener" (fn [ev _f] (swap! win-removed conj ev)))
    (aset js/globalThis "performance" #js {:now (fn [] @fake-time)})
    (aset js/globalThis "requestAnimationFrame" (fn [cb] (swap! raf-q conj cb)))
    (aset js/globalThis "document" #js {:body #js {:style #js {}}
                                        :createElement (fn [_] canvas)
                                        :getElementById (fn [id] (swap! mount-ids conj id) mount)})
    {:fake-time fake-time :raf-q raf-q :win-events win-events
     :win-removed win-removed :cnv-events cnv-events
     :ctx-calls ctx-calls :appended appended :mount-ids mount-ids}))

(defn- drive-frame!
  "触发一帧：时钟前进 ms，执行排队的 rAF 回调。"
  [{:keys [fake-time raf-q]} ms]
  (when-let [cb (first @raf-q)]
    (swap! raf-q rest)
    (swap! fake-time + ms)
    (cb @fake-time)))

(defn- counter-example
  "带绘制记录的测试例题：每 tick :n+1；:renderer 不设 = 数据式默认路径"
  []
  (let [drawn (atom [])]
    {:drawn drawn
     :example {:init      (fn [_rng] {:n 0})
               :surface   [32 32]
               :tick-rate 20
               :on-tick   (fn [s] (update s :n inc))
               :on-draw   (fn [s]
                            (swap! drawn conj s)
                            [[:rect (:n s) 0 1 1 {:fill "#f60"}]])}}))

(defn- safe-done [done]
  (fn [e]
    (is false (str "启动失败: " (.-stack e)))
    (done)))

;; ---- 接线测试 ----

(deftest start!-runs-init-and-first-frame-uses-it
  (async done
    (let [fb (fresh-fake-browser!)
          {:keys [example drawn]} (counter-example)]
      (-> (bb/start! example)
          (.then (fn [stop-fn]
                   (testing "画布已挂载到 mount（:surface [w h] 引擎代建）"
                     (is (= 1 (count @(:appended fb)))))
                   (testing "第一帧画的就是 :init 产生的状态"
                     (is (= [{:n 0}] @drawn)))
                   (testing "solid 清屏已执行"
                     (is (some #(= "clearRect" (first %)) @(:ctx-calls fb))))
                   (stop-fn)
                   (done)))
          (.catch (safe-done done))))))

(deftest init-accepts-pure-data
  (testing ":init 纯数据形态：直接作为初始状态"
    (async done
      (let [_fb (fresh-fake-browser!)   ; 只装假环境（本测试不消费记录器）
            drawn (atom [])]
        (-> (bb/start! {:init      {:n 42}
                        :tick-rate 20
                        :on-tick   (fn [s] (update s :n inc))
                        :on-draw   (fn [s] (swap! drawn conj s) [[:rect]])
                        :surface   [32 32]})
            (.then (fn [stop-fn]
                     (is (= [{:n 42}] @drawn))
                     (stop-fn)
                     (done)))
            (.catch (safe-done done)))))))

(deftest start!-ticks-at-fixed-rate
  (async done
    (let [fb (fresh-fake-browser!)
          {:keys [example drawn]} (counter-example)]
      (-> (bb/start! example)
          (.then (fn [stop-fn]
                   ;; 60 帧 × 16ms（60fps）= 960ms → 960/20 = 48 步
                   (dotimes [_ 60]
                     (drive-frame! fb 16))
                   (is (= 48 (:n (last @drawn))))
                   (stop-fn)
                   (done)))
          (.catch (safe-done done))))))

(deftest event-queue-processed-at-frame-head-in-order
  (async done
    (let [fb (fresh-fake-browser!)
          drawn (atom [])
          example {:init      (fn [_] {:count 0})
                   :tick-rate 20
                   :on-key    (fn [s _k] (update s :count inc))
                   :on-draw   (fn [s] (swap! drawn conj s) [[:rect]])
                   :surface   [32 32]}]
      (-> (bb/start! example)
          (.then (fn [stop-fn]
                   (let [kd (get @(:win-events fb) "keydown")]
                     (testing "keydown 处理器已注册（window 上）"
                       (is (fn? kd)))
                     ;; 两条事件入队
                     (kd #js {:key "a"})
                     (kd #js {:key "b"})
                     (drive-frame! fb 16))
                   (testing "帧头消化：两条事件按到达顺序应用"
                     (is (= 2 (:count (last @drawn)))))
                   (stop-fn)
                   (done)))
          (.catch (safe-done done))))))

(deftest mouse-events-reach-handler
  (async done
    (let [fb (fresh-fake-browser!)
          drawn (atom [])
          example {:init      (fn [_] {})
                   :tick-rate 20
                   :on-mouse  (fn [s pos] (assoc s :last pos))
                   :on-draw   (fn [s] (swap! drawn conj s) [[:rect]])
                   :surface   [32 32]}]
      (-> (bb/start! example)
          (.then (fn [stop-fn]
                   (let [md (get @(:cnv-events fb) "mousedown")]
                     (testing "鼠标处理器已注册在画布元素上"
                       (is (fn? md)))
                     (md #js {:clientX 30 :clientY 40})
                     (drive-frame! fb 16))
                   (testing "鼠标位置换算为画布内坐标并注入状态"
                     (is (= {:x 30 :y 40 :kind :down} (:last (last @drawn)))))
                   (stop-fn)
                   (done)))
          (.catch (safe-done done))))))

(deftest stop-when-stops-the-loop
  (async done
    (let [fb (fresh-fake-browser!)
          {:keys [example drawn]} (counter-example)
          example (assoc example :stop-when (fn [s] (>= (:n s) 3)))]
      (-> (bb/start! example)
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
      (-> (bb/start! example)
          (.then (fn [stop-fn]
                   (stop-fn)
                   (testing "stop 后驱动帧：循环已死，不再绘制、不再排帧"
                     (drive-frame! fb 16)
                     (is (empty? @(:raf-q fb)))
                     (is (= 1 (count @drawn))))  ; 只有第一帧那一次
                   (done)))
          (.catch (safe-done done))))))

(deftest fade-clear-mode-uses-alpha-fill
  (async done
    (let [fb (fresh-fake-browser!)]
      (-> (bb/start! {:init      (fn [_] {})
                      :tick-rate 20
                      :on-draw   (fn [_s] [[:rect]])
                      :clear-mode :fade})
          (.then (fn [stop-fn]
                   (testing "fade 模式：不用 clearRect，用半透明 fillRect 覆盖"
                     (is (some #(= "fillRect" (first %)) @(:ctx-calls fb)))
                     (is (not-any? #(= "clearRect" (first %)) @(:ctx-calls fb))))
                   (stop-fn)
                   (done)))
          (.catch (safe-done done))))))

(deftest surface-tuple-configures-fill-and-page-bg
  (async done
    (let [fb (fresh-fake-browser!)]
      (-> (bb/start! {:init      (fn [_] {})
                      :on-draw   (fn [_s] [])
                      :tick-rate 20
                      :surface   [32 32 "#101018" "#0a0a12"]})
          (.then (fn [stop-fn]
                   (testing "四元组第 4 项 → 启动时设 body 页面底色"
                     (is (= "#0a0a12" (.. js/document -body -style -background))))
                   (testing "四元组第 3 项 → solid 清屏铺底色（fillRect 覆盖上一帧，不再透明擦除）"
                     (is (some #(= ["fillRect" 0 0 32 32] %) @(:ctx-calls fb)))
                     (is (not-any? #(= "clearRect" (first %)) @(:ctx-calls fb))))
                   (stop-fn)
                   (done)))
          (.catch (safe-done done))))))

(deftest mount-defaults-to-bigbang-app
  (async done
    (let [fb (fresh-fake-browser!)
          {:keys [example]} (counter-example)]
      (-> (bb/start! example)
          (.then (fn [stop-fn]
                   (testing "未配置 :mount → 引擎按默认 id 查找挂载点"
                     (is (= ["bigbang-app"] @(:mount-ids fb))))
                   (testing "画布挂到查到的宿主元素下"
                     (is (= 1 (count @(:appended fb)))))
                   (stop-fn)
                   (done)))
          (.catch (safe-done done))))))

(deftest mount-id-configurable-via-contract
  (async done
    (let [fb (fresh-fake-browser!)]
      (-> (bb/start! {:init      (fn [_] {})
                      :mount     "ex01"
                      :surface   [32 32]
                      :tick-rate 20
                      :on-draw   (fn [_s] [[:rect]])})
          (.then (fn [stop-fn]
                   (testing "契约 :mount 指定 id → 引擎按它查找挂载点"
                     (is (= ["ex01"] @(:mount-ids fb))))
                   (stop-fn)
                   (done)))
          (.catch (safe-done done))))))

(deftest draw-command-is-the-imperative-escape
  (async done
    (let [fb (fresh-fake-browser!)]
      (-> (bb/start! {:init      (fn [_] {:x 5})
                      :surface   [32 32]
                      :tick-rate 20
                      :on-draw   (fn [s] [[:draw (fn [c] (surface/rect! c (:x s) 0 1 1 {:fill "#f60"}))]])})
          (.then (fn [stop-fn]
                   (testing "逃生口：[:draw f] 把画布交给 f 直绘，动作落 ctx"
                     (is (some #(= ["fillRect" 5 0 1 1] %) @(:ctx-calls fb))))
                   (stop-fn)
                   (done)))
          (.catch (safe-done done))))))

(deftest missing-on-draw-fails-loud
  (let [_fb (fresh-fake-browser!)]
    (testing "缺 :on-draw → start! 同步响亮失败（归一化先于启动）"
      (is (thrown-with-msg? js/Error #"on-draw"
            (bb/start! {:init (fn [_] {}) :surface [32 32] :tick-rate 20}))))))
