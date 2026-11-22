(ns bigbang.graphics.command-test
  "命令词汇表测试：构造器产出即纯数据（不涉及解释器——render! 的测试在 interpreter_test）。"
  (:require [cljs.test :refer [deftest is testing]]
            [bigbang.graphics.command :as cmd]))

(deftest constructors-produce-plain-data
  (testing "rect：opts 可省（双形态）"
    (is (= [:rect 0 0 50 50 {}] (cmd/rect 0 0 50 50)))
    (is (= [:rect 0 0 50 50 {:fill "#f60"}] (cmd/rect 0 0 50 50 {:fill "#f60"}))))
  (testing "circle / text：同款双形态"
    (is (= [:circle 25 25 10 {}] (cmd/circle 25 25 10)))
    (is (= [:circle 25 25 10 {:fill "#fff"}] (cmd/circle 25 25 10 {:fill "#fff"})))
    (is (= [:text "hi" 10 10 {}] (cmd/text "hi" 10 10)))
    (is (= [:text "hi" 10 10 {:fill "#ccc"}] (cmd/text "hi" 10 10 {:fill "#ccc"}))))
  (testing "image / translate / draw：单形态纯数据"
    (is (= [:image :src 5 6] (cmd/image :src 5 6)))
    (is (= [:translate 10 20 [[:rect 0 0 5 5 {}]]]
           (cmd/translate 10 20 [(cmd/rect 0 0 5 5)])))
    (is (= [:draw :f] (cmd/draw :f)))))
