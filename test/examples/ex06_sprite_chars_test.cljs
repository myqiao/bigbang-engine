(ns examples.ex06-sprite-chars-test
  "例 6 纯逻辑测试：移动模式轮换 + Used 开关 + 同心背景（node 直跑，经契约）。"
  (:require [cljs.test :refer [deftest is testing]]
            [examples.ex06-sprite-chars :as ex]))

(defn- tick-one [chr]
  (nth (:chrs ((:on-tick ex/example) {:chrs [chr]})) 0))

(defn- draw-with [chrs pat]
  (reset! ex/xpat-cache :fake-xpat-surface)
  ((:on-draw ex/example) {:chrs chrs} {:pat pat}))

(defn- translate-count [cmds]
  (count (filter (fn [c] (= :translate (first c))) cmds)))

(deftest sprites-registry-matches-book
  (testing "三个复合图案（2×3，2 号天蓝填充 + 各自图案）"
    (is (= 3 (count ex/sprites)))
    (is (= [2 2 24 25 26 27] (:tiles (get ex/sprites 0))))
    (is (= [2 2 28 29 30 31] (:tiles (get ex/sprites 1))))
    (is (= [2 2 32 33 48 49] (:tiles (get ex/sprites 2))))))

(deftest new-xy-moves-and-rotates
  (testing "模式 1 右 1px"
    (is (= 280 (:x (tick-one {:used 1 :sban 0 :x 279 :y 199 :smov 1})))))
  (testing "模式 2 上 2px"
    (is (= 197 (:y (tick-one {:used 1 :sban 0 :x 279 :y 199 :smov 2})))))
  (testing "smov 0 停止不动"
    (is (= 279 (:x (tick-one {:used 1 :sban 0 :x 279 :y 199 :smov 0})))))
  (testing "右出界 → 回 279 且轮换到模式 2"
    (let [c (tick-one {:used 1 :sban 0 :x 592 :y 199 :smov 1})]
      (is (= 279 (:x c)))
      (is (= 2 (:smov c)))))
  (testing "上出界 → 回 199 且轮换到模式 3"
    (let [c (tick-one {:used 1 :sban 0 :x 279 :y -30 :smov 2})]
      (is (= 199 (:y c)))
      (is (= 3 (:smov c))))))

(deftest used-flag-gates-drawing
  (testing "Used=0 的角色不产生绘制条目（原书角色开关）"
    (let [cmds (draw-with [{:used 0 :sban 0 :x 0 :y 0 :smov 0}
                           {:used 1 :sban 0 :x 16 :y 0 :smov 0}]
                          {:img :fake :w 256 :h 256})]
      ;; 背景层 999 条 translate + Used=1 角色 6 格；Used=0 的 6 格不画
      (is (= (+ 999 6) (translate-count cmds))))))

(deftest bg-concentric-via-draw
  (testing "背景同心矩形：外环 14 → 源裁剪 224,0（on-draw 次条）"
    (let [[_ _ _ sub] (nth (draw-with [] {:img :fake :w 256 :h 256}) 1)]
      (is (= [[:draw-image {:img :fake :w 256 :h 256} 0 0 {:sx 224 :sy 0 :sw 16 :sh 16}]] sub)))))
