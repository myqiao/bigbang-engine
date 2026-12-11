# Gleam 版交接文档

最后更新：2026-12-12

## 1. 当前任务

例 5「复合图案的时间差移动」已完成并通过验证，改动尚未提交。

下一步是例 6，源码在 `../assets/源码/Project/REI_06.PAS`，尚未开始。

## 2. 当前代码状态

- 分支 `main`，最近三个提交都属例 4：`14ccf39`、`b4ae0ba`、`f766535`
- 例题文件一例一文件：`src/examples/ex01_icon.gleam` 到 `ex05_composite.gleam`
- 新增例题要在 `src/delphi40.gleam` 的 case 分支和 `index.html` 的导航各登记一行
- 例 5 没有扩引擎，用现有的图块层与图像层拼出画面

[ex05_composite.gleam](src/examples/ex05_composite.gleam) 的结构：

- 尺寸常量三个：`tile_size`、`sheet`（图集每行 16 格）、`stage`（37 列 27 行的图样网格）；另有拍间隔 `interval = 25`
- `Pattern`：一个复合图案，字段是
  - `x`、`y`：左上角的横坐标与纵坐标（像素）
  - `columns`、`rows`：横向、纵向各占几个图样
  - `tiles`：按行排列的图样编号，个数等于 `columns` 乘 `rows`
  - `period`：每隔几拍左移一像素
- `Model`：拍数 `frame` 与舞台上的四个 `Pattern`
- `start_x()`：起始横坐标，舞台宽度减两格（560）；四个图案都从这里出发，走出左端之后回到这里
- 四个图案：月亮 1×2 拼 `[5, 6]`，白云 2×1 拼 `[3, 4]`，纵坐标依次 50、150、250、350
- `init()`：拍数从 0 开始，周期依次为 2、3、4、5 拍，越往下移动得越慢
- 游戏循环：
  - `update`：拍数加一，`frame % period == 0` 的图案左移一像素
  - `step_left`：横坐标减一，已经到 0 就回到起点
- 画面：
  1. 背景：`tilelayer.to_imagelayer_with(stage, fn(_, _) { 2 })` 用 2 号图样铺满整块舞台
  2. `pattern_layer`：按 `columns`、`rows` 把 `tiles` 铺成一块小层
  3. `paint`：把小层贴到 `(x, y)`，图案按像素摆放，不与格子边界对齐
  4. `render`：`list.fold` 依次叠到背景上，最后 `imagelayer.draw`

例 4 [ex04_scroll.gleam](src/examples/ex04_scroll.gleam) 仍是按四向卷动写的：

- `tile_id_at`：世界地图的图样编号规则，判定条件自上而下取第一条成立的，最外一圈与正中心都用编号 2
- 常量三个：`tile_size`、`sheet`、`window`（39 列 29 行的图样网格）
- `view_size()`：视口像素尺寸，由窗口尺寸每边减两格算出，画布和裁剪都用它
- 画面分三步：`window_layer` 按窗口坐标铺 624×464 → `imagelayer.copy` 从 `(dx, dy)` 裁出 592×432 → `imagelayer.draw`
- 游戏循环：`direction_delta` 给每个方向的横纵增量，`update` 每拍挪 2 像素，到格子边界交给 `shift` 换格，`on_key` / `steer` 延迟转向

## 3. 已验证结果

- `gleam build` 无警告通过
- `gleam test` 34 passed，覆盖例 1、例 2、例 4 与引擎工具；例 3、例 5 没有测试文件
- 浏览器实测：
  - `?ex=ex04`：画布 592×432，地图正常显示，方向键滚动正常，画面无跳变
  - `?ex=ex05`：画布 592×432，天蓝底铺满，四个图案左移，位移比约 1/2 : 1/3 : 1/4 : 1/5，控制台无报错

## 4. 原书算法与当前实现的差别

### 例 5

原书源码：[REI_05.PAS](../assets/源码/Project/REI_05.PAS)

- 第 42-46 行：舞台 37×27 图样，即 592×432 像素
- 第 132-141 行 `PatDi`：把指定编号的图样贴到指定位置；编号按 `and $F` 取列、`and $F0` 取行，等价于 `tilesheet.rect`
- 第 143-155 行 `ChrDi`：按 `Xsiz`、`Ysiz` 逐格贴出一个复合图案
- 第 157-165 行 `ChrCl`：在图案原来的位置重新贴 2 号图样，把图案擦掉
- 第 167-201 行：四个定时器各自先擦再走，横坐标减一，减到 0 以下回到 560（`DYoko - 32`）
- 第 122-130 行：第五个定时器把四个图案全重画一遍，再把整块缓冲区贴到画布
- DFM 里五个定时器的间隔依次是 25、50、75、100、125 毫秒（类型字节 02，值 19、32、4B、64、7D）

Gleam 版只留一个 25 毫秒的拍，四个图案的周期正好是 2、3、4、5 拍，速度比例与原书相同。原书每拍擦掉再重画，Gleam 版每帧按当前坐标重铺整块背景，交给位图缓存去重，画出来的画面一样。

### 例 4

原书源码：[REI_04.PAS](../assets/源码/Project/REI_04.PAS)

- 第 38-42 行：窗口 39×29 图样，视口 37×27 图样，每拍 2 像素
- 第 144-154 行：按 `MapX`、`MapY` 把 39×29 格铺进缓冲点阵图
- 第 169-172 行：把缓冲区 `(DX, DY)` 起的一块贴到画布，等价于现在的 `imagelayer.copy`
- 第 174 行：`(DX and 31) = 0` 就是走到格子边界
- 第 178-241 行：到边界时搬移缓冲区内容、补画新的一行或一列，再把 `DX`、`DY` 设回 16
- 第 250-291 行：按钮只写 `NextD`，只有 `Dir = 0` 时才立即改 `Dir`

Gleam 版不搬缓冲区，每次按 `(map_x, map_y)` 重算 39×29 格窗口。状态机与位移数值和原书一致：0 与 32 之间往返，起始 16。

## 5. 引擎里可用的工具

图样表 [tilesheet.gleam](src/engine/tilesheet.gleam)：

- `rect(sheet, tile_id)`：返回图样在图集上的矩形
- `tile(sheet, tile_id, at)`：按 `SrcCopy` 贴一格，编号 0 返回 `draw.Empty`
- `tile_with(op, sheet, tile_id, at)`：按指定合成模式贴一格

图块层 [tilelayer.gleam](src/engine/tilelayer.gleam)：

- `size(layer)`：整层的像素尺寸
- `position(layer, index)`：第 index 格的左上角
- `to_imagelayer(layer, data)`：一维图样编号铺成 `ImageLayer`
- `to_imagelayer_with(layer, tile_id_at)`：按坐标取值函数铺成 `ImageLayer`

图像层 [imagelayer.gleam](src/engine/imagelayer.gleam)：

- `empty` / `fill` / `from_source` / `size` / `rect` / `clear`
- `copy(layer, from)`：裁一块得到新层
- `paste(parent, child, at)`：把子层贴到父层
- `mask` / `recolour` / `recolour_except`：整层换色
- `and` / `or` / `xor` / `erase` / `merge_paint`：两层逐像素运算
- `to_bitmap(layer)` / `draw(layer)`：压成位图、转成 `scene.Scene`

画面 [scene.gleam](src/engine/scene.gleam)：

- `empty` / `copy` / `copy_with` / `stretch` / `recolour` / `recolour_except`
- `fill` / `fill_with` / `line` / `shape` / `flood` / `text`
- `paste` / `shift` / `each` / `grid` / `bitmap` / `crop` / `unknown_asset`

## 6. 下一步

1. 例 6，先读 `REI_06.PAS` 与 DFM 还原参数
2. 例 5 若要补测试，按用户习惯先确认，不主动加

## 7. 容易踩的坑

- 例 5 的纵坐标 50、150、250、350 不是 16 的倍数，图案必须按像素定位，不能塞进图块层
- 例 5 的起始横坐标按「舞台宽度减两个图样」算，四个图案宽度都是 32，改图案宽度要同步 `start_x`
- 例 5 的拍数先加一再用余数判断，周期为 2 的图案在第 2 拍动，不会在第 0 拍多走一次
- 例 4 窗口比视口多两格，位移最大 32 像素，裁视口时正好贴合，尺寸改动要同步 `view_size` 与 `at_edge`
- 例 4 换格时两个位移一起复位，所以方向只能在格子边界切换
- 编号 0 的格子不绘制，会露出底图颜色
- 地图外层按 x 排，直接 `list.flatten` 会把图转 90 度，需要先 `list.transpose`（例 2、例 3 的情况）
- 图片资源只读：`assets/` 不改、不删、不重命名
- 用户对未请求的扩大改动很敏感，只改当前要求的部分，改之前先说清思路

## 8. 运行与验证

在 `gleam/` 目录：

```powershell
gleam build
gleam test
python -m http.server 8765
```

浏览器打开：

```text
http://localhost:8765/?ex=ex05
```

验证完成后停掉临时服务：

```powershell
Stop-Process -Id (Get-NetTCPConnection -LocalPort 8765 -State Listen).OwningProcess -Force
```

不自动 commit / push，收到明确指令才提交。
