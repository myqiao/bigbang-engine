(ns bigbang.graphics.image-test
  "名词组合层测试：Image = 命令清单（IR）片段，empty-scene 舞台 + place 叠加（node 直跑，纯数据断言）。"
  (:require [cljs.test :refer [deftest is testing]]
            [bigbang.graphics.image :as img]))

(deftest primitives-are-command-fragments
  (testing "图元：外接框左上角锚定（rect 锚 (0,0)；圆心随之外推到 (r,r)）"
    (is (= [[:rect 0 0 32 32 {:fill "#f60"}]] (img/rect 32 32 {:fill "#f60"})))
    (is (= [[:circle 10 10 10 {:fill "#fff"}]] (img/circle 10 {:fill "#fff"})))))

(deftest empty-scene-is-the-stage
  (testing "舞台：底板不画任何东西（清屏/底色归 clear-mode 与画布 CSS），尺寸是构图锚点"
    (is (= [] (img/empty-scene 640 480)))))

(deftest place-stacks-over-the-stage
  (testing "place：图层叠在舞台/宿主之上（under 先画、img 后画盖住）"
    (let [icon  (img/rect 32 32 {:fill "#f60"})
          panel (img/rect 592 432 {:fill "#101018"})]
      (is (= [[:translate 24 24 [[:rect 0 0 592 432 {:fill "#101018"}]]]
              [:translate 100 200 [[:rect 0 0 32 32 {:fill "#f60"}]]]]
             (img/place icon 100 200
                        (img/place panel 24 24 (img/empty-scene 640 480))))))))

(deftest fragments-mix-with-verbs
  (testing "同语言可混排：名词片段与动词直写用 into 拼接（ADR #9）"
    (is (= [[:rect 0 0 640 480 {:fill "#000"}]
            [:translate 5 6 [[:rect 0 0 1 1 {}]]]]
           (into [[:rect 0 0 640 480 {:fill "#000"}]]
                 (img/place (img/rect 1 1 {}) 5 6 (img/empty-scene 640 480)))))))
