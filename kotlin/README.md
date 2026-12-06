# bigbang_engine

用 Kotlin/Swing 复刻《Delphi 经典游戏程序设计 40 例》的全部 40 道例题，每例一个直译版程序。

## 背景

- `../assets/`（仓库根目录）存放原书素材（只读参考，勿改）：
  - 教材 PDF 全本
  - 原书 Delphi 源码（`assets/源码/Project/`，Prei_NN.dpr + REI_NN.pas/dfm）
  - 原书图片与运行时素材
- `src/main/kotlin/examples/ExNN.kt` 对应第 N 例
- `src/main/kotlin/common/` 相当于 Delphi VCL 基础件：`FormConfig`（配置：标题/背景/interval/init/update/render，可选 onKey）、`launch`（窗体 + 循环引擎）、`loadImage`，40 例共用
- 图片等资源放 `src/main/resources/exNN/`，走 classpath 加载

## 运行

需要 JDK 27 与 Gradle 9.x（Kotlin Gradle 插件 2.5.0，首次构建联网下载，之后离线可用）。

启动任务从 `src/main/kotlin/examples` 下的例题文件自动生成，新建 ExNN.kt 即得同名命令：

```powershell
gradle ex01   # 例 1：图标弹跳
gradle ex02   # 例 2（做了之后）
```

## 直译原则

忠实优先于工程美感。Delphi 原型到 Swing 的固定映射：

| Delphi | Kotlin/Swing |
|---|---|
| 全局变量 | `FormConfig.init`（不可变状态 S） |
| TTimer.Interval | `FormConfig.interval` |
| 按键事件 | `FormConfig.onKey`（(S, String) → S，键名同 KeyEvent.getKeyText） |
| Timer1Timer | `FormConfig.update`（纯函数 S → S） |
| OnPaint / TPaintBox | `FormConfig.render`（纯函数 (Graphics2D, S) → Unit） |
| TImage 拉伸（Stretch=True） | `g.drawImage(img, x, y, w, h, null)` |
| 客户区/窗体色 | `Background(width, height, color)`（挂在 FormConfig.background） |

一道例题 = 一份 FormConfig + `launch(config)`，例题代码里只剩 `update`/`render` 两个纯函数。

每例保持与原书源码逐行对应，元件名沿用原书（image1/image2），中文注释标注对应关系。

## 进度

| 例 | 01 | 02 | 03 | 04 | 05 | 06 | 07 | 08 | 09 | 10 |
|---|---|---|---|---|---|---|---|---|---|---|
| 状态 | ✅ | ✅ | ✅ | ✅ | ✅ | ✅ | ✅ | | | | |

| 例 | 11 | 12 | 13 | 14 | 15 | 16 | 17 | 18 | 19 | 20 |
|---|---|---|---|---|---|---|---|---|---|---|
| 状态 | | | | | | | | | | |

| 例 | 21 | 22 | 23 | 24 | 25 | 26 | 27 | 28 | 29 | 30 |
|---|---|---|---|---|---|---|---|---|---|---|
| 状态 | | | | | | | | | | |

| 例 | 31 | 32 | 33 | 34 | 35 | 36 | 37 | 38 | 39 | 40 |
|---|---|---|---|---|---|---|---|---|---|---|
| 状态 | | | | | | | | | | |

## License

见 [LICENSE](LICENSE)。
