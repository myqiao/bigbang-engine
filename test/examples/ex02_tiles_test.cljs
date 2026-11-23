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

(deftest map->cmds-translates-nonzero-tiles
  (testing "tile→IR：每格一条 [:image 源裁剪]，0 号跳过"
    (let [pat {:img :fake :w 256 :h 256}
          cmds ((:on-draw ex/example) {:map :map1} {:pat pat})]
      (testing "非零格数 = 清单长度"
        (is (= (count (remove zero? ex/ptmap1)) (count cmds))))
      (testing "首条命令：tile 7 → 源裁剪 (112,0) 16×16，目标格 (0,0)"
        (is (= [:image pat 0 0 {:sx 112 :sy 0 :sw 16 :sh 16}] (first cmds)))))))

(deftest map2-uses-column-major-indexing
  (testing "二维地图按 [x][y] 索引（原书列主序）"
    ;; ptmap2[0][0] 是图 2 的第 1 项 = 2 → 目标格 (0,0)，源裁剪 (2 mod 16)*16=32, (quot 2 16)*16=0
    (let [cmds ((:on-draw ex/example) {:map :map2} {:pat {:img :fake :w 256 :h 256}})]
      (is (= [:image {:img :fake :w 256 :h 256} 0 0 {:sx 32 :sy 0 :sw 16 :sh 16}]
             (first cmds))))))

(deftest on-key-switches-maps
  (testing "1/2 切换地图；其余键不动（经契约取 handler——defn- 私有）"
    (let [on-key (:on-key ex/example)]
      (is (= {:map :map1} (on-key {:map :map2} "1")))
      (is (= {:map :map2} (on-key {:map :map1} "2")))
      (is (= {:map :map1} (on-key {:map :map1} "x"))))))
