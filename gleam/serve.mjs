// 本地静态服务：页面用模块脚本加载编译产物，不能直接用 file:// 打开
// 用法：node serve.mjs，然后访问 http://127.0.0.1:8090/

import { createServer } from "node:http"
import { readFile } from "node:fs/promises"
import { extname, join, normalize } from "node:path"
import { fileURLToPath } from "node:url"

const root = fileURLToPath(new URL(".", import.meta.url))
const port = Number(process.env.PORT ?? 8090)
const types = {
  ".html": "text/html; charset=utf-8",
  ".mjs": "text/javascript",
  ".js": "text/javascript",
  ".json": "application/json",
  ".wasm": "application/wasm",
  ".png": "image/png",
  ".bmp": "image/bmp",
}

createServer(async (request, response) => {
  const pathname = decodeURIComponent(new URL(request.url, "http://localhost").pathname)
  const target = normalize(join(root, pathname === "/" ? "index.html" : pathname))
  // 只提供本目录下的文件
  if (!target.startsWith(root)) {
    response.writeHead(403).end()
    return
  }
  try {
    const body = await readFile(target)
    response.writeHead(200, {
      "content-type": types[extname(target)] ?? "application/octet-stream",
      "cache-control": "no-store",
    })
    response.end(body)
  } catch {
    response.writeHead(404, { "content-type": "text/plain; charset=utf-8" })
    response.end(`没有这个文件：${pathname}\n请先运行 gleam build\n`)
  }
}).listen(port, "127.0.0.1", () => {
  console.log(`已启动：http://127.0.0.1:${port}/`)
})
