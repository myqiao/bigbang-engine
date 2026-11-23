(ns examples.ex05-composite-chars-test
  "例 5 纯逻辑测试：复合图案 record + 时间差移动 + wrap（node 直跑）。"
  (:require [cljs.test :refer [deftest is testing]]
            [examples.ex05-composite-chars :as ex]))

(deftest init-chrs-match-book
  (testing "原书 Chr1-4：月亮(1×2, 5,6)/白云(2×1, 3,4)交替，节拍 2/3/4/5"
    (is (= 4 (count ex/init-chrs)))
    (is (= [5 6] (:tiles (nth ex/init-chrs 0))))
    (is (= [3 4] (:tiles (nth ex/init-chrs 1))))
    (is (= [1 2] [(:w (nth ex/init-chrs 0)) (:h (nth ex/init-chrs 0))]))
    (is (= [2 1] [(:w (nth ex/init-chrs 1)) (:h (nth ex/init-chrs 1))]))
    (is (= [2 3 4 5] (mapv :period ex/init-chrs)))
    (testing "全部从右端起（stage-w - 32）"
      (is (every? #(= (- ex/stage-w 32) (:x %)) ex/init-chrs)))))

(deftest on-tick-advances-by-own-period
  (testing "时间差：period 2 的角色 2 拍动 1px，period 5 的 5 拍才动"
    (let [tick (:on-tick ex/example)
          s0   {:chrs ex/init-chrs :tick 0}
          ;; 跑 4 拍：period2 的 x 减 2，period5 的 x 不动
          s4   (nth (iterate tick s0) 4)]
      (is (= (- ex/stage-w 34) (:x (nth (:chrs s4) 0))))   ; period 2：4 拍动 2 次
      (is (= (- ex/stage-w 32) (:x (nth (:chrs s4) 3))))))) ; period 5：还没动

(deftest wrap-at-left-edge
  (testing "出左界回右端（stage-w - 32，原书 DYoko-32）——经 on-tick（advance 私有）"
    (let [s {:chrs [{:x 0 :y 0 :w 1 :h 1 :tiles [5] :period 1 :acc 0}] :tick 0}]
      ;; x=0 走一拍 → x=-1 <0 → wrap 到右端
      (is (= (- ex/stage-w 32)
             (:x (nth (:chrs ((:on-tick ex/example) s)) 0)))))))

(deftest on-draw-builds-scene
  (testing "场景 = 舞台底板(天蓝) + 每角色 tiles 数量的定位图"
    (let [pat  {:img :fake :w 256 :h 256}
          cmds ((:on-draw ex/example) {:chrs ex/init-chrs} {:pat pat})
          tile-count (reduce + (map (fn [c] (count (:tiles c))) ex/init-chrs))]
      (is (= [[:rect 0 0 592 432 {:fill "#87ceeb"}]] (take 1 cmds)))
      (is (= (inc tile-count) (count cmds))))))
