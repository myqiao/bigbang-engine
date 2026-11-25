# 交接说明（新对话从这里开始）

## 项目

- 路径：`e:\Coding\bigbang_engine`
- 内容：ClojureScript 版 big-bang 引擎 + 独立绘图库 + 练习例题；教学项目，文档/注释是产品的一部分。
- 分支：`main`，最近提交见 `git log -1`。
- 2026-11-25 的工作区改动已全部提交（例 2/3 命名统一、例 3 渲染拆分、删除例 4-8 源码）。

## 最近验证

```bash
npx shadow-cljs compile test   # 70 files, 0 warnings
node target/node-tests.js      # 91 tests / 167 assertions, 0 failures
```

浏览器验收（2026-11-25）：`ex02.html` 两张地图切换正常；`ex03.html` 背景图样
与 `1`/`2` 两种视图正常，控制台无报错。

## 最近改动（2026-11-25，均已提交）

1. **例 2/例 3 命名统一**：常量大写（`PTMAP1/2`、`TILE-SIZE`、`TILES-PER-ROW`、
   `YOKO`、`TATE`、`STAGE-WIDTH/HEIGHT`、`TRANSPARENT-COLOR`），换算函数
   箭头式（`tile-number->rect`、`pos->stage-rect`、`tile-number->tile`、
   `map1-pos->tile-number`）；例 2 修 `tile-number->x/y` 拼写。
2. **例 3 渲染拆分**：`on-draw` 拆 `render-background`/`render-sprites`，
   `cond` 分视图；修复非法绑定 `:as {:view :sprites}`（改回 `:or` 缺省）。
3. 删除例 4-8 源码（上轮提交的文件有问题且未接入构建，待按书重做）。
4. 测试同步更新（91 tests / 167 assertions 全绿）。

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

1. **引擎级优化（已记录、暂不实施）**：静态世界每帧仍清屏 + 重放命令树。
   可在帧循环用 `identical?` 比较 state，未变则跳过清屏与 `render!`；详见
   `docs/ARCHITECTURE.md` §11。注意它不解决页面载入延迟（dev 包解析 + 首帧）。
   例 3 载入到出图的一点点延迟主要来自 dev 版 `bigbang-engine.js`（约 1.9 MB）
   与首帧一次性渲染，release 构建可显著缩短。
2. **例 3 的截图/视觉**：功能已验收；若要做成与原书一致的演示，可再调色或
   补按钮（当前用键盘 1/2）。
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
