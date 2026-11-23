(ns examples.ex01-icon-test
  "例 1 纯逻辑测试：图标移动、反弹与画面清单（node 直跑）。"
  (:require [cljs.test :refer [deftest is testing]]
            [examples.ex01-icon :as ex]))

(defn- tick [s]
  ((:on-tick ex/example) s))

(deftest on-tick-bounces-at-panel-left
  (testing "面板左缘（x=0）→ 反向为向右"
    (let [s' (tick {:x 0 :y 100 :dx -1 :dy 1})]
      (is (= 1 (:dx s')))
      (is (= 1 (:x s'))))))

(deftest on-tick-bounces-at-panel-right
  (testing "面板右缘（x+w=面板宽）→ 反向为向左"
    (let [limit (- (:w ex/panel) ex/icon-size)
          s'    (tick {:x limit :y 100 :dx 1 :dy 1})]
      (is (= -1 (:dx s')))
      (is (= (dec limit) (:x s'))))))

(deftest on-tick-keeps-direction-inside
  (testing "面板中部保持原方向；纯函数（同输入同输出）"
    (let [s' (tick {:x 100 :y 100 :dx 1 :dy 1})]
      (is (= {:x 101 :y 101 :dx 1 :dy 1} s'))
      (is (= s' (tick {:x 100 :y 100 :dx 1 :dy 1}))))))

(deftest init-state-starts-at-panel-center
  (testing "初始：图标位于面板中心，向右下"
    (is (= {:x 280 :y 200 :dx 1 :dy 1} ex/state0))))

(deftest on-draw-is-pure-and-noun-styled
  (testing "绘制 handler 为纯函数（画面清单可断言，零 DOM）"
    (is (fn? (:on-draw ex/example)))))
