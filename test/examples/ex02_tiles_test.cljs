(ns examples.ex02-tiles-test
  "例 2 纯逻辑测试：地图数据形状 + tile→IR 翻译 + 键盘切换（node 直跑，零 DOM）。"
  (:require [cljs.test :refer [deftest is testing]]
            [examples.ex02-tiles :as ex]))

(deftest maps-have-book-shape
  (testing "两张地图都是 37×27（原书 Yoko×Tate = 999 格）"
    (is (= 999 (count ex/ptmap1)))
    (is (= 37 (count ex/ptmap2)))
    (is (every? #(= 27 (count %)) ex/ptmap2))
    (testing "图样编号与原书一致（图 1 用 1/7/8/9/10/11，图 2 用 2/3/4/5/6/12）"
      (is (= #{1 7 8 9 10 11} (set ex/ptmap1)))
      (is (= #{2 3 4 5 6 12} (set (flatten ex/ptmap2)))))))

(deftest on-draw-builds-tile-scene
  (testing "名词派：on-draw = 舞台 + 999 个定位图样（每格一条 [:translate]）"
    (let [pat {:img :fake :w 256 :h 256}
          cmds ((:on-draw ex/example) {:map :map1} {:pat pat})]
      (testing "首条 = 舞台底板（592×432，默认底色）"
        (is (= [[:rect 0 0 592 432 {:fill "#000"}]] (take 1 cmds))))
      (testing "tile 7 在格 (0,0) → translate 包装 + 源裁剪 (112,0) 16×16"
        (is (= [:translate 0 0 [[:draw-image pat 0 0 {:sx 112 :sy 0 :sw 16 :sh 16}]]]
               (second cmds))))
      (testing "非零格数 = translate 条数（+1 条底板）"
        (is (= (inc (count (remove zero? ex/ptmap1))) (count cmds)))))))

(deftest map2-uses-column-major-indexing
  (testing "二维地图按 [x][y] 索引（原书列主序）"
    ;; ptmap2[0][0] = 2 → 格 (0,0)，源裁剪 (2 mod 16)*16=32, (quot 2 16)*16=0
    (let [cmds ((:on-draw ex/example) {:map :map2} {:pat {:img :fake :w 256 :h 256}})]
      (is (= [:translate 0 0 [[:draw-image {:img :fake :w 256 :h 256} 0 0 {:sx 32 :sy 0 :sw 16 :sh 16}]]]
             (second cmds))))))

(deftest on-key-switches-maps
  (testing "1/2 切换地图；其余键不动（经契约取 handler——defn- 私有）"
    (let [on-key (:on-key ex/example)]
      (is (= {:map :map1} (on-key {:map :map2} "1")))
      (is (= {:map :map2} (on-key {:map :map1} "2")))
      (is (= {:map :map1} (on-key {:map :map1} "x"))))))
