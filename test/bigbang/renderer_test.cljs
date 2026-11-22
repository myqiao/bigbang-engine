(ns bigbang.renderer-test
  "渲染策略（引擎子功能）测试：Data/Immediate 实现 + :renderer 风格归一（node 直跑，记录器断言）。"
  (:require [cljs.test :refer [deftest is testing]]
            [bigbang.renderer :as r]
            [bigbang.graphics.surface :as surface]
            [bigbang.graphics.surface.recorder :refer [recorder calls]]))

(deftest data-renderer-renders-on-draw-output
  (testing "数据式：on-draw 产图形值 → 解释器落到画布"
    (let [c (recorder 10 10)
          r (r/data-renderer (fn [w _a] [[:rect (:x w) 0 1 1 {:fill "#f60"}]]))]
      (r/paint r {:x 7} {} c)
      (is (= [[:rect 7 0 1 1 {:fill "#f60"}]] (calls c))))))

(deftest immediate-renderer-passes-surface
  (testing "命令式：on-draw 拿到 Surface 直接画"
    (let [c (recorder 10 10)
          r (r/immediate-renderer (fn [world _a s] (surface/rect! s (:x world) 0 1 1 {})))]
      (r/paint r {:x 9} {} c)
      (is (= [[:rect 9 0 1 1 {}]] (calls c))))))

(deftest on-draw-params-omitted-when-unused
  (testing "形参按需声明：数据式省略 assets 形参（fn[state]）"
    (let [c (recorder 10 10)
          r (r/data-renderer (fn [w] [[:rect (:x w) 0 1 1 {:fill "#f60"}]]))]
      (r/paint r {:x 6} {} c)
      (is (= [[:rect 6 0 1 1 {:fill "#f60"}]] (calls c)))))
  (testing "形参按需声明：命令式省略 assets 形参（fn[state surface]，引擎按个数分派）"
    (let [c (recorder 10 10)
          r (r/immediate-renderer (fn [w s] (surface/rect! s (:x w) 0 1 1 {})))]
      (r/paint r {:x 8} {:hero :whatever} c)
      (is (= [[:rect 8 0 1 1 {}]] (calls c))))))

(deftest coerce-defaults-to-data-style
  (testing "缺省 :renderer → 数据式（默认路径 = 纯路径），消费 :on-draw"
    (let [c (recorder 10 10)]
      (r/paint (r/coerce-renderer {:on-draw (fn [_w _a] [[:rect 3 0 1 1 {:fill "#f60"}]])})
               {} {} c)
      (is (= [[:rect 3 0 1 1 {:fill "#f60"}]] (calls c))))))

(deftest coerce-immediate-keyword-uses-on-draw
  (testing ":renderer :immediate → 命令式（逃生口须显式声明），消费 3 参 :on-draw"
    (let [c (recorder 10 10)]
      (r/paint (r/coerce-renderer {:renderer :immediate
                                   :on-draw  (fn [w _a s] (surface/rect! s (:x w) 0 1 1 {}))})
               {:x 4} {} c)
      (is (= [[:rect 4 0 1 1 {}]] (calls c))))))

(deftest coerce-renderer-returns-injected-strategy
  (let [strategy (r/data-renderer (fn [_w _a] [[:rect 0 0 1 1 {:fill "#f60"}]]))]
    (testing "Renderer 实例直注 → 原样返回（power user 门）"
      (is (= strategy (r/coerce-renderer {:renderer strategy}))))))

(deftest coerce-throws-without-on-draw
  (testing "缺 :on-draw → 响亮失败（数据式默认路径也需要绘图函数）"
    (is (thrown-with-msg? js/Error #"on-draw" (r/coerce-renderer {})))
    (is (thrown-with-msg? js/Error #"on-draw"
          (r/coerce-renderer {:renderer :immediate})))))

(deftest coerce-throws-on-unknown-style
  (testing "未知 :renderer 关键字 → 响亮失败"
    (is (thrown-with-msg? js/Error #"未知渲染风格"
          (r/coerce-renderer {:renderer :fancy :on-draw (fn [_w _a] [])})))))
