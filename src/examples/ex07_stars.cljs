(ns examples.ex07-stars
  "例 7：星星的诞生与陨落——大量角色的登录/去除循环。
   角色池 30 槽（原书 ChMax=30）：星星不断登录（登录 → 闪烁 → 停顿 →
   慢落 → 加速坠落 → 陨落回收），槽位即内存的再利用——原书核心教学点。
   生命周期（原书 Stars 状态机 1:1）：
   0 等待（Count>life）→ 1 闪烁（图样 0/1 交替）→ 2 停顿 → 3 慢落 1px/拍
   → 4 加速坠落（y += Count，水滴效应）→ 出画布回收。
   随机数：原书 Random 不可回放——这里用确定性伪随机（hash state），
   视觉等效且保持纯函数（例 23 回放兼容，架构纪律优先）。
   图样：0=空白（闪烁的灭相，渲染跳过）、19=星（亮）、23=坠星。"
  (:require [bigbang.core :as bb]
            [bigbang.graphics.image :as img]))

;; ---- 常量 ----

(def ch-max 30)             ; 角色池槽数（原书 ChMax）
(def stage-w 592)
(def stage-h 432)

;; ---- 复合图案登记表（1×1 单图样角色）----

(def sprites
  {0 {:w 1 :h 1 :tiles [0]}    ; 空白（闪烁灭相）
   1 {:w 1 :h 1 :tiles [19]}   ; 星（亮）
   2 {:w 1 :h 1 :tiles [23]}}) ; 坠星

;; ---- 确定性伪随机（0..99）——纯函数，state 驱动 ----

(defn- rnd [seed]
  (mod (hash seed) 100))

;; ---- 星星生命周期 ----

(defn- spawn?
  "未使用槽：Count>20 且伪随机 <3% → 登录新星星（原书 StChk）。"
  [tick i star]
  (and (> (:count star) 20)
       (< (rnd [tick i]) 3)))

(defn- spawn
  "登录：随机位置/寿命（确定性伪随机替代原书 Random——可回放）。"
  [tick i]
  {:used 1
   :count 0
   :sban 1
   :smov 0
   :life (+ 100 (mod (rnd [tick i :life]) 80))
   :x    (mod (rnd [tick i :x]) (- stage-w 16))
   :y    (mod (rnd [tick i :y]) (- stage-h 16))})

(defn- step-star
  "一颗星星走一拍：Count 恒 +1，状态机按原书 Stars 1:1。"
  [tick i {:keys [used smov count life y] :as star}]
  (let [count (inc count)
        star  (assoc star :count count)]
    (if (= used 0)
      ;; 未使用：检查诞生
      (if (spawn? tick i star)
        (spawn tick i)
        star)
      ;; 使用中：状态机
      (let [star (case smov
                   0 (if (> count life) (assoc star :smov 1 :count 0) star)
                   1 (if (> count 16)
                       (assoc star :smov 2 :count 0 :sban 2)
                       (assoc star :sban (mod count 2)))
                   2 (if (> count 5) (assoc star :smov 3 :count 0) star)
                   3 (assoc star :smov (if (> count 7) 4 3)
                             :count (if (> count 7) 0 count)
                             :y (inc y))
                   4 (assoc star :y (+ y count))
                   star)]
        ;; 出画布 → 陨落回收（槽位再利用）
        (if (> (:y star) stage-h)
          (assoc star :used 0 :count 0)
          star)))))

(defn- on-tick
  "全角色批量处理：Count 恒 +1（原书：不论使用与否）。"
  [{:keys [stars tick] :or {stars (vec (repeat ch-max {:used 0 :count 0}))} :as s}]
  (assoc s
         :stars (mapv (fn [i st] (step-star tick i st)) (range ch-max) stars)
         :tick (inc (:tick s 0))))

;; ---- 名词派绘制 ----

(defn- placed-stars
  "Used=1 的星星 → 定位图序列（图样 0 = 闪烁灭相，跳过不画）。"
  [pat stars]
  (for [{:keys [used sban x y]} stars
        :when (= used 1)
        :let [{:keys [tiles]} (get sprites sban)
              t (first tiles)]
        :when (not= t 0)]
    [(img/image pat {:x (* (mod t 16) 16)
                          :y (* (quot t 16) 16)
                          :w 16 :h 16})
     x y]))

(defn- scene
  "组装当前画面：夜空底板与定位图序列合成清单。
   输入：w h 舞台尺寸（像素）；placed 定位图序列 [[img x y] …]（后者在上）。
   输出：画面清单。"
  [w h placed]
  (into (img/rect w h {:fill "#050510"})
        (map (fn [[img x y]] [:translate x y img]) placed)))

(defn- on-draw
  "夜空舞台上放所有可见的星星（双参形态——用素材）。"
  [{:keys [stars] :or {stars (vec (repeat ch-max {:used 0 :count 0}))}} assets]
  (scene stage-w stage-h "#000"
             (placed-stars (:pat assets) stars)))

(def example
  {:init      {:stars (vec (repeat ch-max {:used 0 :count 0})) :tick 0}
   :surface   [640 480 "#000" "#fff"]
   :tick-rate 20
   :assets    {:pat "assets/Pat_Sample.bmp"}
   :on-tick   on-tick
   :on-draw   on-draw})

(defn main []
  (bb/start! example))
