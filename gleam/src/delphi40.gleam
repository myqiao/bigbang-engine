//// 程序入口：按页面地址里的 ex 参数启动对应的例题
//// 例题清单在 index.html 里，新增例题要在两处各登记一行

import examples/ex01_icon
import examples/ex02_pattern
import examples/ex03_overlap
import examples/ex04_scroll
import examples/ex05_composite
import examples/ex06_sprite

@external(javascript, "./delphi40.ffi.mjs", "exampleId")
fn example_id() -> String

pub fn main() {
  case example_id() {
    "ex01" -> ex01_icon.main()
    "ex02" -> ex02_pattern.main()
    "ex03" -> ex03_overlap.main()
    "ex04" -> ex04_scroll.main()
    "ex05" -> ex05_composite.main()
    "ex06" -> ex06_sprite.main()
    _ -> Nil
  }
}
