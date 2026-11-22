(ns bigbang.graphics.renderer-test
  "渲染策略测试：Data/Immediate/Composite + 糖归一化（node 直跑，记录器断言）。"
  (:require [cljs.test :refer [deftest is testing]]
            [bigbang.graphics.renderer :as r]
            [bigbang.graphics.surface :as surface]
            [bigbang.graphics.surface.recorder :refer [recorder calls]]
            [bigbang.graphics.command :as cmd]))

(deftest data-renderer-renders-to-draw-output
  (testing "数据式：to-draw 产图形值 → 解释器落到画布"
    (let [c (recorder 10 10)
          r (r/data-renderer (fn [w _a] [[:rect (:x w) 0 1 1 {:fill "#f60"}]]))]
      (r/paint r {:x 7} {} c)
      (is (= [[:rect 7 0 1 1 {:fill "#f60"}]] (calls c))))))

(deftest immediate-renderer-passes-surface
  (testing "命令式：draw-fn 拿到 Surface 直接画"
    (let [c (recorder 10 10)
          r (r/immediate-renderer (fn [world _a s] (surface/rect! s (:x world) 0 1 1 {})))]
      (r/paint r {:x 9} {} c)
      (is (= [[:rect 9 0 1 1 {}]] (calls c))))))

(deftest composite-renders-data-then-immediate
  (testing "组合策略：数据先、命令后（顺序固定）"
    (let [c (recorder 10 10)
          r (r/composite-renderer
             (r/data-renderer (fn [_w _a] [[:rect 0 0 1 1 {:fill "#f60"}]]))
             (r/immediate-renderer (fn [_w _a s] (surface/rect! s 5 5 1 1 {}))))]
      (r/paint r {} {} c)
      (is (= [[:rect 0 0 1 1 {:fill "#f60"}] [:rect 5 5 1 1 {}]] (calls c))))))

(deftest coerce-renderer-sugar
  (testing ":to-draw 糖 → DataRenderer"
    (let [c (recorder 10 10)
          r (r/coerce-renderer {:to-draw (fn [_w _a] [[:rect 0 0 1 1 {:fill "#f60"}]])})]
      (r/paint r {} {} c)
      (is (= [[:rect 0 0 1 1 {:fill "#f60"}]] (calls c)))))
  (testing ":draw! 糖 → ImmediateRenderer"
    (let [c (recorder 10 10)
          r (r/coerce-renderer {:draw! (fn [_w _a s] (surface/rect! s 1 1 1 1 {}))})]
      (r/paint r {} {} c)
      (is (= [[:rect 1 1 1 1 {}]] (calls c)))))
  (testing "两者都给 → Composite（数据先、命令后）"
    (let [c (recorder 10 10)
          r (r/coerce-renderer {:to-draw (fn [_w _a] [[:rect 0 0 1 1 {:fill "#f60"}]])
                                :draw!   (fn [_w _a s] (surface/rect! s 5 5 1 1 {}))})]
      (r/paint r {} {} c)
      (is (= [[:rect 0 0 1 1 {:fill "#f60"}] [:rect 5 5 1 1 {}]] (calls c))))))

(deftest coerce-throws-without-strategy
  (testing "没有任何绘制策略 → 响亮失败"
    (is (thrown-with-msg? js/Error #"缺少绘制策略" (r/coerce-renderer {})))))
