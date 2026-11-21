(ns bigbang.graphics.interpreter-test
  "绘图库独立测试：解释器用记录器/SVG 画布验证，零 DOM（node 直跑）。"
  (:require [cljs.test :refer [deftest is testing]]
            [clojure.string :as str]
            [bigbang.graphics.canvas :as canvas]
            [bigbang.graphics.command :as cmd]
            [bigbang.graphics.interpreter :as interp]))

(deftest render-logs-commands-in-order
  (let [c (canvas/recorder 100 100)]
    (interp/render! c [(cmd/rect 0 0 50 50 {:fill "#f60"})
                       (cmd/circle 25 25 10 {:fill "#fff"})
                       (cmd/text "hi" 10 10 {:fill "#ccc"})])
    (testing "命令按顺序落到记录器（后画的盖前面）"
      (is (= [[:rect 0 0 50 50 {:fill "#f60"}]
              [:circle 25 25 10 {:fill "#fff"}]
              [:text "hi" 10 10 {:fill "#ccc"}]]
             (canvas/calls c))))))

(deftest render-nil-is-noop
  (let [c (canvas/recorder 100 100)]
    (interp/render! c nil)
    (is (= [] (canvas/calls c)))))

(deftest unknown-command-is-ignored
  (testing "未知命令忽略：前向兼容，词汇表随例题生长"
    (let [c (canvas/recorder 100 100)]
      (interp/render! c [[:foo 1 2 3]
                         (cmd/rect 0 0 1 1 {})])
      (is (= [[:rect 0 0 1 1 {}]] (canvas/calls c))))))

(deftest translate-scopes-nested-commands
  (let [c (canvas/recorder 100 100)]
    (interp/render! c [(cmd/translate 10 20 [(cmd/rect 0 0 5 5 {:fill "#fff"})])])
    (is (= [[:save]
            [:translate 10 20]
            [:rect 0 0 5 5 {:fill "#fff"}]
            [:restore]]
           (canvas/calls c)))))

(deftest render-returns-canvas-for-chaining
  (let [c (canvas/recorder 100 100)]
    (is (= c (interp/render! c [])))))

(deftest svg-backend-produces-markup
  (let [c (canvas/svg 100 100)]
    (interp/render! c [(cmd/rect 1 2 30 40 {:fill "#f60"})
                       (cmd/circle 50 50 10 {:stroke "#fff"})])
    (let [s (canvas/svg-str c)]
      (testing "SVG 头带 viewBox"
        (is (str/includes? s "<svg xmlns=\"http://www.w3.org/2000/svg\" viewBox=\"0 0 100 100\">")))
      (testing "无 fill 时 fill=none（对齐位图语义：不填色）"
        (is (str/includes? s "<rect x=\"1\" y=\"2\" width=\"30\" height=\"40\" fill=\"#f60\"/>"))
        (is (str/includes? s "<circle cx=\"50\" cy=\"50\" r=\"10\" fill=\"none\" stroke=\"#fff\"/>"))))))

(deftest svg-clear-resets-content
  (let [c (canvas/svg 100 100)]
    (interp/render! c [(cmd/rect 0 0 1 1 {:fill "#000"})])
    (is (str/includes? (canvas/svg-str c) "<rect"))
    (canvas/clear! c)
    (is (not (str/includes? (canvas/svg-str c) "<rect")))))

(deftest svg-escapes-text
  (let [c (canvas/svg 100 100)]
    (interp/render! c [(cmd/text "<b>&" 5 5 {})])
    (is (str/includes? (canvas/svg-str c) "&lt;b&gt;&amp;"))))

(deftest svg-translate-wraps-group
  (let [c (canvas/svg 100 100)]
    (interp/render! c [(cmd/translate 10 20 [(cmd/circle 0 0 5 {:fill "#fff"})])])
    (let [s (canvas/svg-str c)]
      (is (str/includes? s "<g transform=\"translate(10,20)\">"))
      (is (str/includes? s "</g>")))))

(deftest stamping-canvas-onto-canvas
  (testing "画布当图源：离屏/别的画布可以盖到当前画布上"
    (let [src (canvas/recorder 80 60)
          dst (canvas/recorder 100 100)]
      (interp/render! dst [(cmd/image src 10 20)])
      (is (= [[:image src 10 20]] (canvas/calls dst))))))

(deftest svg-mount-injects-live-snapshot
  (testing "svg 可挂载：注入当前快照，之后绘制实时刷新宿主"
    (let [c (canvas/svg 100 100)
          host #js {}]
      (canvas/mount! c host)
      (is (str/includes? (.-innerHTML host) "<svg"))
      (interp/render! c [(cmd/rect 1 2 30 40 {:fill "#f60"})])
      (is (str/includes? (.-innerHTML host) "<rect x=\"1\" y=\"2\"")))))
