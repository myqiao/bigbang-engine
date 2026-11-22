(ns examples.ex01-icon-test
  "例 1 纯逻辑测试：on-tick 是纯函数，无 DOM 直接测（ARCHITECTURE.md 第 8 章）。"
  (:require [cljs.test :refer [deftest is testing]]
            [examples.ex01-icon :as ex]))

(defn- tick [s]
  ((:on-tick ex/example) s))

(deftest on-tick-bounces-off-left-wall
  (let [s' (tick {:x 24 :y 300 :dx -1 :dy 1})]
    (testing "贴左墙 → 方向翻转为向右"
      (is (= 1 (:dx s')))
      (is (= 25 (:x s'))))))

(deftest on-tick-bounces-off-right-wall
  (let [s' (tick {:x 584 :y 300 :dx 1 :dy 1})]  ; 584+32 = 616 = 右边界
    (testing "贴右墙 → 方向翻转为向左"
      (is (= -1 (:dx s')))
      (is (= 583 (:x s'))))))

(deftest on-tick-keeps-direction-in-middle
  (let [s' (tick {:x 300 :y 300 :dx 1 :dy 1})]
    (testing "中间区域保持原方向"
      (is (= 301 (:x s')))
      (is (= 301 (:y s'))))
    (testing "纯函数：同样输入得到同样输出"
      (is (= s' (tick {:x 300 :y 300 :dx 1 :dy 1}))))))

(deftest init-starts-at-canvas-center
  (let [s ((:init ex/example) nil)]
    (testing "图标从画布中心出发"
      (is (= 304 (:x s)))
      (is (= 224 (:y s))))))

(deftest draw-style-is-data-default
  (testing "例 1 数据式默认：:renderer 省略（能用数据式的练习都用数据式）"
    (is (nil? (:renderer ex/example))))
  (testing "绘图函数已 handler 化入契约"
    (is (fn? (:on-draw ex/example)))))

(deftest on-draw-produces-command-tree
  (testing "数据式红利：on-draw 纯函数 → 命令树结构相等断言，零 DOM"
    (is (= [[:rect 24 24 592 432 {:fill "#101018" :stroke "#4a9" :line-width 2}]
            [:rect 100 200 32 32 {:fill "#f60"}]]
           ((:on-draw ex/example) {:x 100 :y 200} nil)))
    (testing "纯函数：同样状态得到同样命令树"
      (is (= ((:on-draw ex/example) {:x 100 :y 200} nil)
             ((:on-draw ex/example) {:x 100 :y 200} nil))))))
