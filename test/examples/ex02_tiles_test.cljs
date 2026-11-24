(ns examples.ex02-tiles-test
  "例 2 纯逻辑测试：地图数据 + 图样切图 + 定位序列 + 场景组装（node 直跑）。"
  (:require [cljs.test :refer [deftest is testing]]
            [bigbang.graphics.color :as color]
            [bigbang.graphics.image :as img]
            [examples.ex02-tiles :as ex]))

(deftest maps-have-book-shape
  (testing "两张地图 37×27（原书 Yoko×Tate = 999 格）"
    (is (= 999 (count ex/ptmap1)))
    (is (= 37 (count ex/ptmap2)))
    (is (every? #(= 27 (count %)) ex/ptmap2))
    (testing "图样编号与原书一致"
      (is (= #{1 7 8 9 10 11} (set ex/ptmap1)))
      (is (= #{2 3 4 5 6 12} (set (flatten ex/ptmap2)))))))

(deftest map->tiles-lays-out-nonzero-tiles
  (testing "格 (0,0) 的图样 7 → 切图放 (0,0)；0 号格跳过"
    (let [tile-sheet {:img :fake :w 256 :h 256}
          laid (ex/map->tiles :map1 tile-sheet)]
      (is (= (count (remove zero? ex/ptmap1)) (count laid)))
      (is (= [(img/image tile-sheet {:x 112 :y 0 :w 16 :h 16}) 0 0]
             (first laid))))))

(deftest map->tiles-uses-column-major-for-map2
  (testing "二维地图按 [x][y] 索引（原书列主序）；格 (0,0) 图样 2 → 切图 (32,0)"
    (let [tile-sheet {:img :fake :w 256 :h 256}
          laid (ex/map->tiles :map2 tile-sheet)]
      (is (= [(img/image tile-sheet {:x 32 :y 0 :w 16 :h 16}) 0 0]
             (first laid))))))

(deftest on-draw-composes-scene-over-empty-stage
  (testing "场景组装：empty-scene 底板 + 当前地图的全部图样（每帧直接组装）"
    (let [tile-sheet {:img :fake :w 256 :h 256}
          background (img/empty-scene ex/stage-width ex/stage-height {:fill color/black})
          expected   (reduce (fn [scene [image x y]]
                               (img/underlay-xy scene x y image))
                             background
                             (ex/map->tiles :map1 tile-sheet))
          cmds       ((:on-draw ex/example) {:map :map1} {:tile-sheet tile-sheet})]
      (testing "组装结果 = 背景 + 逐个平铺"
        (is (= expected cmds)))
      (testing "纯函数：同输入同输出"
        (is (= cmds ((:on-draw ex/example) {:map :map1} {:tile-sheet tile-sheet})))))))

(deftest on-key-switches-maps
  (testing "1/2 切换地图；其余键不动"
    (is (= {:map :map1} ((:on-key ex/example) {:map :map2} "1")))
    (is (= {:map :map2} ((:on-key ex/example) {:map :map1} "2")))
    (is (= {:map :map1} ((:on-key ex/example) {:map :map1} "x")))))
