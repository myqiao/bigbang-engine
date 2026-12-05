//// 图片登记表：记录已加载的图片和加载失败的条目

import engine/browser.{type Bitmap}
import gleam/dict.{type Dict}

/// 已加载的图片与加载失败的条目
pub opaque type Images {
  Images(loaded: Dict(String, Bitmap), failed: List(#(String, String)))
}

/// 空登记表
pub fn empty() -> Images {
  Images(dict.new(), [])
}

/// 加载失败的条目：名字和路径
pub fn failures(images: Images) -> List(#(String, String)) {
  images.failed
}

/// 登记表里有没有这个名字的图片
pub fn has(images: Images, name: String) -> Bool {
  dict.has_key(images.loaded, name)
}

/// 取图片，名字要先用 has 确认过
pub fn get(images: Images, name: String) -> Bitmap {
  let assert Ok(bitmap) = dict.get(images.loaded, name)
  bitmap
}

/// 逐张加载图片：一张有结果后再加载下一张，全部结束后把登记表交给 done
pub fn load(
  pending: List(#(String, String)),
  images: Images,
  done: fn(Images) -> Nil,
) -> Nil {
  case pending {
    [] -> done(images)
    [#(name, url), ..rest] ->
      browser.load_image(
        url,
        fn(bitmap) {
          load(
            rest,
            Images(..images, loaded: dict.insert(images.loaded, name, bitmap)),
            done,
          )
        },
        fn() {
          load(
            rest,
            Images(..images, failed: [#(name, url), ..images.failed]),
            done,
          )
        },
      )
  }
}
