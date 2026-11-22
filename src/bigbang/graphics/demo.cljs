(ns bigbang.graphics.demo
  "绘图库独立演示（与游戏引擎无关）：
   两块位图画布挂载到页面、各画各的；SVG 画布把产物打印成字符串。
   命令是数据——同一份命令喂给不同画布实现，产出不同后端。"
  (:require [bigbang.graphics.interpreter :as interpreter]
            [bigbang.graphics.surface :as surface]
            [bigbang.graphics.surface.bitmap :refer [bitmap]]
            [bigbang.graphics.surface.svg :refer [svg svg-str]]
            [bigbang.graphics.command :as cmd]))

(def scene-cmds
  "640×480 主场景：边框 + 圆 + 一行字"
  [(cmd/rect 0 0 640 480 {:fill "#101018"})
   (cmd/rect 24 24 592 432 {:fill "#101018" :stroke "#4a9" :line-width 2})
   (cmd/circle 320 240 60 {:fill "#f60"})
   (cmd/text "graphics lib · 独立于引擎" 320 330 {:fill "#ccc" :align "center"})])

(def panel-cmds
  "320×240 小画布：方块上叠圆、圆上叠字（列表顺序 = 层级）"
  [(cmd/rect 0 0 320 240 {:fill "#1f6feb"})
   (cmd/circle 160 120 60 {:fill "#e5484d"})
   (cmd/text "HELLO" 160 120 {:fill "white" :align "center" :baseline "middle"})])

(defn ^:export main []
  ;; 画布 A：主场景
  (when-let [host-a (.getElementById js/document "demo-a")]
    (doto (bitmap 640 480)
      (surface/mount! host-a)
      (interpreter/render! scene-cmds)))
  ;; 画布 B：面板（同一套命令语言，独立实例）
  (when-let [host-b (.getElementById js/document "demo-b")]
    (doto (bitmap 320 240)
      (surface/mount! host-b)
      (interpreter/render! panel-cmds)))
  ;; SVG：同一份 panel 命令喂给 SVG 实现 → 挂载实时显示 + 字符串产物
  (when-let [host (.getElementById js/document "demo-svg")]
    (doto (svg 320 240)
      (surface/mount! host)
      (interpreter/render! panel-cmds))
    (when-let [pre (.getElementById js/document "demo-svg-src")]
      (set! (.-textContent pre) (svg-str svg)))))
