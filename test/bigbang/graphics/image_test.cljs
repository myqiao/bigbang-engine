(ns bigbang.graphics.image-test
  "名词组合层测试：Image = 命令树片段，组合 = 平移包装（node 直跑，纯数据断言）。"
  (:require [cljs.test :refer [deftest is testing]]
            [bigbang.graphics.image :as img]))

(deftest primitives-are-command-fragments
  (testing "图元：外接框左上角锚定（rect 锚 (0,0)；圆心随之外推到 (r,r)）"
    (is (= [[:rect 0 0 32 32 {:fill "#f60"}]] (img/rect 32 32 {:fill "#f60"})))
    (is (= [[:circle 10 10 10 {:fill "#fff"}]] (img/circle 10 {:fill "#fff"})))))

(deftest place-wraps-translate-over-under
  (testing "place：img 平移到 (x,y)，垫在 under 之上（under 先画、img 后画盖住）"
    (let [icon  (img/rect 32 32 {:fill "#f60"})
          panel (img/rect 592 432 {:fill "#101018"})]
      (is (= [[:translate 24 24 [[:rect 0 0 592 432 {:fill "#101018"}]]]
              [:translate 100 200 [[:rect 0 0 32 32 {:fill "#f60"}]]]]
             (img/place icon 100 200 (img/place panel 24 24 img/empty-image)))))
    (testing "底板 = img/empty-image（单位元有名字，每个 place 都是完整句子）"
      (is (= [[:translate 7 8 [[:rect 0 0 1 1 {}]]]]
             (img/place (img/rect 1 1 {}) 7 8 img/empty-image))))))

(deftest fragments-mix-with-verbs
  (testing "同语言可混排：名词片段与动词命令用 into 拼接（ADR #9）"
    (is (= [[:rect 0 0 640 480 {:fill "#000"}]
            [:translate 5 6 [[:rect 0 0 1 1 {}]]]]
           (into [[:rect 0 0 640 480 {:fill "#000"}]]
                 (img/place (img/rect 1 1 {}) 5 6 img/empty-image))))))
