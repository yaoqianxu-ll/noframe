# NOFRAME SEO 方案

## 1. 方案评估

需求文档要求优先评估 Nuxt 3 是否更适合前台 SEO。评估结论：

| 方案 | 优点 | 成本 / 风险 |
| --- | --- | --- |
| Nuxt 3 SSR | 首屏 HTML 完整、SEO 最佳 | 需要重构现有 Vue 3 + Vite 工程；与服务端渲染部署耦合 |
| Vue 3 + Vite + 动态 Meta | 保留既定技术栈，开发简单 | 纯 SPA 对不执行 JS 的爬虫不友好 |
| Vue 3 + Vite + 构建期预渲染快照 | 保留技术栈；输出完整 HTML；可验证 | 新增内容需重新运行预渲染 |

**决策：保留 Vue 3 + Vite 技术栈**，采用「动态 SEO + Sitemap/Robots + 构建期快照预渲染」组合方案，避免中途更换框架。需求文档明确允许保留纯 Vue 3 + Vite，但要求可验证的预渲染方案；本方案满足该要求。

## 2. 已实现能力

### 2.1 动态 Meta

`noframe-web/src/composables/useSeo.ts`：

- 页面标题（自动附加站点名）
- Meta Description / Keywords
- Open Graph（title、description、type、url、image、site_name）
- Twitter Card
- Canonical URL
- article:published_time / article:modified_time / author
- Google / 百度站点验证
- JSON-LD：
  - 首页：WebSite + SearchAction
  - 文章：BlogPosting
  - 笔记：TechArticle
  - 作品 / 实验室：CreativeWork
  - 关于：Person

### 2.2 站点级文件

- `GET /robots.txt`：读取站点配置中的 `robots_txt`，自动补充 Sitemap 地址。
- `GET /sitemap.xml`：包含首页、Journal、Works、Lab、Notes、About 及所有已发布文章 / 作品 / 实验室 / 笔记的 URL、lastmod、changefreq、priority。

### 2.3 预渲染快照

`noframe-web/scripts/prerender.mjs`：

1. 读取 `dist/`，启动带 API 代理的本地静态服务器。
2. 通过后端 API 获取全部已发布内容。
3. 使用 Playwright + 本机 Chrome/Chromium 打开每个路由，等待网络空闲。
4. 将渲染后的完整 HTML 写入 `dist/<route>/index.html`。
5. 生成结果包含真实正文、Meta、Open Graph、JSON-LD。

Nginx 配置：

```nginx
location / {
    try_files $uri $uri/ $uri/index.html /index.html;
}
```

验证方式：

```bash
grep -o '<title>[^<]*' dist/journal/<slug>/index.html
grep -c '<文章正文片段>' dist/journal/<slug>/index.html
```

## 3. 使用方式

```bash
cd noframe-web
npm run build
npm run prerender
```

环境变量：

- `CHROME_PATH`：Chrome/Chromium 可执行文件路径
- `PRERENDER_API`：后端地址（默认 `http://localhost:8080`）
- `PRERENDER_PORT`：本地预览端口（默认 4173）

> 站点配置（标题、备案、Footer、Banner）仍由 API 实时读取，后台修改后无需重新构建；只有新增/修改文章内容后，建议重新执行预渲染以更新详情页快照。

## 4. 其他 SEO 措施

- 语义化 HTML、文章层级标题（h1/h2/h3）
- 图片使用 `alt`、懒加载
- 文章 URL Slug 可读且唯一
- 文章发布时间 / 更新时间
- 文章内链（分类、标签、相关阅读）
- 面包屑（Journal / 分类）
- 移动端响应式
- 结构化数据 JSON-LD
- 站点地图与 robots.txt

## 5. 局限与后续演进

- 快照不会自动随内容更新，需要重新执行预渲染（可接入发布流水线）。
- 预渲染依赖构建机 Chromium 与可访问的 API。
- 若未来内容规模显著增长、需要自动 SSR 与动态路由，可平滑迁移至 Nuxt 3（复用现有 API 与组件），但当前 V1.0 不更换技术栈。
