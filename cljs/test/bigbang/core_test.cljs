(ns bigbang.core-test
  "循环数学纯函数测试：纯数据进出，node 直跑无 DOM。"
  (:require [cljs.test :refer [deftest is testing]]
            [bigbang.core :as bb]))

(deftest cap-dt-drops-backlog
  (testing "死亡螺旋补丁：切后台积压 5s → 只补 100ms"
    (is (= 100 (bb/cap-dt 5000))))
  (testing "正常帧不受影响"
    (is (= 16 (bb/cap-dt 16)))))

(deftest accumulate-merges-dt-and-carries-remainder
  (let [[s a] (bb/accumulate {:n 0} 0 45 20 (fn [s] (update s :n inc)))]
    (testing "45ms → 走 2 步"
      (is (= {:n 2} s)))
    (testing "余 5ms 跨帧累计"
      (is (= 5 a)))))

(deftest accumulate-runs-many-steps-in-one-call
  (let [[s a] (bb/accumulate {:n 0} 0 100 20 (fn [s] (update s :n inc)))]
    (testing "dt 上限内一帧补满 5 步（掉帧恢复）"
      (is (= {:n 5} s)))
    (is (= 0 a))))

(deftest accumulate-is-pure
  (testing "同样输入得到同样输出"
    (is (= (bb/accumulate 0 10 16 20 inc)
           (bb/accumulate 0 10 16 20 inc)))))

(deftest accumulate-no-tick-without-on-tick
  (testing "无 on-tick 的例题不走步，只累计时间"
    (is (= [{:n 0} 16] (bb/accumulate {:n 0} 0 16 20 nil)))))

(deftest accumulate-no-tick-with-zero-tick-rate
  (testing "tick-rate 非法（0）时不走步、不死循环"
    (is (= [{:n 0} 16] (bb/accumulate {:n 0} 0 16 0 (fn [s] (update s :n inc)))))))
