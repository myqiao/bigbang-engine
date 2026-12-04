# AGENTS.md — 给在本仓库工作的 AI 代理

## 项目性质

教学项目：用 Kotlin/Swing 逐例直译《Delphi 经典游戏程序设计 40 例》（PDF 在仓库根目录 `../assets/`）。
**忠实直译优于抽象设计**——不做框架、不做共享基类、不引第三方依赖，三个例题各写各的重复代码也好过提前抽象。

## 工作纪律

- 不自动 commit / push，明确收到指令才做；提交前 `git status` 确认无构建产物混入
- 代码改动后必须 `gradle compileKotlin`（或 `gradle run`）验证通过
- `../assets/`（仓库根目录，不入库）只读：原书 PDF、Delphi 源码、图片，不改不删不重命名
- 不主动创建文档（.md），除非明确要求

## 每例的固定写法

1. 一例一文件：`src/main/kotlin/examples/ExNN.kt`（package examples，`fun main` 里一份 FormConfig（update/render 挂在配置上）+ `launch(config)`）；build.gradle.kts 会自动为每个 ExNN.kt 生成 `gradle exNN` 启动任务，无需改构建脚本
2. 图片资源放 `src/main/resources/exNN/`，从 `../assets/`（原书图片或 PDF 截图）拷入，classpath 加载
3. Delphi→Swing 映射：全局变量→FormConfig.init（不可变状态）、Timer1Timer→update（S→S）、OnPaint→render（(Graphics2D,S)→Unit）、TTimer.Interval→interval、TImage 拉伸→g.drawImage(img,x,y,w,h,null)、客户区与窗体色→FormConfig.background（Background(width,height,color)）
4. 图像变量按用途命名（bgImage/icon）；注释用中文、只说干什么，不提原书/DFM/Delphi 对应关系
5. 窗体尺寸一律按客户区处理（FormConfig.background 的宽高）
6. **common/ 的定位**：相当于 VCL 基础件与游戏循环引擎；机械小工具可直接进 common；但**成套的抽象**（共享基类、框架式封装）必须等两个以上例题都出现重复才做——反复出现的重复好过提前抽象
7. 新例完成后在 README 进度表对应格填 ✅

## 风格纪律

- **函数式优先**：状态统一命名为 `State`（不可变 data class 纯数据，位置与方向字段命名 dx/dy），不造 Bounce 之类的例题专名；例题里的纯函数命名与 FormConfig 字段一致——`update(state): state`（碰壁、碰撞等规则都在这里，可独立测试）与 `render(g, state)`；引擎只做 `state = update(state)` + repaint
- 可变 `var` 收敛到最少（通常只剩 EDT 上的 `var state`，单线程读写无竞争）
- **无多余包装**：画板闭包直接读状态（PaintBox 已并入 launch），不为单例造抽象；common/ 在两个以上例题出现重复后才扩充
- 魔数提为 `const val`，逐个 `//` 注释说明用途；顶层值（图片等）也用 `//` 注释
- 长表达式用块语法提取局部命名：`val v = run { val x = ...; val y = ...; Foo(x, y) }`（常量初始化、main 里的 init 都这样写）
- 文件头 docstring 一句话说明本例做什么，不展开机制叙述
- 构造调用用位置参数；含函数字段的配置（FormConfig）可对 interval/init/update/render 等语义字段命名；lambda 参数用显式名字（不用 `it`）

## 还原参数的方法

- 原 `.dfm` 是二进制格式：按属性名做 ASCII 字节搜索再 dump 周边十六进制即可还原
  - 编码：类型字节 02/03/04 = Int8/16/32（大端，值不加 2）；08=vaFalse；09=vaTrue；06=字符串
  - 关键参数通常有：Timer 的 Interval、TImage 的 Stretch、设计时 Left/Top/Width/Height
- 运行期被 FormCreate 覆盖的属性以 `.pas` 源码为准，DFM 设计时值仅作参考
- 图片尺寸可用 PowerShell `System.Drawing.Image` 读取

## 工具链（本机已配好）

- JDK 27（`D:\local\java_platform\java\jdk27`）、Gradle 9.9.3、Kotlin Gradle 插件 2.5.0
- 运行例题：`gradle ex01`（任务自动生成，见"每例的固定写法"）
- GUI 程序验证：后台 `gradle exNN`，读日志确认无异常后再停掉窗口进程
