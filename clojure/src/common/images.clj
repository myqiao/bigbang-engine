(ns common.images
  "图片装载与拉伸。"
  (:require [clojure.java.io :as io])
  (:import [java.awt Image]
           [javax.imageio ImageIO]))

(defn load-image
  "从 classpath 读取图片（资源在 resources/exNN/ 下）。接受带或不带前导斜杠的路径。"
  [path]
  (let [path' (if (.startsWith path "/") (subs path 1) path)]
    (or (ImageIO/read (io/resource path'))
        (throw (ex-info (str "资源缺失：" path) {:path path})))))

(defn scale-to
  "拉伸图像到指定尺寸。背景这类静态层宜启动时拉伸一次缓存，避免每帧缩放。"
  [^Image img w h]
  (.getScaledInstance img w h Image/SCALE_SMOOTH))
