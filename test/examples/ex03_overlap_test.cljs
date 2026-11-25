(ns examples.ex03-overlap-test
  "例 3 纯逻辑测试：两层地图数据 + 非零格遍历 + copy-rect/brush-copy 拼合（node 直跑）。"
  (:require [cljs.test :refer [deftest is testing]]
            [bigbang.graphics.color :as color]
            [bigbang.graphics.image :as img]
            [examples.ex03-overlap :as ex]))

(deftest maps-have-book-shape
  (testing "两层地图都是 37 列 × 27 行（原书 Ptmap1/Ptmap2）"
    (is (= 37 (count ex/PTMAP1)))
    (is (= 37 (count ex/PTMAP2)))
    (is (every? #(= 27 (count %)) ex/PTMAP1))
    (is (every? #(= 27 (count %)) ex/PTMAP2))))

(deftest map->tiles-skips-zero
  (testing "贴图清单不含 0 号格，数量与手数一致"
    (let [tiles (ex/map->tiles ex/PTMAP2)]
      (is (= (count (remove zero? (flatten ex/PTMAP2))) (count tiles)))
      (is (every? #(not= 0 (nth % 2)) tiles)))))

(deftest on-draw-builds-background-with-copy-rect
  (testing "背景层：empty-scene 起底，逐格 copy-rect（:copy）"
    (let [tile-sheet {:img :fake :w 256 :h 256}
          expected   (reduce (fn [scene [x y tile-number]]
                               (img/copy-rect scene
                                              {:x (* x ex/TILE-SIZE) :y (* y ex/TILE-SIZE)
                                               :w ex/TILE-SIZE :h ex/TILE-SIZE}
                                              tile-sheet
                                              {:x (* (mod tile-number 16) ex/TILE-SIZE)
                                               :y (* (quot tile-number 16) ex/TILE-SIZE)
                                               :w ex/TILE-SIZE :h ex/TILE-SIZE}
                                              :copy))
                             (img/empty-scene ex/STAGE-WIDTH ex/STAGE-HEIGHT {:fill color/black})
                             (ex/map->tiles ex/PTMAP1))]
      (is (= expected ((:on-draw ex/example) {:view :background} {:tile-sheet tile-sheet}))))))

(deftest on-draw-adds-keyed-sprites
  (testing "精灵层：在背景之上逐格 brush-copy（白色色键）"
    (let [tile-sheet {:img :fake :w 256 :h 256}
          background ((:on-draw ex/example) {:view :background} {:tile-sheet tile-sheet})
          expected   (reduce (fn [scene [x y tile-number]]
                               (img/brush-copy scene
                                               {:x (* x ex/TILE-SIZE) :y (* y ex/TILE-SIZE)
                                                :w ex/TILE-SIZE :h ex/TILE-SIZE}
                                               tile-sheet
                                               {:x (* (mod tile-number 16) ex/TILE-SIZE)
                                                :y (* (quot tile-number 16) ex/TILE-SIZE)
                                                :w ex/TILE-SIZE :h ex/TILE-SIZE}
                                               ex/TRANSPARENT-COLOR))
                             background
                             (ex/map->tiles ex/PTMAP2))]
      (is (= expected ((:on-draw ex/example) {:view :sprites} {:tile-sheet tile-sheet}))))))

(deftest on-key-switches-views
  (testing "1/2 切换视图；其余键不动"
    (is (= {:view :background} ((:on-key ex/example) {:view :sprites} "1")))
    (is (= {:view :sprites} ((:on-key ex/example) {:view :background} "2")))
    (is (= {:view :background} ((:on-key ex/example) {:view :background} "x")))))
