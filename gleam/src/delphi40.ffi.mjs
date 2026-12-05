// 页面地址里的 ex 参数，没有时返回空串
export function exampleId() {
  return new URLSearchParams(window.location.search).get("ex") ?? ""
}
