# bigbang-engine

《Delphi 经典游戏程序设计 40 例》教学复刻仓库，四个独立子项目并列：

| 目录 | 技术栈 | 内容 |
|---|---|---|
| `cljs/` | ClojureScript + shadow-cljs | 浏览器版：big-bang 引擎 + 独立绘图库（命令清单 → 解释器） |
| `clojure/` | Clojure + Swing（deps.edn） | 桌面版：config + update/render 纯函数循环引擎，逐例直译 |
| `kotlin/` | Kotlin + Swing（Gradle） | 桌面版：`FormConfig` 三要素循环引擎，逐例直译 |
| `gleam/` | Gleam 1.19 + Node 静态服务（编译到 JavaScript） | 浏览器版：`Form` 配置 + `launch` 循环引擎，一帧是一份有序的画面清单（例 1–4） |

- 原书材料（教材 PDF、原书 Delphi 源码与图片）在根目录 `assets/`，只读参考，勿改，不入库（各子项目运行所需图片已拷入各自的资源目录）。
- 子项目各自独立构建，构建在对应目录内执行，命令见各自的 README 与 AGENTS.md。
