(ns bigbang.target
  "L1 目标生命周期层：管理\"当前画到哪\"（ARCHITECTURE.md 第 4 章）。
   - *surface* 当前指针：引擎每帧绑定为主画布；
   - draw-to!：作用域切换到离屏（binding 自动恢复、异常安全）；
   - current-ctx：逃生口（XOR/逐像素直接摸原生 ctx）；
   - clear/fade：目标级操作（引擎每帧按 :clear-mode 调用）。
   Surface 的构造与挂载在 bigbang.canvas，绘制助手在 bigbang.draw。"
  (:require [bigbang.canvas :as canvas]))

(def ^:dynamic *surface*
  "当前绘制目标（bigbang.canvas/Surface）。引擎每帧绑定为当前例题的主画布；
   离屏绘制经 draw-to! 作用域切换。")

(defn draw-to!
  "作用域内把绘制目标切到 surface：binding 自动恢复、异常安全。
   f 内部通常调绘制助手把命令画到该目标。"
  [surface f]
  (binding [*surface* surface] (f)))

(defn current-ctx
  "逃生口：拿到当前目标的原始 ctx。XOR（例 24）、逐像素（例 39/40）
   这类绘制模式表达不了的效果直接 interop；用后 :to-draw 返回 nil
   （告知引擎本帧已自绘）。例题慎用。"
  []
  (canvas/ctx-of *surface*))

(defn clear
  "清屏当前目标：恢复干净底板（露出 canvas 的 CSS 背景）。"
  []
  (let [[w h] (canvas/size-of *surface*)]
    (.clearRect (canvas/ctx-of *surface*) 0 0 w h)))

(defn fade
  "fade 清屏当前目标：半透明覆盖产生残影/拖尾（:clear-mode :fade）。"
  [alpha]
  (let [ctx   (canvas/ctx-of *surface*)
        [w h] (canvas/size-of *surface*)]
    (set! (.-fillStyle ctx) (str "rgba(0,0,0," alpha ")"))
    (.fillRect ctx 0 0 w h)))
