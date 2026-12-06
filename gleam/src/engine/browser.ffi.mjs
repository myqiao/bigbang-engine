// 浏览器原语：画布、图片、逐帧回调与输入
// 这里只放与浏览器打交道的最小操作，画什么、按什么次序、怎么合成都在 Gleam 那边决定

// 按下这些键时拦住浏览器的默认动作，方向键不再滚动页面
const captured = new Set(["ArrowUp", "ArrowDown", "ArrowLeft", "ArrowRight", " "])

const mouseActions = { mousedown: 0, mouseup: 1, mousemove: 2 }

let frameRequest = 0
let keyHandler = null
let mouseHandler = null
let keyWired = false
let scratchCanvas = null
// 正在描的折线的顶点：画布上的坐标，以及首尾是否相连
let traced = null

// 取画布的二维绘图环境，并声明会频繁读取像素
function context(canvas) {
  return canvas.getContext("2d", { willReadFrequently: true })
}

// 新建一张 width 乘 height 的画布
export function createCanvas(width, height) {
  const canvas = document.createElement("canvas")
  canvas.width = width
  canvas.height = height
  return canvas
}

// 把画布放进页面上 id 为 app 的元素，并在画布上监听鼠标
export function mount(canvas) {
  const app = document.getElementById("app")
  const stage = document.createElement("div")
  stage.id = "stage"
  stage.appendChild(canvas)
  app.replaceChildren(stage)
  for (const [name, action] of Object.entries(mouseActions)) {
    canvas.addEventListener(name, (event) => {
      if (mouseHandler) {
        mouseHandler(Math.floor(event.offsetX), Math.floor(event.offsetY), action)
      }
    })
  }
  return canvas
}

// 设置页面标题
export function setTitle(title) {
  document.title = title
}

// 用画布底色刷整个页面，页面留白和画布外的区域跟着一起变
export function setPageBackground(colour) {
  document.documentElement.style.background = colour
  document.body.style.background = colour
}

// 在画布左下方写一行提示
export function setHint(text, colour) {
  const stage = document.getElementById("stage")
  let hint = document.getElementById("hint")
  if (!hint) {
    hint = document.createElement("div")
    hint.id = "hint"
    hint.style.marginTop = "10px"
    hint.style.font = "14px/1.5 system-ui, sans-serif"
    stage.appendChild(hint)
  }
  hint.textContent = text
  hint.style.color = colour
}

// 加载一张图片，成功时把图片交给 loaded，失败时调用 failed
export function loadImage(url, loaded, failed) {
  const image = new Image()
  image.onload = () => loaded(image)
  image.onerror = () => failed()
  image.src = url
}

// 登记下一帧的回调，先前登记还没触发的那一次作废
export function onFrame(callback) {
  cancelAnimationFrame(frameRequest)
  frameRequest = requestAnimationFrame(callback)
}

// 换上当前的按键处理函数，监听只装一次，按住不放的重复按键不报
export function onKey(callback) {
  keyHandler = callback
  if (keyWired) return
  keyWired = true
  window.addEventListener("keydown", (event) => {
    if (captured.has(event.key)) event.preventDefault()
    if (keyHandler && !event.repeat) keyHandler(event.key)
  })
}

// 换上当前的鼠标处理函数，动作代号 0 是按下、1 是抬起、2 是移动
export function onMouse(callback) {
  mouseHandler = callback
}

// 画一个实心矩形
export function fillRect(canvas, x, y, width, height, colour) {
  const g = context(canvas)
  g.fillStyle = colour
  g.fillRect(x, y, width, height)
}

// 把位图的一块画到画布的一块上，两块大小不同时缩放，缩放不插值
export function copyRect(canvas, source, sx, sy, sw, sh, dx, dy, dw, dh) {
  const g = context(canvas)
  g.imageSmoothingEnabled = sw === dw && sh === dh
  g.drawImage(source, sx, sy, sw, sh, dx, dy, dw, dh)
}

// 画布当作位图使用
export function asBitmap(canvas) {
  return canvas
}

// 取一块至少 width 乘 height 大小的草稿画布，用到的部分已经清空
export function scratch(width, height) {
  if (!scratchCanvas) scratchCanvas = document.createElement("canvas")
  if (scratchCanvas.width < width || scratchCanvas.height < height) {
    scratchCanvas.width = Math.max(scratchCanvas.width, width)
    scratchCanvas.height = Math.max(scratchCanvas.height, height)
  }
  context(scratchCanvas).clearRect(0, 0, width, height)
  return scratchCanvas
}

// 把草稿左上角 width 乘 height 的一块并进画布的 (x y) 处
// 每个像素调用 combine 算出新颜色，两个参数依次是画面上的原色、草稿上的颜色
// 草稿上不透明度不到一半的像素当作没画，direct 为真时整块直接盖上去
export function merge(canvas, x, y, width, height, direct, combine) {
  const left = Math.max(x, 0)
  const top = Math.max(y, 0)
  const right = Math.min(x + width, canvas.width)
  const bottom = Math.min(y + height, canvas.height)
  if (right <= left || bottom <= top) return
  const w = right - left
  const h = bottom - top
  if (direct) {
    context(canvas).drawImage(scratchCanvas, left - x, top - y, w, h, left, top, w, h)
    return
  }
  const g = context(canvas)
  const draft = context(scratchCanvas).getImageData(left - x, top - y, w, h).data
  const target = g.getImageData(left, top, w, h)
  const data = target.data
  for (let at = 0; at < data.length; at += 4) {
    if (draft[at + 3] < 128) continue
    const source = (draft[at] << 16) | (draft[at + 1] << 8) | draft[at + 2]
    const before = (data[at] << 16) | (data[at + 1] << 8) | data[at + 2]
    const after = combine(before, source) & 0xffffff
    data[at] = (after >> 16) & 255
    data[at + 1] = (after >> 8) & 255
    data[at + 2] = after & 255
    data[at + 3] = 255
  }
  g.putImageData(target, left, top)
}

// 用一张小位图反复平铺，填满草稿左上角 width 乘 height 的一块
// 这块对应画面上的 (x y width height)，图案对齐到画布左上角
export function patternFill(canvas, x, y, width, height, pattern) {
  const g = context(canvas)
  g.fillStyle = design(g, x, y, pattern)
  g.fillRect(0, 0, width, height)
}

// 做出一个对齐到画布左上角的填充图案
// 草稿上的 (0 0) 对应画面上的 (x y)，图案的起点跟着挪到那里
function design(g, x, y, pattern) {
  const fill = g.createPattern(pattern, "repeat")
  fill.setTransform(new DOMMatrix().translate(-x, -y))
  return fill
}

// 描出一个矩形的轮廓，描边落在这个矩形之内
// 路径的四边向里收半个线宽，描出来的边正好贴着矩形的外沿
export function rectPath(canvas, x, y, width, height, thickness) {
  const g = context(canvas)
  g.beginPath()
  g.rect(x + thickness / 2, y + thickness / 2, width - thickness, height - thickness)
  traced = null
}

// 描出一个椭圆的轮廓，描边落在外接矩形之内
export function ovalPath(canvas, x, y, width, height, thickness) {
  const g = context(canvas)
  g.beginPath()
  g.ellipse(
    x + width / 2,
    y + height / 2,
    Math.max(0, width / 2 - thickness / 2),
    Math.max(0, height / 2 - thickness / 2),
    0,
    0,
    Math.PI * 2,
  )
  traced = null
}

// 清掉当前路径，准备描一个新的
export function pathBegin(canvas) {
  context(canvas).beginPath()
  traced = { points: [], closed: false }
}

// 往当前路径上加一个点，第一个点相当于起点
// 线宽是奇数时把点挪到像素中心上
export function pathPoint(canvas, x, y, thickness) {
  const shift = centred(thickness)
  context(canvas).lineTo(x + shift, y + shift)
  traced.points.push([x + shift, y + shift])
}

// 把当前路径的首尾连起来
export function pathClose(canvas) {
  context(canvas).closePath()
  traced.closed = true
}

// 用纯色填充当前路径
export function pathFill(canvas, colour) {
  const g = context(canvas)
  g.fillStyle = colour
  g.fill()
}

// 用图案填充当前路径，(x y) 是这块区域在画面上的位置，图案对齐到画布左上角
export function pathFillPattern(canvas, x, y, pattern) {
  const g = context(canvas)
  g.fillStyle = design(g, x, y, pattern)
  g.fill()
}

// 用当前路径描边
// 首尾不相连的折线要重新定两头的端点，所以按记下的顶点再描一遍
export function pathStroke(canvas, colour, thickness) {
  const g = context(canvas)
  if (traced && !traced.closed && traced.points.length >= 2) {
    strokePolyline(g, traced.points, colour, thickness)
  } else {
    style(g, colour, thickness)
    g.stroke()
  }
}

// 画一条线段
export function line(canvas, x1, y1, x2, y2, colour, thickness) {
  const shift = centred(thickness)
  strokePolyline(
    context(canvas),
    [[x1 + shift, y1 + shift], [x2 + shift, y2 + shift]],
    colour,
    thickness,
  )
}

// 描一条线段或折线，顶点已经挪到了中心线上
// 线段从起点像素画到终点像素，两端的像素都要盖住
// 起点让出半格，奇数线宽正好从起点像素的边上开始，偶数线宽的终点多伸出一格
function strokePolyline(g, points, colour, thickness) {
  const tail = centred(thickness) === 0.5 ? 0.5 : 1
  const start = beyond(points[0], points[1], centred(thickness))
  const end = beyond(points[points.length - 1], points[points.length - 2], tail)
  g.beginPath()
  g.moveTo(start[0], start[1])
  for (let index = 1; index < points.length - 1; index++) {
    g.lineTo(points[index][0], points[index][1])
  }
  g.lineTo(end[0], end[1])
  style(g, colour, thickness)
  g.stroke()
}

// 从 point 出发，背对 reference 走 distance 格，两点重合时朝右走
function beyond(point, reference, distance) {
  const dx = point[0] - reference[0]
  const dy = point[1] - reference[1]
  const length = Math.hypot(dx, dy)
  const ux = length ? dx / length : 1
  const uy = length ? dy / length : 0
  return [point[0] + ux * distance, point[1] + uy * distance]
}

function style(g, colour, thickness) {
  g.strokeStyle = colour
  g.lineWidth = thickness
  g.lineJoin = "miter"
}

// 奇数线宽的中心线走在像素中心上，偶数线宽的中心线走在像素边上
function centred(thickness) {
  return thickness % 2 === 1 ? 0.5 : 0
}

// 从 (x y) 开始向四周填充
// kind 为 0 是填到出现 reference 这种颜色为止，为 1 是只填与 reference 相同的连通区域
// 两个颜色都是打包后的整数
export function floodFill(canvas, x, y, colour, kind, reference) {
  const width = canvas.width
  const height = canvas.height
  if (x < 0 || y < 0 || x >= width || y >= height) return
  const g = context(canvas)
  const image = g.getImageData(0, 0, width, height)
  const data = image.data
  const colourAt = (at) => (data[at] << 16) | (data[at + 1] << 8) | data[at + 2]
  // 已经是填充色的像素不必再填
  // 边界模式遇到边界色就停，表面模式只填与表面色相同的像素
  const fillable =
    kind === 0
      ? (at) => colourAt(at) !== reference && colourAt(at) !== colour
      : (at) => colourAt(at) === reference && colourAt(at) !== colour
  if (!fillable((y * width + x) * 4)) return
  const pending = [x, y]
  while (pending.length) {
    const py = pending.pop()
    const px = pending.pop()
    if (px < 0 || py < 0 || px >= width || py >= height) continue
    const at = (py * width + px) * 4
    if (!fillable(at)) continue
    data[at] = (colour >> 16) & 255
    data[at + 1] = (colour >> 8) & 255
    data[at + 2] = colour & 255
    data[at + 3] = 255
    pending.push(px + 1, py, px - 1, py, px, py + 1, px, py - 1)
  }
  g.putImageData(image, 0, 0)
}

// 写一行字，(x y) 是字的左上角
export function writeText(canvas, text, x, y, size, colour) {
  const g = context(canvas)
  g.fillStyle = colour
  g.font = `${size}px system-ui, sans-serif`
  g.textBaseline = "top"
  g.fillText(text, x, y)
}
