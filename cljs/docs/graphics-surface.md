# 绘图画布使用指南（graphics.surface）

> 画布对象 = 浏览器 canvas 的封装：持有自己的位图元素、专属 ctx 和尺寸。
> 同一套绘制命令（ISurface 接口），三种实现各自落地——**换后端 = 换实现**。
> 本文讲解每个接口方法的用法与各实现的行为差异。

---

## 一、三种实现一览

| 实现 | 构造器 | 产物 | 典型用途 |
|---|---|---|---|
| **bitmap**（`surface/bitmap.cljs`） | `(bitmap w h)` | 位图（可见，需挂载） | 每帧渲染、游戏画面 |
| **svg**（`surface/svg.cljs`） | `(svg w h)` | `<svg>`（可挂载实时显示 / `svg-str` 导出） | 导出矢量图、调试快照 |
| **recorder**（`surface/recorder.cljs`） | `(recorder w h)` | 调用记录（命令向量） | 测试断言（零渲染） |

三者的绘制命令完全一致——**同一份命令喂给谁，就落到谁身上**。

## 二、快速上手（bitmap 三步）

```clojure
(require '[bigbang.graphics.surface :as surface]
         '[bigbang.graphics.surface.bitmap :refer [bitmap]]
         '[bigbang.graphics.interpreter :as interpreter])

;; 1. 创建（未挂载 = 暂时不可见）
(def c (bitmap 640 480))

;; 2. 挂载到页面（把画布元素塞进某个容器）
(surface/mount! c (js/document.getElementById "host"))

;; 3a. 直接用接口方法画
(surface/rect! c 0 0 640 480 {:fill "#101018"})
(surface/circle! c 320 240 60 {:fill "#f60"})

;; 3b. 或经解释器喂命令数据（推荐——可断言、可换后端）
(interpreter/render! c
  [[:rect 24 24 592 432 {:stroke "#4a9"}]
   [:text "HELLO" 320 330 {:fill "#ccc" :align "center"}]])
```

## 三、接口逐个讲解

### 生命周期：`mount!` / `unmount!`

```clojure
(surface/mount!  c parent-el)   ; 放进宿主（可见）
(surface/unmount! c)            ; 撤下（不可见，内容保留）
(surface/mount!  c other-el)    ; 再挂到别处——内容还在，直接继续画
```

| 实现 | mount! | unmount! |
|---|---|---|
| bitmap | appendChild 元素 | 元素从 DOM 移除（**位图保留**，重挂画面还在） |
| svg | 注入当前快照，**之后每条命令实时刷新宿主** | 清空宿主注入、解除绑定（buf 保留） |
| recorder | no-op | no-op |

要点：

- **换宿主重挂 = 自动移动**（appendChild 的 DOM 语义），不需要先 unmount
- unmount ≠ 销毁——对象和内容都活着，只是不可见
- svg 的 mount 是**注入快照 + 实时刷新**：mount 后每条命令宿主立即更新

### 查询：`element` / `size`

```clojure
(surface/element c)   ; 位图实现返回 canvas 元素；svg/recorder 返回 nil
(surface/size c)      ; [w h] 逻辑尺寸
```

`element` 的用途：手动挂到任意位置、把画布当图源盖章、`toDataURL` 导出像素。

### 状态作用域：`save!` / `restore!` / `translate!`

```clojure
(surface/save! c)
(surface/translate! c 100 50)     ; 之后所有绘制偏移 (100,50)
(surface/rect! c 0 0 32 32 {:fill "#f60"})   ; 实际画在 (100,50)
(surface/restore! c)              ; 回到原坐标系
```

成对使用（save! ↔ restore!）。svg 实现无状态栈：translate! 开 `<g transform>`、restore! 闭合。

### 内容：`clear!` / `rect!` / `circle!` / `text!` / `draw-image!`

```clojure
(surface/clear! c)                                ; 清空（画布原地变空白）
(surface/rect!   c x y w h {:fill "#f60"})        ; 填充矩形
(surface/rect!   c x y w h {:stroke "#4a9" :line-width 2})  ; 描边矩形
(surface/circle! c cx cy r {:fill "#e5484d"})
(surface/text!   c "HELLO" x y {:font "24px monospace" :fill "#fff"
                               :align "center" :baseline "middle"})
(surface/draw-image!  c img-el x y)                    ; 贴 HTMLImage
(surface/draw-image!  c another-canvas x y)            ; 盖章：把别的画布当图源
(surface/draw-image!  c img-el x y {:sx 16 :sy 0 :sw 16 :sh 16})              ; 源裁剪
(surface/draw-image!  c img-el x y {:sx 0 :sy 0 :sw 16 :sh 16 :dw 32 :dh 32}) ; 裁剪 + 拉伸
(surface/brush-copy!  c img-el x y {:sx 0 :sy 0 :sw 16 :sh 16} "#ff00ff")     ; 色键拷贝（品红透明）
```

`brush-copy!` 只有位图后端真正去色键（临时 canvas + 逐像素）；svg 无色键能力，
退化为普通贴图。

opts 约定：**不给 fill 就不填色**（svg 侧对齐该语义：`fill="none"`）；`align` ∈ `"left"|"center"|"right"`，`baseline` ∈ `"top"|"middle"|"hanging"` 等。

### 逃生口：`raw-ctx`

```clojure
(def ctx (surface/raw-ctx c))   ; 仅 bitmap 返回；svg/recorder 为 nil
(set! (.-globalCompositeOperation ctx) "xor")   ; 例 24 XOR
;; 逐像素：getImageData / putImageData …
```

命令表达不了的效果从这里下探到原生 API。用完自行恢复状态（save/restore 或手动还原属性）。

## 四、与解释器配合

画布对象实现了 ISurface，解释器（`bigbang.graphics.interpreter/render!`）就吃这一口：

```clojure
(interpreter/render! c 命令向量)     ; 命令逐条翻译为上面的接口调用
```

- 同一份命令喂给 bitmap → 像素；喂给 svg → 字符串；喂给 recorder → 记录（断言）
- 词汇规范 = 解释器 case 表（`bigbang.graphics.interpreter`）+ ARCHITECTURE §5.1 词汇规范表；名词组合层见 `bigbang.graphics.image`（书写默认）

## 五、常见配方

**离屏盖章**（贵而少变的底图）：

```clojure
;; map-cmds 是例题自己写的纯函数（不是库函数）：
;; "地图数据 tiles → 底图命令列表"——名字随意，职责就是这一层翻译
(defn map-cmds [tiles]
  (into [[:rect 0 0 640 480 {:fill "#2a5"}]]        ; 先铺背景
        (for [t tiles]                                  ; 每个 tile 产一条命令
          [:rect (:x t) (:y t) 32 32 {:fill "#b5651d"}])))

(def map-buf (bitmap 640 480))                ; 不挂载 = 离屏（看不见的内存画布）
(interpreter/render! map-buf (map-cmds tiles))       ; 烘焙：底图画一次，像素存进 map-buf

;; 每帧：把 map-buf 整块当图源盖到可见画布上，再画主角
(interpreter/render! view [[:draw-image map-buf 0 0]
                   [:draw-image hero (:x s) (:y s)]])
;; tiles 变了才重新烘焙；平时每帧只跑上面最后一个 render!
```

**双视图**（一块场景 + 一块小地图，各画各的）：

```clojure
(def main (bitmap 640 480)) (surface/mount! main main-host)
(def mini (bitmap 200 200)) (surface/mount! mini mini-host)
```

**导出 SVG**：

```clojure
(def s (svg 640 480))
(interpreter/render! s 命令向量)
(.download … (surface/svg-str s))             ; 或塞进页面展示
```

**测试断言**（零渲染）：

```clojure
(let [c (recorder 100 100)]
  (interpreter/render! c [[:rect 0 0 1 1 {:fill "#f60"}]])
  (is (= [[:rect 0 0 1 1 {:fill "#f60"}]] (recorder/calls c))))
```

**颜色常量**（`bigbang.graphics.color`，CSS 标准色名）：

```clojure
(require '[bigbang.graphics.color :as color])
(surface/rect! c 0 0 100 100 {:fill color/orange :stroke color/black})
```

提供 `black` `white` `gray` `silver` `red` `maroon` `yellow` `olive` `lime`
`green` `cyan` `teal` `blue` `navy` `magenta` `purple` `orange`。

## 六、注意事项

1. **svg 别放进帧循环**——每条命令刷新宿主 innerHTML（重解析）；高频渲染用 bitmap
2. **文本宽度是近似的**——svg 文本自适应宽度，bitmap 无测量接口；需要精确测宽自行用 raw-ctx 的 `measureText`
3. **单例假设**——引擎一页一个世界一块主画布；多画布都是例题自管理的 Surface 对象
4. **bitmap 的测试在浏览器**——node 跑不了 DOM；逻辑测试用 svg/recorder 覆盖，bitmap 由演示页人工验收
5. **位图专属能力**——`raw-ctx`（XOR、逐像素）与 `composite!` 的 xor 等非 CSS 混合模式仅 bitmap 可用；svg 的 `composite!` 只映射 multiply/lighter（其余开无 style 的 `<g>` 保证标签配对），`fade!` 是 no-op
