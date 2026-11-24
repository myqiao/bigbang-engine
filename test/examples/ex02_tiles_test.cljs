(ns examples.ex02-tiles-test
  "例 2 纯逻辑测试：地图数据 + 图样切图 + 定位序列 + 合成图缓存（node 直跑）。"
  (:require [cljs.test :refer [deftest is testing]]
            [examples.ex02-tiles :as ex]))

(deftest maps-have-book-shape
  (testing "两张地图 37×27（原书 Yoko×Tate = 999 格）"
    (is (= 999 (count ex/ptmap1)))
    (is (= 37 (count ex/ptmap2)))
    (is (every? #(= 27 (count %)) ex/ptmap2))
    (testing "图样编号与原书一致"
      (is (= #{1 7 8 9 10 11} (set ex/ptmap1)))
      (is (= #{2 3 4 5 6 12} (set (flatten ex/ptmap2)))))))

(deftest placed-tiles-lays-out-nonzero-tiles
  (testing "格 (0,0) 的图样 7 → 切图放 (0,0)；0 号格跳过"
    (let [pat  {:img :fake :w 256 :h 256}
          laid (ex/placed-tiles :map1 pat)]
      (is (= (count (remove zero? ex/ptmap1)) (count laid)))
      (is (= [[[:draw-image pat 0 0 {:sx 112 :sy 0 :sw 16 :sh 16}]] 0 0]
             (first laid))))))

(deftest placed-tiles-uses-column-major-for-map2
  (testing "二维地图按 [x][y] 索引（原书列主序）；格 (0,0) 图样 2 → 切图 (32,0)"
    (let [laid (ex/placed-tiles :map2 {:img :fake :w 256 :h 256})]
      (is (= [[[:draw-image {:img :fake :w 256 :h 256} 0 0 {:sx 32 :sy 0 :sw 16 :sh 16}]] 0 0]
             (first laid))))))

(deftest world-composes-all-tiles-over-backdrop
  (testing "贴图函数：背景铺色 + 全部图样按坐标贴上（合成图 = 数据清单）"
    (let [pat {:img :fake :w 256 :h 256}
          w   (ex/world pat :map1)]
      (is (= [[:rect 0 0 592 432 {:fill "#000"}]
              [:translate 0 0 [[:draw-image pat 0 0 {:sx 112 :sy 0 :sw 16 :sh 16}]]]]
             (take 2 w)))
      (testing "图样数 + 1（背景）"
        (is (= (inc (count (remove zero? ex/ptmap1))) (count w)))))))

(deftest world-cached-returns-same-data
  (testing "缓存：同一地图键返回同一合成图（纯值缓存，数据不变）"
    (let [pat {:img :fake :w 256 :h 256}]
      (reset! ex/worlds {})
      (let [w1 (ex/world-cached pat :map1)]
        (is (= w1 (ex/world-cached pat :map1))))
      (reset! ex/worlds {:map1 ::precomputed})
      (is (= ::precomputed (ex/world-cached pat :map1))))))

(deftest on-draw-returns-composed-world
  (testing "on-draw 返回合成图（数据清单），引擎负责绘制"
    (let [pat {:img :fake :w 256 :h 256}]
      (reset! ex/worlds {})
      (let [cmds ((:on-draw ex/example) {:map :map1} {:pat pat})]
        (is (= (ex/world pat :map1) cmds))))))

(deftest on-key-switches-maps
  (testing "1/2 切换地图；其余键不动"
    (is (= {:map :map1} ((:on-key ex/example) {:map :map2} "1")))
    (is (= {:map :map2} ((:on-key ex/example) {:map :map1} "2")))
    (is (= {:map :map1} ((:on-key ex/example) {:map :map1} "x")))))
