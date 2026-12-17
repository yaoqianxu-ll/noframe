# 实验室可玩化（Interactive Lab）

> 目标：让实验室从「说明页 + 外链」升级为可在线运行、可调参数、可嵌入文章与笔记的交互实验，
> 同时保证访客页面不会被单个实验拖垮。

## 1. 运行方式

`blog_lab.runtime` 支持：

- **EXTERNAL**：沿用 `demo_url` 外部演示链接。
- **HTML**：HTML + CSS + JavaScript 在浏览器 `sandbox="allow-scripts"` iframe 中运行。
- **WASM**：JavaScript 胶水代码 + `wasmUrl`，通过 `WebAssembly.instantiate` 在同一个沙箱 iframe 中运行。

`demo_config`（JSON）保存：

```json
{
  "execution": "worker",
  "html": "<div id=\"root\"></div>",
  "css": "#root{...}",
  "js": "self.__LAB_READY__.then(({params, canvas}) => { ... })",
  "wasmUrl": "https://.../demo.wasm",
  "dependencies": ["p5", "three", "d3", "chartjs", "matter"],
  "params": [
    {"key": "size", "label": "尺寸", "type": "range", "defaultValue": 120, "min": 40, "max": 240, "step": 10}
  ],
  "height": 360,
  "timeoutMs": 5000
}
```

参数类型：`range / number / text / select / checkbox / color`。
参数会注入 `window.__LAB_PARAMS__`；变化时派发 `lab:params` 事件，并调用可选的 `window.__LAB_UPDATE__(params)`。

## 2. 隔离与资源限制

- iframe `sandbox="allow-scripts"`，不含 `allow-same-origin`，无法访问站点 Cookie、localStorage、父页面 DOM。
- `execution=worker`（默认）：实验 JS 在 iframe 内的 Web Worker 中运行，死循环只会阻塞 Worker 线程，
  iframe 主线程会按 `timeoutMs` 终止 Worker；同时支持 `OffscreenCanvas` 与 WASM。
- `execution=main`：实验 JS 在 iframe 主线程运行，可操作 DOM；仅建议用于可信代码，死循环会占用该 iframe 的渲染线程。
- CSP：`default-src 'none'`；脚本仅允许内联与 `cdn.jsdelivr.net`；HTML 模式 `connect-src 'none'`；
  WASM 模式仅允许目标 wasm 地址的 origin；禁止 iframe / worker / 表单 / 顶层跳转。
- 依赖白名单：`p5`、`three`、`d3`、`chartjs`、`matter`，后端与前端双重校验。
- 后端限制：配置总大小 ≤ 256 KB，HTML/JS ≤ 120 KB，CSS ≤ 60 KB，参数 ≤ 20 个，高度 220–760，超时 1000–15000 ms。
- 前端心跳看门狗：Worker 模式由 iframe 主线程每 500 ms 向父页面发送心跳，并在 Worker 超过 `timeoutMs` 无心跳时
  调用 `worker.terminate()`；主线程模式超过 `timeoutMs` 无心跳时直接卸载 iframe；初始化超过 8 秒也算超时。
- 日志：拦截 `console.*`、`window.onerror`、`unhandledrejection`，父页面最多保留 80 条并展示。

## 3. 访客界面

- 实验室详情页：`runtime != EXTERNAL` 时直接内嵌 `LabPlayground`。
- 交互 Demo 包含：参数面板、实时 iframe 预览、运行日志、重新运行、复制嵌入码。
- 访客工具集：`/tools`，提供 Base64、URL 编码、JSON、颜色转换、Markdown 预览等纯浏览器工具。

## 4. 嵌入文章 / 笔记

在正文任意位置写入：

```markdown
@lab(your-lab-slug)
```

Markdown 渲染会生成 `.lab-embed-slot` 占位槽，`useLabEmbeds` 在页面挂载后替换为紧凑版 `LabEmbed` 组件。
后台实验室列表提供「嵌入码」按钮，一键复制 `@lab(slug)`。

## 5. 管理配置

后台「实验室管理」编辑实验：

1. 运行方式选择 HTML / WASM；
2. 执行方式默认 Worker（推荐），需要直接操作 DOM 时选择 iframe 主线程；
3. 选择 CDN 依赖（白名单）；
4. 填写 HTML/CSS/JS 或 WASM 地址 + 胶水代码；
5. 填写参数面板 JSON、高度、超时；
6. 保存后发布。发布后详情页即可运行，嵌入代码自动可用。

Worker 模式示例：

```js
self.__LAB_READY__.then(({ params, canvas }) => {
  const ctx = canvas.getContext('2d');
  const draw = (size) => {
    ctx.clearRect(0, 0, canvas.width, canvas.height);
    ctx.fillStyle = params.color || '#c8ff2e';
    ctx.beginPath();
    ctx.arc(canvas.width / 2, canvas.height / 2, size, 0, Math.PI * 2);
    ctx.fill();
  };
  draw(params.size || 80);
  self.__LAB_UPDATE__ = (next) => draw(next.size || 80);
  self.setHtml('<div>拖拽参数试试</div>');
});
```

示例参数：

```json
[
  {"key": "size", "label": "尺寸", "type": "range", "defaultValue": 120, "min": 40, "max": 240, "step": 10},
  {"key": "color", "label": "颜色", "type": "color", "defaultValue": "#c8ff2e"},
  {"key": "mode", "label": "模式", "type": "select", "defaultValue": "a", "options": ["a", "b", "c"]}
]
```

## 6. 数据与接口

- 表：`blog_lab.runtime`、`blog_lab.demo_config`
- 迁移：`V20261217130000__lab_playground.sql`
- 公开接口：`GET /api/v1/labs/slug/{slug}/demo`（仅已发布实验）
- 后台接口：沿用 `/api/v1/admin/labs`，`LabRequest.runtime` 与 `LabRequest.demo`

## 7. 限制说明

- 实验只在访客浏览器运行，不在服务端执行；服务端不存储运行结果。
- 浏览器无法精确限制 iframe 内存，依靠 sandbox 进程隔离、心跳超时与代码大小限制降低风险。
- 依赖固定为白名单 CDN；如需新增依赖，需要同时更新前后端白名单并部署。
- `@lab(slug)` 只允许小写字母、数字与中划线；未发布 / 不存在的实验会显示降级链接。
