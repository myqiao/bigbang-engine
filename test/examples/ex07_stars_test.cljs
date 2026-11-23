(ns examples.ex07-stars-test
  "例 7 纯逻辑测试：30 槽角色池 + 生命周期状态机 + 确定性伪随机（node 直跑）。"
  (:require [cljs.test :refer [deftest is testing]]
            [examples.ex07-stars :as ex]))

(def tick (:on-tick ex/example))

(defn- run [n s]
  (nth (iterate tick s) n))

(def init-state
  {:stars (vec (repeat ex/ch-max {:used 0 :count 0})) :tick 0})

(deftest pool-is-30-slots
  (testing "角色池 30 槽（原书 ChMax=30），初始全空"
    (is (= 30 (count (:stars (:init ex/example)))))
    (is (every? #(= 0 (:used %)) (:stars ex/example)))))

(deftest stars-spawn-and-live
  (testing "跑 200 拍：伪随机 3% 登录率 → 必有星星诞生（确定性可断言）"
    (let [s (run 200 init-state)
          alive (count (filter #(= 1 (:used %)) (:stars s)))]
      (is (pos? alive)))))

(deftest star-lifecycle-deterministic
  (testing "确定性：同一状态跑两遍结果相同（纯函数——例 23 回放兼容）"
    (let [s  (run 200 init-state)
          s1 (run 100 s)
          s2 (run 100 s)]
      (is (= s1 s2)))))

(deftest star-dies-off-screen
  (testing "加速坠落到画布外 → 回收（Used=0）"
    ;; 构造一颗处于加速坠落期（smov 4）且 y 接近底部的星星
    (let [star {:used 1 :count 10 :sban 2 :smov 4 :life 200 :x 100 :y 430}
          s    {:stars (assoc (vec (repeat ex/ch-max {:used 0 :count 0})) 0 star) :tick 0}
          ;; 跑 5 拍：y += count 累加，必然超过 432 → 回收
          s5   (run 5 s)]
      (is (= 0 (:used (nth (:stars s5) 0)))))))

(deftest flicker-alternates-tiles
  (testing "闪烁期：图样 0/1 交替（Count and 1）"
    (let [star {:used 1 :count 0 :sban 1 :smov 1 :life 200 :x 100 :y 100}
          s    {:stars (assoc (vec (repeat ex/ch-max {:used 0 :count 0})) 0 star) :tick 0}
          s2   (run 2 s)
          st   (nth (:stars s2) 0)]
      (is (= 1 (:smov st)))
      (is (= (mod (:count st) 2) (mod (:sban st) 2))))))

(deftest on-draw-renders-visible-stars
  (testing "图样 0（灭相）不产命令；亮星产 draw-image"
    (let [pat {:img :fake :w 256 :h 256}
          s   {:stars [{:used 1 :count 0 :sban 1 :smov 1 :life 200 :x 10 :y 20}
                       {:used 1 :count 0 :sban 0 :smov 1 :life 200 :x 30 :y 40}
                       {:used 0 :count 0 :sban 1 :smov 0 :life 200 :x 0 :y 0}]
               :tick 0}
          cmds ((:on-draw ex/example) s {:pat pat})]
      (is (= [[:rect 0 0 592 432 {:fill "#000"}]
              [:translate 10 20 [[:draw-image pat 0 0 {:sx 48 :sy 16 :sw 16 :sh 16}]]]]
             cmds)))))
