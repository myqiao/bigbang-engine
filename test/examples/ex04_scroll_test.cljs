(ns examples.ex04-scroll-test
  "例 4 纯逻辑测试：世界生成规则 + 滚动移动/wrap + 视口命令（node 直跑）。"
  (:require [cljs.test :refer [deftest is testing]]
            [examples.ex04-scroll :as ex]))

;; 世界查找是私有纯函数——经视口命令间接验证

(deftest on-tick-moves-by-mdot-and-wraps
  (testing "方向键移动 2px/拍（1 上 2 下 3 左 4 右）"
    (let [s {:mx 1000 :my 1000 :dir 1}]
      (is (= 998 (:my ((:on-tick ex/example) s)))))          ; 上：my-
    (is (= 1002 (:my ((:on-tick ex/example) {:mx 1000 :my 1000 :dir 2}))))
    (is (= 998  (:mx ((:on-tick ex/example) {:mx 1000 :my 1000 :dir 3}))))
    (is (= 1002 (:mx ((:on-tick ex/example) {:mx 1000 :my 1000 :dir 4})))))
  (testing "dir 0（停止）不动"
    (is (= 1000 (:mx ((:on-tick ex/example) {:mx 1000 :my 1000 :dir 0})))))
  (testing "甜甜圈 wrap：0 往左 → 绕到世界右端（4096-2）"
    (is (= (- ex/world-px 2) (:mx ((:on-tick ex/example) {:mx 0 :my 0 :dir 3}))))))

(deftest on-key-sets-direction
  (testing "方向键/空格（对应原书 5 按钮）"
    (is (= 1 (:dir ((:on-key ex/example) {:dir 0} "ArrowUp"))))
    (is (= 2 (:dir ((:on-key ex/example) {:dir 0} "ArrowDown"))))
    (is (= 3 (:dir ((:on-key ex/example) {:dir 0} "ArrowLeft"))))
    (is (= 4 (:dir ((:on-key ex/example) {:dir 0} "ArrowRight"))))
    (is (= 0 (:dir ((:on-key ex/example) {:dir 4} " "))))
    (is (= 4 (:dir ((:on-key ex/example) {:dir 4} "x"))))))

(deftest viewport-produces-scene
  (testing "视口：舞台底板 + 38×28 格 tile（覆盖细偏移）"
    (let [pat  {:img :fake :w 256 :h 256}
          cmds ((:on-draw ex/example) {:mx 0 :my 0} {:pat pat})]
      (is (= [[:rect 0 0 592 432 {:fill "#000"}]] (take 1 cmds)))
      (is (= (inc (* 38 28)) (count cmds))))))

(deftest viewport-tiles-wrap-around-world
  (testing "甜甜圈：mx=0（视口左上 = 世界格 0）；mx 负偏移格 = mod 256 后的尾部格"
    ;; 格 (0,0) 边界 → 图样 2 → 源裁剪 (32,0)
    (let [pat  {:img :fake :w 256 :h 256}
          cmds ((:on-draw ex/example) {:mx 0 :my 0} {:pat pat})
          [_ _ _ sub] (second cmds)]
      (is (= [[:draw-image pat 0 0 {:sx 32 :sy 0 :sw 16 :sh 16}]] sub)))))
