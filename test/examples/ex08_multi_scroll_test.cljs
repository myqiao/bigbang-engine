(ns examples.ex08-multi-scroll-test
  "例 8 纯逻辑测试：分块循环滚动的双段拼接（node 直跑，纯数据断言）。"
  (:require [cljs.test :refer [deftest is testing]]
            [examples.ex08-multi-scroll :as ex]))

(def pat {:img :fake :w 592 :h 432})

(defn- draw [tick]
  ((:on-draw ex/example) {:tick tick} {:back pat}))

(deftest band-speeds-match-book
  (testing "原书表 8-1：四块速度 4/2/1/0，Y 分割 0/160/260/340"
    (is (= [4 2 1 0] (mapv :speed ex/bands)))
    (is (= [0 160 260 340] (mapv :y ex/bands)))))

(deftest band-still-when-speed-zero
  (testing "speed 0（底块）→ off=0 单条整贴"
    (is (= [:draw-image pat 0 340 {:sx 0 :sy 340 :sw 592 :sh 92}]
           (nth (draw 1) 7)))))

(deftest band-splits-two-segments-when-offset
  (testing "off>0 → 双段拼接：tick=1, speed=4 → off=4"
    (is (= [[:draw-image pat 0 0 {:sx 4 :sy 0 :sw 588 :sh 160}]
            [:draw-image pat 588 0 {:sx 0 :sy 0 :sw 4 :sh 160}]]
           (take 2 (drop 1 (draw 1)))))))

(deftest scroll-offset-wraps-modulo-width
  (testing "偏移取模图案宽：tick=148, speed=4 → off = 592 → 0 → 单条"
    (is (= [[:draw-image pat 0 0 {:sx 0 :sy 0 :sw 592 :sh 160}]]
           (take 1 (drop 1 (draw 148)))))))

(deftest title-is-last-entry
  (testing "TITLE 定位文本是清单最后一条（296,216）"
    (is (= [:translate 296 216
            [[:text "TITLE" 0 0 {:font "48px monospace" :fill "#fff" :align "center"}]]]
           (last (draw 1))))))
