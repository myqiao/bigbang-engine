(ns bigbang.graphics.interpreter-test
  "命令解释器测试：清单逐条落到记录器/SVG 画布，零 DOM（node 直跑）。"
  (:require [cljs.test :refer [deftest is testing]]
            [clojure.string :as str]
            [bigbang.graphics.surface :as surface]
            [bigbang.graphics.surface.recorder :refer [recorder calls]]
            [bigbang.graphics.surface.svg :refer [svg svg-str]]
            [bigbang.graphics.interpreter :refer [render!]]))

(deftest render-logs-commands-in-order
  (let [c (recorder 100 100)]
    (render! c [[:rect 0 0 50 50 {:fill "#f60"}]
                [:circle 25 25 10 {:fill "#fff"}]
                [:text "hi" 10 10 {:fill "#ccc"}]])
    (testing "命令按顺序落到记录器（后画的盖前面）"
      (is (= [[:rect 0 0 50 50 {:fill "#f60"}]
              [:circle 25 25 10 {:fill "#fff"}]
              [:text "hi" 10 10 {:fill "#ccc"}]]
             (calls c))))))

(deftest render-nil-is-noop
  (let [c (recorder 100 100)]
    (render! c nil)
    (is (= [] (calls c)))))

(deftest unknown-command-is-ignored
  (testing "未知命令忽略：前向兼容，词汇表随例题生长"
    (let [c (recorder 100 100)]
      (render! c [[:foo 1 2 3]
                  [:rect 0 0 1 1 {}]])
      (is (= [[:rect 0 0 1 1 {}]] (calls c))))))

(deftest translate-scopes-nested-commands
  (let [c (recorder 100 100)]
    (render! c [[:translate 10 20 [[:rect 0 0 5 5 {:fill "#fff"}]]]])
    (is (= [[:save]
            [:translate 10 20]
            [:rect 0 0 5 5 {:fill "#fff"}]
            [:restore]]
           (calls c)))))

(deftest render-returns-canvas-for-chaining
  (let [c (recorder 100 100)]
    (is (= c (render! c [])))))

(deftest svg-backend-produces-markup
  (let [c (svg 100 100)]
    (render! c [[:rect 1 2 30 40 {:fill "#f60"}]
                [:circle 50 50 10 {:stroke "#fff"}]])
    (let [s (svg-str c)]
      (testing "SVG 头带显式尺寸 + viewBox（否则内联显示会撑满容器）"
        (is (str/includes? s "<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"100\" height=\"100\" viewBox=\"0 0 100 100\">")))
      (testing "无 fill 时 fill=none（对齐位图语义：不填色）"
        (is (str/includes? s "<rect x=\"1\" y=\"2\" width=\"30\" height=\"40\" fill=\"#f60\"/>"))
        (is (str/includes? s "<circle cx=\"50\" cy=\"50\" r=\"10\" fill=\"none\" stroke=\"#fff\"/>"))))))

(deftest svg-clear-resets-content
  (let [c (svg 100 100)]
    (render! c [[:rect 0 0 1 1 {:fill "#000"}]])
    (is (str/includes? (svg-str c) "<rect"))
    (surface/clear! c)
    (is (not (str/includes? (svg-str c) "<rect")))))

(deftest svg-escapes-text
  (let [c (svg 100 100)]
    (render! c [[:text "<b>&" 5 5 {}]])
    (is (str/includes? (svg-str c) "&lt;b&gt;&amp;"))))

(deftest svg-translate-wraps-group
  (let [c (svg 100 100)]
    (render! c [[:translate 10 20 [[:circle 0 0 5 {:fill "#fff"}]]]])
    (let [s (svg-str c)]
      (is (str/includes? s "<g transform=\"translate(10,20)\">"))
      (is (str/includes? s "</g>")))))

(deftest stamping-canvas-onto-canvas
  (testing "画布当图源：离屏/别的画布可以盖到当前画布上"
    (let [src (recorder 80 60)
          dst (recorder 100 100)]
      (render! dst [[:draw-image src 10 20]])
      (is (= [[:draw-image src 10 20]] (calls dst))))))

(deftest svg-mount-injects-live-snapshot
  (testing "svg 可挂载：注入当前快照，之后绘制实时刷新宿主"
    (let [c (svg 100 100)
          host #js {}]
      (surface/mount! c host)
      (is (str/includes? (.-innerHTML host) "<svg"))
      (render! c [[:rect 1 2 30 40 {:fill "#f60"}]])
      (is (str/includes? (.-innerHTML host) "<rect x=\"1\" y=\"2\"")))))

(deftest svg-unmount-detaches-but-keeps-content
  (testing "unmount：撤下宿主显示，内容保留在对象里，可再挂载"
    (let [c (svg 100 100)
          host #js {}]
      (surface/mount! c host)
      (render! c [[:rect 1 2 30 40 {:fill "#f60"}]])
      (surface/unmount! c)
      (is (= "" (.-innerHTML host)))
      (surface/mount! c host)
      (is (str/includes? (.-innerHTML host) "<rect x=\"1\" y=\"2\"")))))

(deftest image-unwraps-assets-entry
  (testing "image 命令图源：assets 条目 {:img :w :h} 自动解包，裸元素/ISurface 直通"
    (let [c (recorder 100 100)
          el (js-obj "tag" "fake-img")]
      (render! c [[:draw-image {:img el :w 16 :h 16} 5 6]
                  [:draw-image el 7 8]])
      (is (= [[:draw-image el 5 6]
              [:draw-image el 7 8]]
             (calls c))))))

(deftest image-nil-source-throws-loud
  (testing "图源为 nil（assets 忘声明/键名错）→ 解释器精确报错，而非 drawImage 神秘崩溃"
    (let [c (recorder 100 100)]
      (is (thrown-with-msg? js/Error #"图源为 nil"
            (render! c [[:draw-image (:hero {}) 0 0]]))))))

(deftest image-with-crop-passes-opts-to-surface
  (testing "源裁剪：[:draw-image src x y opts] 透传 opts；无 opts 记录三参形态（兼容）"
    (let [c (recorder 100 100)]
      (render! c [[:draw-image :img 5 6 {:sx 16 :sy 32 :sw 16 :sh 16}]
                  [:draw-image :img 7 8]])
      (is (= [[:draw-image :img 5 6 {:sx 16 :sy 32 :sw 16 :sh 16}]
              [:draw-image :img 7 8]]
             (calls c))))))

(deftest copy-rect-renders-target-then-blits-cropped-source
  (testing "copy-rect：目标图先落地，再在混合模式下按源裁剪贴源图（同尺寸不拉伸）"
    (let [c      (recorder 100 100)
          target [[:rect 0 0 100 60 {:fill "#000"}]]]
      (render! c [[:copy-rect target
                   {:x 10 :y 20 :w 30 :h 40}
                   :mask
                   {:x 1 :y 2 :w 30 :h 40}
                   :xor]])
      (is (= [[:rect 0 0 100 60 {:fill "#000"}]
              [:save]
              [:composite "xor"]
              [:draw-image :mask 10 20 {:sx 1 :sy 2 :sw 30 :sh 40}]
              [:restore]]
             (calls c))))))

(deftest copy-rect-stretches-when-sizes-differ
  (testing "源矩形与目标矩形尺寸不同 → 带 :dw/:dh 拉伸适配"
    (let [c (recorder 100 100)]
      (render! c [[:copy-rect [[:rect 0 0 100 60 {}]]
                   {:x 0 :y 0 :w 60 :h 60}
                   :img
                   {:x 0 :y 0 :w 30 :h 40}
                   :and]])
      (is (= [[:rect 0 0 100 60 {}]
              [:save]
              [:composite "multiply"]
              [:draw-image :img 0 0 {:sx 0 :sy 0 :sw 30 :sh 40 :dw 60 :dh 60}]
              [:restore]]
             (calls c))))))

(deftest copy-rect-copy-mode-maps-to-source-over
  (testing ":copy 走 source-over——canvas 的 copy 运算符会连矩形外的像素一起擦掉"
    (let [c (recorder 100 100)]
      (render! c [[:copy-rect [[:rect 0 0 100 60 {}]]
                   {:x 10 :y 20 :w 16 :h 16}
                   :tile
                   {:x 0 :y 0 :w 16 :h 16}
                   :copy]])
      (is (= [[:rect 0 0 100 60 {}]
              [:save]
              [:composite "source-over"]
              [:draw-image :tile 10 20 {:sx 0 :sy 0 :sw 16 :sh 16}]
              [:restore]]
             (calls c))))))

(deftest copy-rect-rejects-unknown-mode
  (testing "未知位运算模式 → 响亮报错（而不是把非法值塞给 gCO）"
    (is (thrown-with-msg? js/Error #"未知位运算模式"
          (render! (recorder 10 10)
                   [[:copy-rect [[:rect 0 0 1 1 {}]]
                     {:x 0 :y 0 :w 1 :h 1}
                     :img
                     {:x 0 :y 0 :w 1 :h 1}
                     :nope]])))))

(deftest brush-copy-renders-target-then-keyed-blit
  (testing "brush-copy：目标图先落地，再一次色键拷贝（不做混合模式作用域）"
    (let [c      (recorder 100 100)
          target [[:rect 0 0 100 60 {:fill "#000"}]]]
      (render! c [[:brush-copy target
                   {:x 10 :y 20 :w 16 :h 16}
                   :sprite
                   {:x 0 :y 0 :w 16 :h 16}
                   "#ff00ff"]])
      (is (= [[:rect 0 0 100 60 {:fill "#000"}]
              [:brush-copy :sprite 10 20 {:sx 0 :sy 0 :sw 16 :sh 16} "#ff00ff"]]
             (calls c))))))

(deftest svg-copy-rect-stretches-with-viewbox
  (testing "svg 后端：目标尺寸不同时嵌套 svg 拉伸（preserveAspectRatio=none）"
    (let [c (svg 100 100)]
      (render! c [[:copy-rect [[:rect 0 0 100 100 {:fill "#000"}]]
                   {:x 5 :y 6 :w 20 :h 30}
                   #js {:src "data:image/png;base64,xx"}
                   {:x 0 :y 0 :w 10 :h 10}
                   :copy]])
      (let [s (svg-str c)]
        (is (str/includes? s "width=\"20\" height=\"30\""))
        (is (str/includes? s "preserveAspectRatio=\"none\""))))))

(deftest deep-command-tree-does-not-overflow-stack
  (testing "上千层嵌套的 copy-rect 链由任务栈展开（函数递归会爆浏览器调用栈）"
    (let [c    (recorder 10 10)
          deep (reduce (fn [scene _]
                         [[:copy-rect scene
                           {:x 0 :y 0 :w 1 :h 1}
                           :img
                           {:x 0 :y 0 :w 1 :h 1}
                           :copy]])
                       [[:rect 0 0 10 10 {}]]
                       (range 5000))]
      (render! c deep)
      (testing "基底只画一次，每层贴图各一次，作用域成对"
        (is (= 1 (count (filter #(= :rect (first %)) (calls c)))))
        (is (= 5000 (count (filter #(= :draw-image (first %)) (calls c)))))
        (is (= 5000 (count (filter #(= [:save] %) (calls c)))))
        (is (= 5000 (count (filter #(= [:restore] %) (calls c)))))))))

(deftest draw-command-runs-fn-with-surface-in-order
  (testing "逃生口：[:draw f] 以 surface 执行 f，与前后命令保序"
    (let [c (recorder 100 100)]
      (render! c [[:rect 0 0 10 10 {:fill "#fff"}]
                  [:draw (fn [s] (surface/rect! s 5 5 20 20 {:fill "#f60"}))]
                  [:rect 1 1 2 2 {:fill "#000"}]])
      (is (= [[:rect 0 0 10 10 {:fill "#fff"}]
              [:rect 5 5 20 20 {:fill "#f60"}]
              [:rect 1 1 2 2 {:fill "#000"}]]
             (calls c))))))
