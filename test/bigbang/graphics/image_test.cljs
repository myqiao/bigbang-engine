(ns bigbang.graphics.image-test
  "名词组合层测试：Image = 命令清单（IR）片段，empty-scene 舞台 + place 叠加（node 直跑，纯数据断言）。"
  (:require [cljs.test :refer [deftest is testing]]
            [bigbang.graphics.image :as img]))

(deftest primitives-are-command-fragments
  (testing "图元：外接框左上角锚定（rect 锚 (0,0)；圆心随之外推到 (r,r)）"
    (is (= [[:rect 0 0 32 32 {:fill "#f60"}]] (img/rect 32 32 {:fill "#f60"})))
    (is (= [[:circle 10 10 10 {:fill "#fff"}]] (img/circle 10 {:fill "#fff"})))))

(deftest empty-scene-is-the-stage
  (testing "舞台：必画底板矩形，默认底色 = 默认背景色（backdrop）"
    (is (= [[:rect 0 0 640 480 {:fill "#000"}]] (img/empty-scene 640 480))))
  (testing "opts {:fill …} 可覆盖底色"
    (is (= [[:rect 0 0 640 480 {:fill "#1a1a2e"}]]
           (img/empty-scene 640 480 {:fill "#1a1a2e"})))))

(deftest place-stacks-over-the-stage
  (testing "place：图层叠在舞台/宿主之上（under 先画、img 后画盖住）"
    (let [icon  (img/rect 32 32 {:fill "#f60"})
          panel (img/rect 592 432 {:fill "#101018"})]
      (is (= [[:rect 0 0 640 480 {:fill "#000"}]
              [:translate 24 24 [[:rect 0 0 592 432 {:fill "#101018"}]]]
              [:translate 100 200 [[:rect 0 0 32 32 {:fill "#f60"}]]]]
             (img/place icon 100 200
                        (img/place panel 24 24 (img/empty-scene 640 480 {:fill "#000"}))))))))

(deftest scene-stacks-placed-images-over-stage
  (testing "scene：舞台 + 定位图序列（顺序 = z-order，后者在上）——游戏场景的标准名词书写"
    (let [placed [[(img/rect 592 432 {:fill "#101018"}) 24 24]
                  [(img/rect 32 32 {:fill "#f60"}) 100 200]]]
      (is (= [[:rect 0 0 592 432 {:fill "#000"}]
              [:translate 24 24 [[:rect 0 0 592 432 {:fill "#101018"}]]]
              [:translate 100 200 [[:rect 0 0 32 32 {:fill "#f60"}]]]]
             (img/scene 592 432 placed))))))

(deftest fragments-mix-with-verbs
  (testing "同语言可混排：名词片段与动词直写用 into 拼接（ADR #9）"
    (is (= [[:rect 0 0 640 480 {:fill "#000"}]             ; 舞台底板（名词片段首条）
            [:text "direct verb" 10 10 {:fill "#fff"}]]    ; 动词直写穿插
           (into (img/empty-scene 640 480)
                 [[:text "direct verb" 10 10 {:fill "#fff"}]])))))
