//// 引擎：例题契约与主循环
////
//// 例题交来一份 Form，引擎负责加载图片、按固定间隔推进状态、把画面清单画到画布上
//// 状态变了才重画；循环里不用可变变量，每次回调带着当前的状态重新登记下一次

import engine/assets.{type Images}
import engine/browser
import engine/draw
import engine/scene
import engine/paint
import engine/render
import gleam/int
import gleam/list
import gleam/option.{type Option, None, Some}

// 一帧最多折算的时间（毫秒），页面切到后台再回来时不会一次补很多拍
const max_frame = 100

// 画布的宽、高和底色
type Background {
  Background(width: Int, height: Int, colour: draw.Colour)
}

// 把例题给的宽、高、底色装进引擎自己的类型
fn make_background(spec: #(Int, Int, draw.Colour)) -> Background {
  let #(width, height, colour) = spec
  Background(width, height, colour)
}

// 与底色反差最大的文字颜色：亮底用黑字，暗底用白字
fn contrast_colour(colour: draw.Colour) -> draw.Colour {
  let draw.Rgb(r, g, b) = colour
  case r * 299 + g * 587 + b * 114 > 128000 {
    True -> draw.black
    False -> draw.white
  }
}

/// 鼠标动作
pub type MouseAction {
  Press
  Release
  Move
}

/// 例题交给引擎的全部内容
pub type Form(model) {
  Form(
    // 窗口标题
    title: String,
    // 画布的宽、高和底色
    background: #(Int, Int, draw.Colour),
    // 每拍间隔（毫秒），每走一拍调用一次 update
    interval: Int,
    // 初始状态
    init: model,
    // 每拍推进一次状态
    update: fn(model) -> model,
    // 由当前状态画出这一帧的画面
    render: fn(model) -> scene.Scene,
    // 按键处理，参数是按键的名字，不用键盘时填 None
    on_key: Option(fn(model, String) -> model),
    // 鼠标处理，参数是画布上的坐标和动作，不用鼠标时填 None
    on_mouse: Option(fn(model, draw.Position, MouseAction) -> model),
    // 写在画面左下角的一行操作提示，不需要时留空串
    hint: String,
    // 要加载的图片：名字和路径，画面清单按名字引用
    assets: List(#(String, String)),
  )
}

// 主循环在两次回调之间的状态
type Loop(model) {
  Loop(
    form: Form(model),
    model: model,
    acc: Int,
    at: Option(Int),
    cache: render.Cache,
  )
}

/// 启动一道例题：建画布、加载图片，然后进入主循环
pub fn launch(form: Form(model)) -> Nil {
  let background = make_background(form.background)
  let canvas = browser.create_canvas(background.width, background.height)
  let canvas = browser.mount(canvas)
  browser.set_title(form.title)
  browser.set_page_background(paint.css(background.colour))
  case form.hint {
    "" -> Nil
    _ -> browser.set_hint(form.hint, paint.css(contrast_colour(background.colour)))
  }
  assets.load(form.assets, assets.empty(), fn(images) {
    start(canvas, form, images)
  })
}

// 图片全部有结果后开始运行，有加载失败的就在画面上报错
fn start(canvas: browser.Canvas, form: Form(model), images: Images) -> Nil {
  case assets.failures(images) {
    [] -> begin(canvas, form, images)
    failures ->
      report(
        canvas,
        make_background(form.background),
        list.map(failures, fn(failure) {
          let #(name, url) = failure
          "图片加载失败：" <> name <> "（" <> url <> "）"
        }),
      )
  }
}

// 画出第一帧，然后开始登记回调
fn begin(canvas: browser.Canvas, form: Form(model), images: Images) -> Nil {
  let model = form.init
  case show(canvas, form, images, render.new_cache(), model) {
    Ok(cache) -> listen(canvas, images, Loop(form, model, 0, None, cache))
    Error(_) -> Nil
  }
}

// 登记下一次帧回调、按键回调、鼠标回调，回调里带着当前的状态
fn listen(canvas: browser.Canvas, images: Images, loop: Loop(model)) -> Nil {
  browser.on_frame(fn(now) { advance(canvas, images, loop, now) })
  case loop.form.on_key {
    Some(_) ->
      browser.on_key(fn(key) {
        handle(canvas, images, loop, fn(model) {
          call_key(loop.form, model, key)
        })
      })
    None -> Nil
  }
  case loop.form.on_mouse {
    Some(_) ->
      browser.on_mouse(fn(x, y, action) {
        handle(canvas, images, loop, fn(model) {
          call_mouse(loop.form, model, x, y, action)
        })
      })
    None -> Nil
  }
}

// 一帧：把这一帧的时间按固定间隔折成几拍，逐拍推进状态，状态变了就重画
fn advance(
  canvas: browser.Canvas,
  images: Images,
  loop: Loop(model),
  now: Int,
) -> Nil {
  let elapsed = case loop.at {
    None -> 0
    Some(at) -> int.min(now - at, max_frame)
  }
  let #(count, acc) = ticks(loop.acc, elapsed, loop.form.interval)
  let model = repeat(loop.form.update, loop.model, count)
  let next = Loop(..loop, model: model, acc: acc, at: Some(now))
  case count > 0 && model != loop.model {
    False -> listen(canvas, images, next)
    True ->
      case show(canvas, loop.form, images, loop.cache, model) {
        Ok(cache) -> listen(canvas, images, Loop(..next, cache: cache))
        Error(_) -> Nil
      }
  }
}

// 处理一次输入：状态变了就立即重画，并把回调换到新状态上
fn handle(
  canvas: browser.Canvas,
  images: Images,
  loop: Loop(model),
  change: fn(model) -> model,
) -> Nil {
  let model = change(loop.model)
  case model == loop.model {
    True -> Nil
    False ->
      case show(canvas, loop.form, images, loop.cache, model) {
        Ok(cache) ->
          listen(canvas, images, Loop(..loop, model: model, cache: cache))
        Error(_) -> Nil
      }
  }
}

fn call_key(form: Form(model), model: model, key: String) -> model {
  case form.on_key {
    Some(on_key) -> on_key(model, key)
    None -> model
  }
}

// 浏览器报来的动作代号转成鼠标动作
fn call_mouse(
  form: Form(model),
  model: model,
  x: Int,
  y: Int,
  action: Int,
) -> model {
  let kind = case action {
    0 -> Press
    1 -> Release
    _ -> Move
  }
  case form.on_mouse {
    Some(on_mouse) -> on_mouse(model, draw.pos(x, y), kind)
    None -> model
  }
}

// 连续走 count 拍
fn repeat(update: fn(model) -> model, model: model, count: Int) -> model {
  case count {
    0 -> model
    _ -> repeat(update, update(model), count - 1)
  }
}

/// 固定步长的换算：累计的时间加上这一帧的间隔，能走几拍、余下多少毫秒
pub fn ticks(acc: Int, elapsed: Int, interval: Int) -> #(Int, Int) {
  case interval > 0 {
    True -> {
      let total = acc + elapsed
      #(total / interval, total % interval)
    }
    False -> #(0, 0)
  }
}

// 画一帧画面：先确认清单里的图片都已登记，再交给落笔
fn show(
  canvas: browser.Canvas,
  form: Form(model),
  images: Images,
  cache: render.Cache,
  model: model,
) -> Result(render.Cache, Nil) {
  let draws = form.render(model)
  let background = make_background(form.background)
  let unknown = scene.unknown_asset(draws, fn(name) { assets.has(images, name) })
  case unknown {
    None ->
      Ok(render.frame(
        canvas,
        draw.size(background.width, background.height),
        background.colour,
        images,
        cache,
        draws,
      ))
    Some(name) -> {
      report(canvas, background, ["画面引用了没有登记的图片：" <> name])
      Error(Nil)
    }
  }
}

// 在画面上写几行红字说明出错原因
fn report(
  canvas: browser.Canvas,
  background: Background,
  lines: List(String),
) -> Nil {
  browser.fill_rect(
    canvas,
    0,
    0,
    background.width,
    background.height,
    paint.css(background.colour),
  )
  lines
  |> list.index_map(fn(line, index) { #(line, 16 + index * 24) })
  |> list.each(fn(line) {
    let #(text, y) = line
    browser.write_text(canvas, text, 16, y, 16, paint.css(draw.red))
  })
}
