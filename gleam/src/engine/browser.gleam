//// 浏览器原语的声明
////
//// 引擎通过这里声明的函数使用画布、加载图片、接收帧与输入
//// 实现在同目录的 browser.ffi.mjs，例题不引用这个模块

/// 画布：可以往上画图的一块区域
pub type Canvas

/// 位图：已加载的图片或一张画布，可以作为贴图的来源
pub type Bitmap

@external(javascript, "./browser.ffi.mjs", "createCanvas")
pub fn create_canvas(width: Int, height: Int) -> Canvas

@external(javascript, "./browser.ffi.mjs", "mount")
pub fn mount(canvas: Canvas) -> Canvas

@external(javascript, "./browser.ffi.mjs", "setTitle")
pub fn set_title(title: String) -> Nil

/// 用画布底色刷整个页面
@external(javascript, "./browser.ffi.mjs", "setPageBackground")
pub fn set_page_background(colour: String) -> Nil

/// 在画布下方写一行提示
@external(javascript, "./browser.ffi.mjs", "setHint")
pub fn set_hint(text: String, colour: String) -> Nil

/// 加载一张图片，成功时把图片交给第二个参数，失败时调用第三个参数
@external(javascript, "./browser.ffi.mjs", "loadImage")
pub fn load_image(
  url: String,
  loaded: fn(Bitmap) -> Nil,
  failed: fn() -> Nil,
) -> Nil

/// 登记下一次帧回调，参数是当前时间的毫秒数
@external(javascript, "./browser.ffi.mjs", "onFrame")
pub fn on_frame(callback: fn(Int) -> Nil) -> Nil

/// 换上当前的按键处理函数，参数是按键的名字
@external(javascript, "./browser.ffi.mjs", "onKey")
pub fn on_key(callback: fn(String) -> Nil) -> Nil

/// 换上当前的鼠标处理函数，参数依次是横坐标、纵坐标和动作代号
@external(javascript, "./browser.ffi.mjs", "onMouse")
pub fn on_mouse(callback: fn(Int, Int, Int) -> Nil) -> Nil

@external(javascript, "./browser.ffi.mjs", "fillRect")
pub fn fill_rect(
  canvas: Canvas,
  x: Int,
  y: Int,
  width: Int,
  height: Int,
  colour: String,
) -> Nil

/// 把位图的一块画到画布的一块上，两块大小不同时缩放
@external(javascript, "./browser.ffi.mjs", "copyRect")
pub fn copy_rect(
  canvas: Canvas,
  source: Bitmap,
  sx: Int,
  sy: Int,
  sw: Int,
  sh: Int,
  dx: Int,
  dy: Int,
  dw: Int,
  dh: Int,
) -> Nil

/// 画布当作位图使用
@external(javascript, "./browser.ffi.mjs", "asBitmap")
pub fn as_bitmap(canvas: Canvas) -> Bitmap

/// 取一块至少这么大的草稿画布，用到的部分已经清空
@external(javascript, "./browser.ffi.mjs", "scratch")
pub fn scratch(width: Int, height: Int) -> Canvas

/// 把草稿左上角的一块并进画布的 (x y) 处
/// 每个像素调用最后一个参数算出新颜色，它的两个参数依次是画面上的原色、草稿上的颜色
/// 草稿上不透明度不到一半的像素当作没画，direct 为真时整块直接盖上去
@external(javascript, "./browser.ffi.mjs", "merge")
pub fn merge(
  canvas: Canvas,
  x: Int,
  y: Int,
  width: Int,
  height: Int,
  direct: Bool,
  combine: fn(Int, Int) -> Int,
) -> Nil

/// 用一张小位图反复平铺，填满草稿上对应画面 (x y width height) 的一块
@external(javascript, "./browser.ffi.mjs", "patternFill")
pub fn pattern_fill(
  canvas: Canvas,
  x: Int,
  y: Int,
  width: Int,
  height: Int,
  pattern: Bitmap,
) -> Nil

/// 描出一个矩形的轮廓，线宽为 thickness 时轮廓向里收，描边落在矩形之内
@external(javascript, "./browser.ffi.mjs", "rectPath")
pub fn rect_path(
  canvas: Canvas,
  x: Int,
  y: Int,
  width: Int,
  height: Int,
  thickness: Int,
) -> Nil

/// 描出一个椭圆的轮廓，线宽为 thickness 时轮廓向里收，描边落在外接矩形之内
@external(javascript, "./browser.ffi.mjs", "ovalPath")
pub fn oval_path(
  canvas: Canvas,
  x: Int,
  y: Int,
  width: Int,
  height: Int,
  thickness: Int,
) -> Nil

/// 清掉当前路径，准备描一个新的
@external(javascript, "./browser.ffi.mjs", "pathBegin")
pub fn path_begin(canvas: Canvas) -> Nil

/// 往当前路径上加一个点，第一个点相当于起点
/// 线宽为奇数时把点挪到像素中心上
@external(javascript, "./browser.ffi.mjs", "pathPoint")
pub fn path_point(canvas: Canvas, x: Int, y: Int, thickness: Int) -> Nil

/// 把当前路径的首尾连起来
@external(javascript, "./browser.ffi.mjs", "pathClose")
pub fn path_close(canvas: Canvas) -> Nil

/// 用纯色填充当前路径
@external(javascript, "./browser.ffi.mjs", "pathFill")
pub fn path_fill(canvas: Canvas, colour: String) -> Nil

/// 用图案填充当前路径，(x y) 是这块区域在画面上的位置
@external(javascript, "./browser.ffi.mjs", "pathFillPattern")
pub fn path_fill_pattern(canvas: Canvas, x: Int, y: Int, pattern: Bitmap) -> Nil

/// 用当前路径描边
@external(javascript, "./browser.ffi.mjs", "pathStroke")
pub fn path_stroke(canvas: Canvas, colour: String, thickness: Int) -> Nil

/// 画一条线段
@external(javascript, "./browser.ffi.mjs", "line")
pub fn line(
  canvas: Canvas,
  x1: Int,
  y1: Int,
  x2: Int,
  y2: Int,
  colour: String,
  thickness: Int,
) -> Nil

/// 从 (x y) 开始向四周填充
/// kind 为 0 是填到出现 reference 这种颜色为止，为 1 是只填与 reference 相同的连通区域
/// 两个颜色都是打包后的整数
@external(javascript, "./browser.ffi.mjs", "floodFill")
pub fn flood_fill(
  canvas: Canvas,
  x: Int,
  y: Int,
  colour: Int,
  kind: Int,
  reference: Int,
) -> Nil

/// 写一行字，(x y) 是字的左上角
@external(javascript, "./browser.ffi.mjs", "writeText")
pub fn write_text(
  canvas: Canvas,
  text: String,
  x: Int,
  y: Int,
  size: Int,
  colour: String,
) -> Nil
