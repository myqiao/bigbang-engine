(ns bigbang.graphics.image-test
  "名词组合层测试：Image = 命令清单（IR）片段，empty-scene 舞台 + underlay-xy 定位（node 直跑，纯数据断言）。"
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
           (img/empty-scene 640 480 {:fill "#1a1a2e"}))))
  (testing "携带整幅尺寸元数据"
    (is (= {:width 592 :height 432} (meta (img/empty-scene 592 432))))))

(deftest primitives-carry-size-metadata
  (testing "图元产物携带尺寸元数据（meta 不参与结构相等——断言兼容）"
    (is (= {:width 32 :height 32} (meta (img/rect 32 32 {:fill "#f60"}))))
    (is (= {:width 20 :height 20} (meta (img/circle 10 {:fill "#fff"}))))

    (is (nil? (meta (img/text "hi"))))                            ; text 不携带
    (is (= {:width 16 :height 16} (meta (img/image {:img :fake :w 256 :h 256} {:x 0 :y 0 :w 16 :h 16}))))
    (testing "结构相等不受 meta 影响"
      (is (= [[:rect 0 0 32 32 {:fill "#f60"}]] (img/rect 32 32 {:fill "#f60"}))))))

(deftest image-nil-source-throws-loud
  (testing "图源为 nil（assets 忘声明/键名错）→ 构造 image 时精确报错，而非 TypeError"
    (is (thrown-with-msg? js/Error #"图源为 nil" (img/image nil)))))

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

(deftest overlay-xy-shifts-i2-keeping-i1-at-anchor
  (testing "官方定义：左上角对齐后 i2 右移 x、下移 y；i1 在顶层留在锚位")
  (let [blue (img/rect 20 20 {:fill "blue"})
        red  (img/rect 100 100 {:fill "red"})]
    (testing "(overlay-xy blue 50 50 red)：红移到 (50,50)，蓝在原点，并集 150×150"
      (let [out (img/overlay-xy blue 50 50 red)]
        (is (= {:width 150 :height 150} (meta out)))
        (is (= [[:translate 50 50 [[:rect 0 0 100 100 {:fill "red"}]]]
                [:translate 0 0 [[:rect 0 0 20 20 {:fill "blue"}]]]]
               out))))
    (testing "负偏移向左扩展包围盒并归一：(overlay-xy blue -60 0 red) → 100×100，红 (0,0) 蓝 (60,0)"
      (let [out (img/overlay-xy blue -60 0 red)]
        (is (= {:width 100 :height 100} (meta out)))
        (is (= [[:translate 0 0 [[:rect 0 0 100 100 {:fill "red"}]]]
                [:translate 60 0 [[:rect 0 0 20 20 {:fill "blue"}]]]]
               out))))))

(deftest underlay-xy-and-underlay-are-inverses
  (testing "官方等价式：(underlay-xy i1 x y i2) = (overlay-xy i2 (- x) (- y) i1)——逐条相等"
    (let [blue (img/rect 20 20 {:fill "blue"})
          red  (img/rect 100 100 {:fill "red"})]
      (is (= (img/overlay-xy red -50 -50 blue)
             (img/underlay-xy blue 50 50 red)))))
  (testing "underlay = (overlay i2 i1)：i1 垫在 i2 之下"
    (let [blue (img/rect 20 20 {:fill "blue"})
          red  (img/rect 100 100 {:fill "red"})]
      (is (= (img/overlay red blue)
             (img/underlay blue red)))
      (testing "underlay 清单：蓝（i1）先画在底层，红后画在上层"
        (is (= [[:translate 40 40 [[:rect 0 0 20 20 {:fill "blue"}]]]
                [:translate 0 0 [[:rect 0 0 100 100 {:fill "red"}]]]]
               (img/underlay blue red)))))))

(deftest overlay-requires-known-size
  (testing "text（无尺寸元数据）→ 响亮报错"
    (is (thrown-with-msg? js/Error #"尺寸已知"
          (img/overlay (img/rect 10 10 {}) (img/text "hi"))))
    (is (thrown-with-msg? js/Error #"尺寸已知"
          (img/overlay-xy (img/text "hi") 0 0 (img/rect 10 10 {})))))
  (testing "空参数 → 响亮报错"
    (is (thrown-with-msg? js/Error #"至少需要一个图" (img/overlay)))))

(deftest copy-rect-produces-command-with-target-size
  (testing "copy-rect：产物尺寸 = 目标图尺寸，两矩形与位运算模式原样进命令"
    (let [target (img/rect 100 60 {:fill "#000"})
          out    (img/copy-rect target {:x 10 :y 20 :w 30 :h 40}
                                :mask {:x 1 :y 2 :w 30 :h 40} :xor)]
      (is (= {:width 100 :height 60} (meta out)))
      (is (= [[:copy-rect target {:x 10 :y 20 :w 30 :h 40}
               :mask {:x 1 :y 2 :w 30 :h 40} :xor]]
             out))))
  (testing "目标可传 assets 条目：自动转成整图命令"
    (let [out (img/copy-rect {:img :bg :w 64 :h 48}
                             {:x 0 :y 0 :w 8 :h 8}
                             :mask {:x 0 :y 0 :w 8 :h 8} :or)]
      (is (= {:width 64 :height 48} (meta out)))
      (is (= [[:copy-rect [[:draw-image {:img :bg :w 64 :h 48} 0 0]]
               {:x 0 :y 0 :w 8 :h 8} :mask {:x 0 :y 0 :w 8 :h 8} :or]]
             out))))
  (testing "目标尺寸未知（text）→ 响亮报错"
    (is (thrown-with-msg? js/Error #"尺寸已知"
          (img/copy-rect (img/text "hi") {:x 0 :y 0 :w 1 :h 1}
                         :mask {:x 0 :y 0 :w 1 :h 1} :copy)))))

(deftest brush-copy-produces-command-with-target-size
  (testing "brush-copy：尺寸取目标图，色键与两矩形原样进命令"
    (let [target (img/rect 100 60 {:fill "#000"})
          out    (img/brush-copy target {:x 10 :y 20 :w 16 :h 16}
                                 :sprite {:x 0 :y 0 :w 16 :h 16} "#ff00ff")]
      (is (= {:width 100 :height 60} (meta out)))
      (is (= [[:brush-copy target {:x 10 :y 20 :w 16 :h 16}
               :sprite {:x 0 :y 0 :w 16 :h 16} "#ff00ff"]]
             out)))))

(deftest fragments-mix-with-verbs
  (testing "同语言可混排：名词片段与动词直写用 into 拼接（ADR #9）"
    (is (= [[:rect 0 0 640 480 {:fill "#000"}]             ; 舞台底板（名词片段首条）
            [:text "direct verb" 10 10 {:fill "#fff"}]]    ; 动词直写穿插
           (into (img/empty-scene 640 480)
                 [[:text "direct verb" 10 10 {:fill "#fff"}]])))))
