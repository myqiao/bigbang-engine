(ns bigbang.index
  "入口：目录页 + hash 路由（ARCHITECTURE.md 第 6 章）。
   index.html          → 例题目录（原生 DOM）
   index.html#ex01     → 启动例 1
   新例题上线时：require 进来，往 registry 里加一行。"
  (:require [engine.bigbang :as bb]
            [examples.ex01-icon :as ex01]))

(def registry
  {"ex01" {:title "例 1 · 弹跳图标" :example ex01/example}})

(defonce current-stop (atom nil))

(defn- app []
  (.getElementById js/document "app"))

(defn- clear-mount! []
  (when-let [stop @current-stop]
    (stop))
  (reset! current-stop nil)
  (set! (.-innerHTML (app)) ""))

(defn- start-example!
  [id]
  (when-let [{:keys [title example]} (get registry id)]
    (let [mount (app)]
      (set! (.-innerHTML mount) "")
      (.appendChild mount (doto (js/document.createElement "h2")
                            (-> (.-textContent) (set! title))))
      (-> (bb/start! example mount)
          (.then (fn [stop] (reset! current-stop stop)))))))

(defn- render-directory! []
  (let [ul (js/document.createElement "ul")]
    (doseq [[id {:keys [title]}] (sort registry)]
      (let [a (doto (js/document.createElement "a")
                (-> (.-href) (set! (str "#" id)))
                (-> (.-textContent) (set! title)))
            li (js/document.createElement "li")]
        (.appendChild li a)
        (.appendChild ul li)))
    (.appendChild (app) ul)))

(defn- route! []
  (let [h (.-hash js/location)
        h (if (> (count h) 1) (subs h 1) "")]
    (clear-mount!)
    (if-let [id (get registry h)]
      (start-example! h)
      (render-directory!))))

(defn ^:export main []
  (js/window.addEventListener "hashchange" #(route!))
  (route!))

;; 热重载后重新路由（shadow-cljs watch 下改例题保存即生效）
(defn ^:dev/after-load reload []
  (route!))
