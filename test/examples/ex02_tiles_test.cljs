(ns examples.ex02-tiles-test
  "例 2 纯逻辑测试：地图数据 + 图样翻译 + 烘焙盖章（node 直跑）。"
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

(deftest placed-tiles-translates-nonzero-tiles
  (testing "tile 翻译：每非零格一条绘制命令；tile 7 → 源裁剪 (112,0)"
    (let [pat  {:img :fake :w 256 :h 256}
          cmds (ex/placed-tiles :map1 pat)]
      (is (= (count (remove zero? ex/ptmap1)) (count cmds)))
      (is (= [:draw-image pat 0 0 {:sx 112 :sy 0 :sw 16 :sh 16}]
             (first cmds))))))

(deftest placed-tiles-uses-column-major-for-map2
  (testing "二维地图按 [x][y] 索引（原书列主序）；tile 2 → 源裁剪 (32,0)"
    (let [cmds (ex/placed-tiles :map2 {:img :fake :w 256 :h 256})]
      (is (= [:draw-image {:img :fake :w 256 :h 256} 0 0 {:sx 32 :sy 0 :sw 16 :sh 16}]
             (first cmds))))))

(deftest on-draw-stamps-baked-world
  (testing "渲染 = 当前地图的离屏画面盖章（烘焙结果经注入，node 不跑 DOM 烘焙）"
    (let [fake-world {:img :fake :w 592 :h 432}]
      (reset! ex/worlds {:map1 fake-world})
      (let [cmds ((:on-draw ex/example) {:map :map1} {:pat {:img :fake :w 256 :h 256}})]
        (is (= [[:draw-image fake-world 0 0]] cmds))))))

(deftest on-key-switches-maps
  (testing "1/2 切换地图；其余键不动"
    (is (= {:map :map1} ((:on-key ex/example) {:map :map2} "1")))
    (is (= {:map :map2} ((:on-key ex/example) {:map :map1} "2")))
    (is (= {:map :map1} ((:on-key ex/example) {:map :map1} "x")))))
