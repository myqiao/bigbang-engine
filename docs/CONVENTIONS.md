# 代码与注释规范

本文件记录评审与修改中反复踩到的坑，作为后续改动的检查清单。

## 1. 文档注释（docstring）

- 每个函数/常量都要说明"它是干什么的"；公开定义缺 docstring 视为缺陷。
- 先写返回什么/职责，再写"为什么这么算"；只写算法原因会让读者误以为函数在做那件事。
  （踩坑：`map1-cell` 的 docstring 只写"按屏幕一行一行排列"，被读成排版函数，
  实际返回图样编号。）
- 用完整、平实的词语，不写黑话或缩写（例："逐项提取"不写"1:1 提取"）；参数名也要能自解释。
- 引擎库（`src/bigbang/`）保持详细：讲清契约、语义差异与边界，篇幅不设上限。
- 练习模块（`src/examples/`）最多 1–2 句；两句话说不明白，说明职责太重，应拆分或改名。
- 注释随代码同步：改返回类型、删模块、换命名时，同一提交内更新文档与 docstring。
  （踩坑：`start!` 返回 `Promise<stop-fn>` 但注释写 `stop-fn`；测试注释还在提已删的 `:renderer`。）

## 2. 函数体内的注释

- 不写解释"这段代码在做什么"的注释——它通常说明命名或结构不足，应提取成有名字的函数/绑定。
  （踩坑：`example` 配置 map 里逐字段注释"画布尺寸与背景颜色"之类，已删除。）
- 解释"为什么这么写"的注释保留：平台限制、必须配对的调用、历史原因、逃生口。
  例：`raw-ctx` 的用途、`restore!` 与 `<g>` 的配对、fade 为何不适用。
- 练习模块严格执行；引擎库允许必要的详细说明。
- 只在一个函数里使用的简单计算，放在调用处用有名字的局部绑定（如 `center-x`），不为它建全局函数；
  表达领域概念、需要 docstring 或单独测试的辅助函数，仍保留 `defn-`。

## 3. 命名（踩坑清单）

- 名字要表达角色，不用泛名占位：图样就是 `tile`，不要退化成 `image`；
  格子的取值函数不要叫 `cell`。
- 绑定函数值用"能当调用读"的名字：`tile-number-at` 优于 `cell`——名词性绑定
  读起来像普通值，调用处 `(cell x y)` 会让人愣一下。
- 辅助函数不要占用最自然的局部名：`(defn- tile …)` 会逼得 `on-draw` 只能用
  `image` 这类泛名；函数改叫 `get-tile`（或 `tile-image`），把 `tile` 留给局部绑定。
- 同一语义链上的名字保持一致：`map1-tile-number-at` / `map2-tile-number-at` /
  局部 `tile-number-at`，读者不用来回换算。
- 不用与同文件定义同名的局部绑定，即使 Clojure 允许遮蔽；linter 也会提示。

## 4. 练习模块的图形书写纪律

- 源码与测试一律名词派：只用 `bigbang.graphics.image` 的图值与组合函数
  （`rect`/`circle`/`image`/`text`/`empty-scene`/`overlay`/`overlay-xy`/
  `underlay`/`underlay-xy`/`composite`/`copy-rect`/`brush-copy`）。
- 不手写动词命令向量（如 `[:translate …]`、`[:rect …]`）；测试的期望值也用
  image 函数构造，不复制命令字面量。
- 定位只用 2htdp 同名组合（`underlay-xy` 等），不在库里另造 `place` 或批量封装；
  坐标由例题逐项给出，等真实需求出现再抽公共函数。
- 动词直写只属于引擎内部或明确的逃生口；练习模块没有逃生口。

## 5. 改动连带清理（踩坑清单）

删模块/页面：

- 同步 `shadow-cljs.edn` 的 module、页面 HTML、`public/js/` 构建产物、
  README/ARCHITECTURE 的目录树与链接、测试引用。

文档示例：

- require 的 namespace、alias、函数名必须与代码一致，示例要能直接跑。
  （踩坑：`graphics-surface.md` 曾 require 不存在的 `bigbang.graphics.command`，
  alias 叫 canvas 却调 `surface/mount!`。）

契约与语义：

- 公共 API 行为变了，文档先改：返回值、参数形态、默认值。
- bitmap/svg/recorder 三后端对同一命令的语义必须对齐（fill、stroke-width、
  文本默认色、返回值、restore 配对）；无法对齐的能力明确标注"仅位图"。

仓库卫生：

- 不入库：`.lsp/`、`.shadow-cljs/`、`public/js/`、`.screenshots/`、`node_modules/`。
- 保留共享配置：`.clj-kondo/config.edn`（团队一致的 lint 规则），只忽略其缓存。
- 删除/重命名后全局搜索旧名字：定义、调用、测试名、文档、构建配置。

分支与提交：

- 推送前确认目标分支没有独有提交；与主线无差异的分支及时删除。
