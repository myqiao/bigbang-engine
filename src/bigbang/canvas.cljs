(ns bigbang.canvas
  "L1 画布对象层：Surface 的构造与挂载访问（ARCHITECTURE.md 第 4 章）。
   Surface = canvas 元素 + 它的 ctx + 尺寸 的打包值——\"板与笔焊死\"的平台
   绑定被打包成可持有的值。主画布与离屏同型，区别只在挂载与否。
   本模块只负责画布对象本身（构造/挂载），无状态：
   - 目标生命周期（当前指针/切换/清屏）在 bigbang.target；
   - 绘制助手在 bigbang.draw。")

;; 一块可绘制区域：canvas 元素 + 它的 ctx + 尺寸。主画布与离屏同型。
(deftype Surface [element ctx w h])

(defn surface!
  "创建 canvas 元素并包成 Surface。不挂载——挂载由调用方拿 element 做。"
  [w h]
  (let [cnv (js/document.createElement "canvas")]
    (set! (.-width cnv) w)
    (set! (.-height cnv) h)
    (Surface. cnv (.getContext cnv "2d") w h)))

(def offscreen
  "创建离屏 Surface——语义别名：例题代码里读起来是\"临时画布\"。"
  surface!)

(defn element
  "Surface 背后的 canvas 元素（主画布由引擎挂载；离屏想可见也可手动挂载）。"
  [s]
  (.-element ^Surface s))

(defn ctx-of
  "Surface 的原始 ctx（current-ctx 逃生口与解释器内部使用）。"
  [s]
  (.-ctx ^Surface s))

(defn size-of
  "Surface 的尺寸 [w h]（clear/fade 需要）。"
  [s]
  [(.-w ^Surface s) (.-h ^Surface s)])
