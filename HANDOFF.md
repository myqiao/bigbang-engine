# 交接文档

最后更新：2026-12-06

## 1. 项目概览

用四种语言复刻《Delphi 经典游戏程序设计 40 例》。原书材料在根目录 `assets/`（PDF、Delphi 源码、图片），**只读**，不入库。四个子项目彼此独立构建，互不依赖。

| 目录 | 技术栈 | 已完成例题 | 运行方式 |
|---|---|---|---|
| `kotlin/` | Kotlin + Swing + Gradle | 例 1–4 | `cd kotlin` 后 `gradle exNN`（或 `.\gradlew.bat exNN`） |
| `gleam/` | Gleam 1.19 编译到 JavaScript，Node 静态服务 | 例 1–4 | 见 `gleam/index.html` 与 `serve.mjs`，地址形如 `index.html?ex=ex04` |
| `cljs/` | ClojureScript + shadow-cljs | 例 1–4 | 见 `cljs/README.md` |
| `clojure/` | Clojure + Swing（deps.edn） | 例 1–3 | 见 `clojure/deps.edn` |

根 [README.md](../README.md) 有四项目的技术栈对照表。

## 2. 本机工具链

- JDK 27：`D:\local\java_platform\java\jdk27`
- Gradle 9.9.3，Kotlin Gradle 插件 2.5.0
- 项目内 `kotlin/gradle.properties` 已设置 `-Xmx2g` 与配置缓存
- 仓库带 Gradle Wrapper（`gradlew` / `gradlew.bat`），锁定 9.9.3

## 3. Git 状态

- 分支 `main`
- 最近提交：

```
4727f9c kotlin 例 4：世界地图边界判定改用 !in 区间写法
c4d1898 kotlin: 完成例 4 四向卷动，按键回调改传 KeyEvent
6ec19bf gleam: 新增 Gleam 浏览器版引擎与例 1-4
d53f7db kotlin 例 1-3：注释按规范整理，例 3 图像变量改按用途命名
```

- `d53f7db` 已推送；其后三次提交尚在本地，未推送（以 `git status -sb` 为准）
- 工作区提交时是干净的

## 4. Kotlin 架构

### 引擎

[kotlin/src/main/kotlin/common/Form.kt](kotlin/src/main/kotlin/common/Form.kt)

- `FormConfig<S>`：`title`、`background`（宽、高、颜色）、`interval`、`init`、`update: (S) -> S`、`render: (Graphics2D, S) -> Unit`、`onKey: ((S, KeyEvent) -> S)?`
- `launch(config)`：在事件分发线程建窗，Swing Timer 每 `interval` 毫秒执行 `state = update(state)` 并请求重绘
- 按键回调直接拿到 `KeyEvent`，用 `KeyEvent.VK_*` 判断；不要用 `getKeyText` 得到的本地化键名

### 图形库

[kotlin/src/main/kotlin/common/Images.kt](kotlin/src/main/kotlin/common/Images.kt)

| 函数 | 作用 |
|---|---|
| `loadImage(path)` | 从 classpath 读图，返回 `BufferedImage` |
| `scaleTo(img, w, h)` | 平滑拉伸 |
| `Graphics2D.drawImage(img, dest, source)` | 用矩形传参的贴图 |
| `BufferedImage.copy()` | 复制为同尺寸新图（不带透明） |
| `BufferedImage.toMask(keyColor)` | 色键像素涂黑、其余涂白，生成内容掩码 |
| `Graphics2D.brushCopy(dest, img, source, from, to)` | 色键像素换成填充色后贴图；另有四参数简写 |
| `BufferedImage.copyRect(area, src, source, op)` | 逐像素经 `op` 合成，尺寸不同按最近邻映射 |

注意：色键比较一律用 `color.rgb and 0xFFFFFF`（`Color.rgb` 带 alpha 高位）。

### 例题约定

- 一例一文件 `src/main/kotlin/examples/ExNN.kt`，`build.gradle.kts` 自动生成 `exNN` 启动任务
- 资源放 `src/main/resources/exNN/`
- 状态是不可变 data class，`update` 纯函数，`render` 只画
- 完成一例在 `kotlin/README.md` 进度表打勾

## 5. 例 4 现状与未决问题

[Ex04.kt](kotlin/src/main/kotlin/examples/Ex04.kt) 已完成并验证：

- 世界 256×256 格，按源码公式生成图样编号，坐标用 `and 0xFF` 环绕
- 缓冲区 39×29 图样（624×464），视口 37×27（592×432）
- 初始 `mapX=109`、`mapY=114`，偏移 16 像素
- `update` 拆成 `updateOffset`（挪偏移）与 `updatePos`（换格、偏移归位、切换方向）；`update` 只做调度
- 方向切换只在格边界生效，`dir`/`nextDir` 两字段实现排队
- `render` 用 `bufferMapX`/`bufferMapY` 记录缓冲区对应的窗口，换格才重铺

**为什么缓存变量不放进状态**：`render` 返回 `Unit`，无法在绘制完成后清位。放进状态只能靠 `update` 清位，会与 Swing 的重绘合并/延迟产生竞态，出现漏铺或每帧重铺。

**滚动闪烁（未定论，已有结论性判断）**：

- 停住不闪 → 不是清屏/双缓冲问题
- `SCROLL_STEP` 从 2 改成 1 后闪得更明显 → 不是换格重铺问题
- 判断为高频点阵纹理（图样 15 等）的时间混叠，叠加 50 帧/秒（20ms）与显示器 60Hz 不同步
- 原书参数为 `SCROLL_STEP = 2`、`interval = 20`；当前代码里 `SCROLL_STEP` 是 1，尚未决定是否改回 2
- 可选实验：`interval = 16` 对齐刷新率；或让 `getTileNo` 恒返回纯色图样，确认是否纹理导致

**待处理小项**：

- `getTileNo` 里 `x` 已改为 `!in` 区间写法，`y` 仍是 `y < 5 || y > 250`，两侧尚未统一

## 6. 待办清单

- [ ] 决定 `SCROLL_STEP` 用 1 还是 2（原书为 2），必要时再做一次闪烁对比
- [ ] 统一 `getTileNo` 中 `y` 的 `!in` 写法
- [ ] `clojure/` 补例 4
- [ ] `cljs/`、`clojure/`、`gleam/` 补齐各自的 README（目前只有 `cljs/README.md`）
- [ ] 视需要推送本地三次提交
- [ ] 可选：Kotlin 换格时改回“平移缓冲区 + 补一行/列”（原书做法），降低单帧峰值

## 7. 工作纪律（Kotlin 项目）

详见 [kotlin/AGENTS.md](kotlin/AGENTS.md)：

- 不自动 commit / push，明确收到指令才做；提交前 `git status` 确认无构建产物
- 代码改动后必须 `gradle compileKotlin` 验证
- `assets/` 只读，不改、不删、不重命名
- 注释写结论，不写机制复述与设计理由；一行一件事，句末不加句号
- 反过度抽象：重复的例题代码好过提前造框架；`common/` 在两个以上例题出现重复后才扩充

## 8. 验证方法

- 编译：`gradle compileKotlin --offline --console=plain`
- GUI 验证：后台运行 `gradle exNN`，等窗口出现后截图对比按键前后的帧差异（可用 PowerShell 的 `PrintWindow`），注意强杀窗口进程会让 Gradle 任务报 `exit -1`，属预期
- 后台构建失败提示只反映“窗口被关掉”，不代表编译错误
