# AGENTS.md

给在本仓库工作的 AI agent 的说明。面向使用者的文档见 README 与 `docs/`。

## 项目是什么

- ClojureScript 实现的 big-bang 引擎 + 独立绘图库，是《Delphi 经典游戏程序设计 40 例》的教学复刻。
- 教学项目：文档、注释、示例都是产品的一部分，代码改动必须同步文档。
- 设计权威：`docs/ARCHITECTURE.md`；注释与改动规范：`docs/CONVENTIONS.md`。

## 常用命令

| 命令 | 作用 |
|---|---|
| `npx shadow-cljs watch app` | 开发：增量编译 + 热重载 + 8080 静态服务 |
| `npx shadow-cljs compile app` | 一次性编译 dev 产物 |
| `npx shadow-cljs release app` | release 构建 |
| `npx shadow-cljs compile test` | 编译并运行全部 node 测试 |
| `node target/node-tests.js` | 重跑已编译的测试 |

- 代码改动后必须跑测试：`npx shadow-cljs compile test` 和 `node target/node-tests.js`。
- bitmap 依赖浏览器 DOM，node 测不到，需在浏览器手工验收。
- 可选静态检查：`clojure-lsp diagnostics --project-root <repo> --filenames <files> --raw`；
  本地旧版 clojure-lsp 只认 `.clj-kondo/config.edn`。

## 架构地图

- `src/bigbang/core.cljs`：事件队列 + 固定步长循环 + `start!` 契约；`on-draw` 是唯一绘制路径。
- `src/bigbang/input.cljs`：DOM 事件翻译成数据事件并入队。
- `src/bigbang/graphics/surface.cljs`：`ISurface` 协议；`surface/bitmap`、`surface/svg`、`surface/recorder` 三种实现。
- `src/bigbang/graphics/interpreter.cljs`：命令清单 → ISurface 调用，全项目唯一落笔点。
- `src/bigbang/graphics/image.cljs`：名词组合层，产 IR 片段。
- `src/examples/`：例题；`public/`：页面与素材；`docs/`：架构、画布指南、规范。

## 不变量（改动前先读）

- 绘制只经 `:on-draw` 产命令清单 → `interpreter/render!`，不要在 handler 里直接画。
- 命令词汇的权威是解释器的 `case` 表；新增命令要同时更新词汇表、文档与测试。
- 三种后端语义必须对齐：`fill`、`stroke-width`、文本默认色、方法返回值、save/restore 配对。
- `raw-ctx`、`xor` 等仅位图可用；svg 是矢量投影，不是帧渲染后端。
- 状态不可变；`:on-tick` / `:on-key` / `:on-mouse` / `:on-draw` 均为纯函数，保证 node 可测。
- 练习模块（源码与测试）只用 image 名词层：`rect`/`circle`/`image`/`empty-scene`/`underlay-xy`/`overlay` 等；
  不得手写 `[:translate …]` 这类动词命令，测试期望值也由名词函数构造。

## 注释与文档

- 遵循 `docs/CONVENTIONS.md`：引擎库 docstring 详细；练习模块 docstring 最多 1–2 句。
- 函数体不写解释"做什么"的注释，应提取有名字的函数；解释"为什么"的注释保留。
- 改契约、返回值或删除模块时，同一提交更新 README、ARCHITECTURE、CONVENTIONS 与测试。

## 工作流

- 不自动 `git commit` / `git push`，除非用户明确要求。
- 提交前确认：测试全绿；`git status` 无构建产物（`.lsp/`、`.shadow-cljs/`、`public/js/`、`.screenshots/`）。
- 删除或重命名后全局搜索旧名字：定义、调用、测试名、文档、构建配置。
