(ns bigbang.graphics.image-test
  "名词组合层测试：Image = 命令清单（IR）片段，at 定位 + place 叠加（node 直跑，纯数据断言）。"
  (:require [cljs.test :refer [deftest is testing]]
            [bigbang.graphics.image :as img]))

(deftest primitives-are-command-fragments
  (testing "图元：外接框左上角锚定（rect 锚 (0,0)；圆心随之外推到 (r,r)）"
    (is (= [[:rect 0 0 32 32 {:fill "#f60"}]] (img/rect 32 32 {:fill "#f60"})))
    (is (= [[:circle 10 10 10 {:fill "#fff"}]] (img/circle 10 {:fill "#fff"})))))

(deftest at-positions-an-image
  (testing "at：给图自己的位置（图静位动——静态图在 def 里焊死位置）"
    (is (= [[:translate 24 24 [[:rect 0 0 592 432 {:fill "#101018"}]]]]
           (img/at 24 24 (img/rect 592 432 {:fill "#101018"}))))
    (is (= [] img/empty-image))))

(deftest place-stacks-onto-a-real-image
  (testing "place：img 叠到 under 这张图上——宾语是真实的图，坐标相对整帧"
    (let [icon  (img/rect 32 32 {:fill "#f60"})
          panel (img/at 24 24 (img/rect 592 432 {:fill "#101018"}))]
      (is (= [[:translate 24 24 [[:rect 0 0 592 432 {:fill "#101018"}]]]
              [:translate 100 200 [[:rect 0 0 32 32 {:fill "#f60"}]]]]
             (img/place icon 100 200 panel))))))

(deftest fragments-mix-with-verbs
  (testing "同语言可混排：名词片段与动词直写用 into 拼接（ADR #9）"
    (is (= [[:rect 0 0 640 480 {:fill "#000"}]
            [:translate 5 6 [[:rect 0 0 1 1 {}]]]]
           (into [[:rect 0 0 640 480 {:fill "#000"}]]
                 (img/at 5 6 (img/rect 1 1 {})))))))
