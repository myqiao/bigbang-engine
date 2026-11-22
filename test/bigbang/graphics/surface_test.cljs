(ns bigbang.graphics.surface-test
  "画布实现测试：svg/recorder 在 node 直跑（零 DOM）；
   bitmap 依赖浏览器 DOM——由演示页 graphics.html 人工验收，不在本文件。
   覆盖点：生命周期（mount/unmount）、实时刷新、尺寸、绘制语义对齐、
   贴图健壮性、逃生口。"
  (:require [cljs.test :refer [deftest is testing]]
            [clojure.string :as str]
            [bigbang.graphics.surface :as surface]
            [bigbang.graphics.surface.recorder :refer [recorder calls]]
            [bigbang.graphics.surface.svg :refer [svg svg-str]]
            [bigbang.graphics.interpreter :refer [render!]]
            [bigbang.graphics.command :as cmd]))

;; ---- svg 实现 ----

(deftest svg-size
  (is (= [320 240] (surface/size (svg 320 240)))))

(deftest svg-raw-ctx-is-nil
  (testing "svg 没有原生 ctx——逃生口恒为 nil"
    (is (nil? (surface/raw-ctx (svg 10 10))))))

(deftest svg-element-is-nil
  (is (nil? (surface/element (svg 10 10)))))

(deftest svg-mount-injects-live-snapshot
  (testing "mount：注入当前快照，之后每条命令实时刷新宿主"
    (let [c (svg 100 100)
          host #js {}]
      (surface/mount! c host)
      (is (str/includes? (.-innerHTML host) "<svg"))
      (render! c [(cmd/rect 1 2 30 40 {:fill "#f60"})])
      (is (str/includes? (.-innerHTML host) "<rect x=\"1\" y=\"2\"")))))

(deftest svg-unmount-detaches-but-keeps-content
  (let [c (svg 100 100)
        host #js {}]
    (surface/mount! c host)
    (render! c [(cmd/rect 1 2 30 40 {:fill "#f60"})])
    (surface/unmount! c)
    (testing "撤下：宿主清空"
      (is (= "" (.-innerHTML host))))
    (testing "内容保留在对象里：重挂后画面还在"
      (surface/mount! c host)
      (is (str/includes? (.-innerHTML host) "<rect x=\"1\" y=\"2\"")))))

(deftest svg-remount-to-another-host-moves-content
  (testing "换宿主重挂 = 自动移动（appendChild 语义）"
    (let [c (svg 100 100)
          host-a #js {}
          host-b #js {}]
      (surface/mount! c host-a)
      (surface/unmount! c)
      (surface/mount! c host-b)
      (is (= "" (.-innerHTML host-a)))
      (is (str/includes? (.-innerHTML host-b) "<svg")))))

(deftest svg-has-explicit-dimensions
  (testing "内联显示需要显式 width/height（否则撑满容器）"
    (let [s (svg-str (svg 320 240))]
      (is (str/includes? s "width=\"320\" height=\"240\""))
      (is (str/includes? s "viewBox=\"0 0 320 240\"")))))

(deftest svg-live-refresh-per-command
  (let [c (svg 100 100)
        host #js {}]
    (surface/mount! c host)
    (render! c [(cmd/rect 1 2 30 40 {:fill "#f60"})])
    (is (str/includes? (.-innerHTML host) "<rect"))
    (render! c [(cmd/circle 50 50 10 {:fill "#fff"})])
    (testing "第二条命令实时出现，且不破坏第一条（累积）"
      (is (str/includes? (.-innerHTML host) "<circle"))
      (is (str/includes? (.-innerHTML host) "<rect")))))

(deftest svg-stroke-only-falls-back-to-fill-none
  (testing "只描边不填色 → fill=none（对齐位图语义：不给 fill 不填色）"
    (let [c (svg 100 100)]
      (render! c [(cmd/circle 50 50 10 {:stroke "#fff"})])
      (is (str/includes? (svg-str c) "fill=\"none\"")))))

(deftest svg-text-align-and-baseline-map-to-svg-attrs
  (let [c (svg 100 100)]
    (render! c [(cmd/text "hi" 10 10 {:align "center" :baseline "middle"})])
    (let [s (svg-str c)]
      (is (str/includes? s "text-anchor=\"middle\""))
      (is (str/includes? s "dominant-baseline=\"middle\"")))))

(deftest svg-text-is-escaped
  (let [c (svg 100 100)]
    (render! c [(cmd/text "<b>&" 5 5 {})])
    (is (str/includes? (svg-str c) "&lt;b&gt;&amp;"))))

(deftest svg-accumulates-until-clear
  (let [c (svg 100 100)]
    (render! c [(cmd/rect 0 0 10 10 {:fill "#000"})])
    (render! c [(cmd/circle 5 5 2 {:fill "#fff"})])
    (testing "多次渲染累积（不自动清）"
      (is (str/includes? (svg-str c) "<rect"))
      (is (str/includes? (svg-str c) "<circle")))
    (surface/clear! c)
    (testing "clear! 重置内容"
      (is (not (str/includes? (svg-str c) "<rect"))))))

(deftest svg-image-with-html-image-uses-src
  (let [c (svg 100 100)
        img #js {:src "hero.png"}]
    (render! c [(cmd/image img 5 6)])
    (is (str/includes? (svg-str c) "<image href=\"hero.png\" x=\"5\" y=\"6\"/>"))))

(deftest svg-image-with-abstract-canvas-without-bitmap-is-ignored
  (testing "ISurface 源没有位图元素（如记录器）→ 跳过，不崩溃"
    (let [c (svg 100 100)
          r (recorder 50 50)]
      (render! c [(cmd/image r 5 6)])
      (is (not (str/includes? (svg-str c) "<image"))))))

;; ---- recorder 实现 ----

(deftest recorder-mount-unmount-are-noop
  (let [c (recorder 50 50)]
    (surface/mount! c #js {})
    (surface/unmount! c)
    (testing "挂载/撤下不污染记录"
      (is (= [] (calls c))))))

(deftest recorder-accumulates-commands
  (let [c (recorder 50 50)]
    (render! c [(cmd/rect 0 0 1 1 {}) (cmd/circle 0 0 1 {})])
    (is (= 2 (count (calls c))))))

(deftest recorder-records-clear-and-scope-commands
  (let [c (recorder 50 50)]
    (render! c [(cmd/translate 10 20 [(cmd/rect 0 0 1 1 {})])])
    (surface/clear! c)
    (is (= [[:save] [:translate 10 20] [:rect 0 0 1 1 {}] [:restore] [:clear]]
           (calls c)))))

(deftest recorder-raw-ctx-is-nil
  (is (nil? (surface/raw-ctx (recorder 10 10)))))
