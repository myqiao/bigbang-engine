(ns examples.ex03-overlap-test
  "例 3 纯逻辑测试：两层地图形状 + 精灵两步合成结构 + 键盘切换（node 直跑）。"
  (:require [cljs.test :refer [deftest is testing]]
            [examples.ex03-overlap :as ex]))

(deftest maps-have-book-shape
  (testing "两层 37×27 列主序（原书 [X,Y]）"
    (is (= 37 (count ex/ptmap1)))
    (is (every? #(= 27 (count %)) ex/ptmap1))
    (is (= 37 (count ex/ptmap2)))
    (testing "图样集与原书一致（背景 = 天空集，前景 = 精灵集含 0 透明）"
      (is (= #{0 2 3 4 5 6 12} (set (flatten ex/ptmap1))))
      (is (= #{0 7 12 17 18} (set (flatten ex/ptmap2)))))))

(deftest scene-layers-background-then-sprites
  (testing "多重地图：背景层条目在前，精灵两步合成在后（z-order）"
    (let [pat  {:img :fake :w 256 :h 256}
          _    (reset! ex/xpat-cache :fake-xpat-surface)   ; 注入假 mask 表（烘焙是浏览器侧的）
          cmds ((:on-draw ex/example) {:view :scene} {:pat pat})
          ;; 探针：找任意一条前景精灵的合成结构（前景 tile 17 → 源裁剪 sx=16 sy=16）
          sprite-translates (filter (fn [c] (and (= :translate (first c))
                                                 (let [[_ _ _ sub] c]
                                                   (some (fn [x] (= :composite (first x))) sub))))
                                    cmds)]
      (testing "清单 = 舞台底板 + 两层非零格（0 号透明跳过——原书效率要点）"
        (is (= (+ 1  ; 舞台底板
                  (count (filter (fn [p] (not= p 0)) (flatten ex/ptmap1)))
                  (count (filter (fn [p] (not= p 0)) (flatten ex/ptmap2))))
               (count cmds))))
      (testing "精灵 = lighter(mask) + multiply(图样) 两步合成（首个前景格 tile 7 → 源 112,0）"
        (is (= [[:composite "lighter" [[:draw-image :fake-xpat-surface 0 0 {:sx 112 :sy 0 :sw 16 :sh 16}]]]
                [:composite "multiply" [[:draw-image pat 0 0 {:sx 112 :sy 0 :sw 16 :sh 16}]]]]
               (let [[_ _ _ sub] (first sprite-translates)]
                 sub)))))))

(deftest scene-stage-is-first-command
  (testing "场景首条 = 舞台底板（592×432）"
    (let [_    (reset! ex/xpat-cache :fake-xpat-surface)
          pat  {:img :fake :w 256 :h 256}
          cmds ((:on-draw ex/example) {:view :scene} {:pat pat})]
      (is (= [[:rect 0 0 592 432 {:fill "#000"}]] (take 1 cmds)))
      (is (pos? (count cmds))))))

(deftest on-key-switches-views
  (testing "1 = 模板表 / 2 = 场景；其余不动"
    (is (= {:view :xpat} ((:on-key ex/example) {:view :scene} "1")))
    (is (= {:view :scene} ((:on-key ex/example) {:view :xpat} "2")))
    (is (= {:view :scene} ((:on-key ex/example) {:view :scene} "x")))))
