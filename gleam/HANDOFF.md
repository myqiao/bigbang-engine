# Gleam 版交接文档

最后更新：2026-12-12

## 1. 当前任务

例 4「大型图像的四向卷动」已按前三个例题的风格重写完成：用图块层和图像层工具取画面，不再手工拼绘制指令。

下一步是例 5，源码在 `../assets/源码/Project/REI_05.PAS`，尚未开始。

## 2. 当前代码状态

- 分支 `main`，提交顺序：
  - `525cb51` 例 4 改用图块层与图像层工具重写卷动，新增按坐标取编号的铺图函数
  - `f766535` 例 4 方向增量合并成一个函数，画布改成视口大小
  - 本次提交：例 4 常量精简、注释补齐，并更新本文件

[ex04_scroll.gleam](src/examples/ex04_scroll.gleam) 的结构：

- `tile_id_at`：世界地图的图样编号规则，判定条件自上而下取第一条成立的，最外一圈与正中心都用编号 2
- 常量只剩三个：`tile_size`、`sheet`（图集每行 16 格）、`window`（39 列 29 行的图样网格）
- `view_size()`：视口像素尺寸，由窗口尺寸每边减两格算出，画布和裁剪都用它
- 画面分三步：
  1. `window_layer(model)`：用 `tilelayer.to_imagelayer_with` 按窗口坐标取编号，铺成 624×464 的图像层
  2. `viewport(model)`：用 `imagelayer.copy` 从 (dx, dy) 裁出 592×432 的一块
  3. `render(model)`：`viewport(model) |> imagelayer.draw`
- 游戏循环：
  - `direction_delta`：每个方向走一格的横纵增量，停着是 0
  - `update`：位移每拍挪 2 像素，走到格子边界就交给 `shift`
  - `shift`：窗口前进一格，两个位移复位到 16，方向换成 `next_dir`
  - `on_key` / `steer`：方向键先记进 `next_dir`，停着时立即生效；空格只把 `next_dir` 设成停

[tilelayer.gleam](src/engine/tilelayer.gleam) 在 `to_imagelayer` 之后新增：

- `to_imagelayer_with(layer, tile_id_at)`：第二个参数收 `fn(Int, Int) -> Int`，按列号、行号取图样编号
- 私有 `range(from, to)`：从 from 每次加一，到 to 之前停下。gleam_stdlib 1.3.0 的 `list` 没有 `range`，`int.range` 是折叠式的，写起来绕，所以自己实现

## 3. 已验证结果

- `gleam build` 无警告通过
- `gleam test` 34 passed，例 4 的测试 [ex04_scroll_test.gleam](../gleam/test/examples/ex04_scroll_test.gleam) 覆盖编号规则、滚动、换格、回绕、按键、画面结构
- 浏览器实测 `?ex=ex04`：画布 592×432，地图正常显示，方向键滚动正常，画面无跳变，提示文字正确

## 4. 原书算法与当前实现的差别

原书源码：[REI_04.PAS](../assets/源码/Project/REI_04.PAS)

- 第 38-42 行：窗口 39×29 图样，视口 37×27 图样，每拍 2 像素
- 第 144-154 行：按 `MapX`、`MapY` 把 39×29 格铺进缓冲点阵图
- 第 169-172 行：把缓冲区 (DX, DY) 起的一块贴到画布，等价于现在的 `imagelayer.copy`
- 第 174 行：`(DX and 31) = 0` 就是走到格子边界
- 第 178-241 行：到边界时搬移缓冲区内容、补画新的一行或一列，再把 `DX`、`DY` 设回 16
- 第 250-291 行：按钮只写 `NextD`，只有 `Dir = 0` 时才立即改 `Dir`

Gleam 版不搬缓冲区，每次按 `(map_x, map_y)` 重算 39×29 格窗口，交给位图缓存去重。状态机与位移数值和原书一致：0 与 32 之间往返，起始 16。

转向必须推迟到格子边界：滚动中立刻转向会让另一方向的位移停在半格，换格时 `shift` 把两个位移都复位到 16，画面会跳一下。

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

## 6. 下一步

1. 例 5，先读 `REI_05.PAS` 与 DFM 还原参数
2. 例 4 若要补测试，按用户习惯先确认，不主动加

## 7. 容易踩的坑

- 窗口比视口多两格，位移最大 32 像素，裁视口时正好贴合，尺寸改动要同步 `view_size` 与 `at_edge`
- 换格时两个位移一起复位，所以方向只能在格子边界切换
- 编号 0 的格子不绘制，会露出底图颜色
- 地图外层按 x 排，直接 `list.flatten` 会把图转 90 度，需要先 `list.transpose`（例 2、例 3 的情况，例 4 无固定表）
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
http://localhost:8765/?ex=ex04
```

验证完成后停掉临时服务：

```powershell
Stop-Process -Id (Get-NetTCPConnection -LocalPort 8765 -State Listen).OwningProcess -Force
```

不自动 commit / push，收到明确指令才提交。
