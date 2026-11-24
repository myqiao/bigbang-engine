# 交接说明（新对话从这里开始）

## 项目

- 路径：`e:\Coding\bigbang_engine`
- 内容：ClojureScript 版 big-bang 引擎 + 独立绘图库 + 练习例题；教学项目，文档/注释是产品的一部分。
- 分支：`main`，最近提交：命名整理 + 规范补充（见 `git log -1`）。
- 工作区干净，本轮改动已提交。

## 最近验证

```bash
npx shadow-cljs compile test   # 68 files, 0 warnings
node target/node-tests.js      # 77 tests / 138 assertions, 0 failures
```

本轮**没有**跑 clojure-lsp diagnostics；编译 0 warning，改动涉及 image/examples/tests/docs。

## 本轮改动（已提交）

1. **练习 2 整理**：删除全局 `bg`，改为 `on-draw` 内局部 `background`；去掉缩写
   `pat → tile-sheet`、`p → tile-number`、`m-key → map-key`、`s/k → state/key`；
   素材键改为 `:tile-sheet`。
2. **练习只用名词派**：源码与测试都不再手写 `[:translate …]` 等动词命令；
   测试期望值改用 `img/rect`/`img/image`/`img/empty-scene`/`img/overlay`/
   `img/underlay-xy` 构造。
3. **API 收敛到 2htdp**：删除 `image/place`、`image/place-all`；定位只用
   `underlay-xy`/`overlay` 等，例 2 的 `on-draw` 用 `underlay-xy` 折叠。
4. **例 2 命名与注释整理**：
   - `tile` → `get-tile`，局部绑定 `image` → `tile`；
   - `map1-cell`/`map2-cell` → `map1-tile-number-at`/`map2-tile-number-at`，
     局部 `cell` → `tile-number-at`；
   - 两个取值函数的 docstring 先写"返回图样编号"，再写下标来历。
5. **文档**：README、ARCHITECTURE、AGENTS、CONVENTIONS 去掉 `place`；
   ARCHITECTURE 新增 ADR #27；CONVENTIONS 新增「3. 命名（踩坑清单）」，
   并在 docstring 一节补充「先写返回什么，再写为什么」。
6. **测试**：`image_test` 删除 `place` 测试，`empty-scene` 尺寸断言并入原测试；
   测试数 78 → 77。

## 关键决策（不要无意推翻）

- 绘图 API 对照 2htdp：定位只用 `underlay-xy`（以及 `overlay`/`overlay-xy`/
  `underlay`），**不自造 `place`/批量封装**；坐标由例题逐项给出。
- 练习模块（源码 + 测试）**禁止动词派**，只用 `bigbang.graphics.image` 名词层。
- 颜色常量属于库：`bigbang.graphics.color`（`black`/`white`/`teal`/`orange` 等
  CSS 标准色名，值为 `#rrggbb`），例题不定义本地颜色。
- 注释规则：引擎库保持详细；练习模块 docstring 1–2 句；函数体内不写「做什么」，
  解释「为什么」的注释保留；不用缩写/黑话。详见 `docs/CONVENTIONS.md`。
- 新对话请先读 `AGENTS.md` 与 `docs/CONVENTIONS.md`。

## 待办 / 风险

1. **浏览器验收例 2**：999 个图样用 `underlay-xy` 折叠会形成约千层嵌套命令树。
   单元测试只组装数据、不渲染；需在浏览器跑一次例 2，确认不爆栈、帧率可接受。
   若爆栈，再讨论：优化解释器为迭代展开，或重新评估批量 API（当前决策是不要）。
2. **视觉差异**：例 1 面板内部现在用标准 `black`（`#000000`），与背景同色，
   仅靠 `teal` 边框区分；若想保留深浅层次，可在颜色库加标准深色（如
   `darkslategray`），不要退回本地自定义色。
3. **远程**：`origin` = `https://github.com/myqiao/bigbang-engine.git`；仓库已改名。
   推送时若系统代理不生效，git 不读 Windows 系统代理，需显式 `-c http.proxy=...`。

## 常用命令

```bash
npx shadow-cljs watch app
npx shadow-cljs compile test
node target/node-tests.js
npx shadow-cljs release app
```

练习页面在 `public/` 下；独立演示页 `graphics.html` 与 `demo.cljs` 已删除。
