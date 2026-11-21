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

(deftest to-draw-returns-pure-commands
  (testing ":to-draw 产出命令向量（纯数据，可结构相等断言）"
    (is (= [[:rect 24 24 592 432 {:fill "#101018" :stroke "#4a9" :line-width 2}]
            [:rect 100 200 32 32 {:fill "#f60"}]]
           ((:to-draw ex/example) {:x 100 :y 200} {})))
    (testing "静态底图是提取出的常量（动态/静态分离）"
      (is (= ex/frame-cmds [[:rect 24 24 592 432 {:fill "#101018" :stroke "#4a9" :line-width 2}]])))
    (testing "动态部分追加在静态常量之后"
      (is (= (into ex/frame-cmds [[:rect 100 200 32 32 {:fill "#f60"}]])
             ((:to-draw ex/example) {:x 100 :y 200} {}))))))
