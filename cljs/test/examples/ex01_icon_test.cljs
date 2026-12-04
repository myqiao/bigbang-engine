(ns examples.ex01-icon-test
  "例 1 纯逻辑测试：on-tick 是纯函数，无 DOM 直接测（ARCHITECTURE.md 第 8 章）。"
  (:require [cljs.test :refer [deftest is testing]]
            [bigbang.graphics.color :as color]
            [bigbang.graphics.image :as img]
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
  (testing ":init 纯数据形态（初值是常量）"
    (let [s (:init ex/example)]
      (is (= 304 (:x s)))
      (is (= 224 (:y s))))))

(deftest draw-is-single-data-pipeline
  (testing "绘制唯一路径 = 数据式清单（ImmediateRenderer/风格开关已删，ADR #21）"
    (is (fn? (:on-draw ex/example)))))

(deftest on-draw-composes-with-image-functions
  (testing "on-draw 用名词组合：背景 + 居中的面板边框 + 当前位置的图标"
    (let [background (img/empty-scene ex/w ex/h {:fill color/black})
          {:keys [left right top bottom]} ex/boundary
          panel (img/rect (- right left) (- bottom top)
                          {:fill color/black :stroke color/teal :line-width 2})]
      (is (= (img/underlay-xy (img/overlay panel background) 100 200 ex/icon)
             ((:on-draw ex/example) {:x 100 :y 200} nil))))
    (testing "纯函数：同样状态得到同样命令树"
      (is (= ((:on-draw ex/example) {:x 100 :y 200} nil)
             ((:on-draw ex/example) {:x 100 :y 200} nil))))))
