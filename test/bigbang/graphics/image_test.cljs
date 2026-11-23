(ns bigbang.graphics.image-test
  "名词组合层测试：Image = 命令清单（IR）片段，empty-scene 舞台 + place 叠加（node 直跑，纯数据断言）。"
  (:require [cljs.test :refer [deftest is testing]]
            [bigbang.graphics.image :as img]))

(deftest primitives-are-command-fragments
  (testing "图元：外接框左上角锚定（rect 锚 (0,0)；圆心随之外推到 (r,r)）"
    (is (= [[:rect 0 0 32 32 {:fill "#f60"}]] (img/rect 32 32 {:fill "#f60"})))
    (is (= [[:circle 10 10 10 {:fill "#fff"}]] (img/circle 10 {:fill "#fff"})))))

(deftest empty-scene-is-the-stage
  (testing "舞台：必画底板矩形，默认底色 = 默认背景色（backdrop）"
    (is (= [[:rect 0 0 640 480 {:fill "#000"}]] (img/empty-scene 640 480))))
  (testing "opts {:fill …} 可覆盖底色"
    (is (= [[:rect 0 0 640 480 {:fill "#1a1a2e"}]]
           (img/empty-scene 640 480 {:fill "#1a1a2e"})))))

(deftest place-stacks-over-the-stage
  (testing "place：图层叠在舞台/宿主之上（under 先画、img 后画盖住）"
    (let [icon  (img/rect 32 32 {:fill "#f60"})
          panel (img/rect 592 432 {:fill "#101018"})]
      (is (= [[:rect 0 0 640 480 {:fill "#000"}]
              [:translate 24 24 [[:rect 0 0 592 432 {:fill "#101018"}]]]
              [:translate 100 200 [[:rect 0 0 32 32 {:fill "#f60"}]]]]
             (img/place icon 100 200
                        (img/place panel 24 24 (img/empty-scene 640 480 {:fill "#000"}))))))))

(deftest scene-stacks-placed-images-over-stage
  (testing "scene：舞台 + 定位图序列（顺序 = z-order，后者在上）——游戏场景的标准名词书写"
    (let [placed [[(img/rect 592 432 {:fill "#101018"}) 24 24]
                  [(img/rect 32 32 {:fill "#f60"}) 100 200]]]
      (is (= [[:rect 0 0 592 432 {:fill "#000"}]
              [:translate 24 24 [[:rect 0 0 592 432 {:fill "#101018"}]]]
              [:translate 100 200 [[:rect 0 0 32 32 {:fill "#f60"}]]]]
             (img/scene 592 432 placed))))))

(deftest primitives-carry-size-metadata
  (testing "图元产物携带尺寸元数据（meta 不参与结构相等——断言兼容）"
    (is (= {:width 32 :height 32} (meta (img/rect 32 32 {:fill "#f60"}))))
    (is (= {:width 20 :height 20} (meta (img/circle 10 {:fill "#fff"}))))
    (is (= {:width 592 :height 432} (meta (img/empty-scene 592 432))))
    (is (nil? (meta (img/text "hi"))))                            ; text 不携带
    (is (= {:width 16 :height 16} (meta (img/draw-image {:img :fake :w 256 :h 256} {:sx 0 :sy 0 :sw 16 :sh 16}))))
    (testing "结构相等不受 meta 影响"
      (is (= [[:rect 0 0 32 32 {:fill "#f60"}]] (img/rect 32 32 {:fill "#f60"}))))))

(deftest overlay-centers-and-unions
  (testing "overlay：中心对齐叠加，第一个参数在最上层，尺寸取并集"
    (let [bg   (img/rect 100 60 {:fill "#101018"})
          dot  (img/circle 10 {:fill "#f60"})
          out  (img/overlay dot bg)]
      (testing "产物尺寸 = 并集（100×60）"
        (is (= {:width 100 :height 60} (meta out))))
      (testing "bg（100×60）居中偏移 (0,0)，dot（20×20）居中偏移 (40,20)；dot 在上层（列表后位）"
        (is (= [[:translate 0 0 [[:rect 0 0 100 60 {:fill "#101018"}]]]
                [:translate 40 20 [[:circle 10 10 10 {:fill "#f60"}]]]]
               out))))
      (testing "三图叠加：参数 1 最上（列表末位）"
        (let [a (img/rect 10 10 {:fill "#a"})
              b (img/rect 20 20 {:fill "#b"})
              c (img/rect 30 30 {:fill "#c"})]
          (is (= [[:translate 0 0 [[:rect 0 0 30 30 {:fill "#c"}]]]
                  [:translate 5 5 [[:rect 0 0 20 20 {:fill "#b"}]]]
                  [:translate 10 10 [[:rect 0 0 10 10 {:fill "#a"}]]]]
                 (img/overlay a b c)))))))

(deftest overlay-xy-anchors-first-image-to-second-center
  (testing "2htdp overlay/xy 语义：img1 左上角锚于 img2 中心的 (dx,dy) 偏移，img1 在上层")
  (let [blue (img/rect 20 20 {:fill "blue"})
        red  (img/rect 100 100 {:fill "red"})]
    (testing "Racket 文档例：(overlay/xy blue 50 50 red) → 蓝左上落 (100,100)，并集 120×120"
      (let [out (img/overlay-xy blue 50 50 red)]
        (is (= {:width 120 :height 120} (meta out)))
        (is (= [[:translate 0 0 [[:rect 0 0 100 100 {:fill "red"}]]]
                [:translate 100 100 [[:rect 0 0 20 20 {:fill "blue"}]]]]
               out))))
    (testing "负偏移向包围盒外扩展：(overlay-xy blue -60 0 red) → 并集 110×100，红右移 10"
      (let [out (img/overlay-xy blue -60 0 red)]
        (is (= {:width 110 :height 100} (meta out)))
        (is (= [[:translate 10 0 [[:rect 0 0 100 100 {:fill "red"}]]]
                [:translate 0 50 [[:rect 0 0 20 20 {:fill "blue"}]]]]
               out))))
    (testing "产物可继续组合（携带尺寸元数据）"
      (is (= 120 (:width (meta (img/overlay (img/rect 10 10 {})
                                            (img/overlay-xy blue 50 50 red)))))))))

(deftest overlay-requires-known-size
  (testing "text（无尺寸元数据）→ 响亮报错"
    (is (thrown-with-msg? js/Error #"尺寸已知"
          (img/overlay (img/rect 10 10 {}) (img/text "hi"))))
    (is (thrown-with-msg? js/Error #"尺寸已知"
          (img/overlay-xy (img/text "hi") 0 0 (img/rect 10 10 {})))))
  (testing "空参数 → 响亮报错"
    (is (thrown-with-msg? js/Error #"至少需要一个图" (img/overlay)))))

(deftest fragments-mix-with-verbs
  (testing "同语言可混排：名词片段与动词直写用 into 拼接（ADR #9）"
    (is (= [[:rect 0 0 640 480 {:fill "#000"}]             ; 舞台底板（名词片段首条）
            [:text "direct verb" 10 10 {:fill "#fff"}]]    ; 动词直写穿插
           (into (img/empty-scene 640 480)
                 [[:text "direct verb" 10 10 {:fill "#fff"}]])))))
