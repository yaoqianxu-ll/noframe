# NOFRAME 前端开发指南

## 1. 工程说明

| 工程 | 端口 | UI 体系 | 说明 |
| --- | --- | --- | --- |
| `noframe-web` | 5173 | Tailwind CSS + 自建 shadcn-vue 风格组件 + VueBits 风格动画 | 博客前台 |
| `noframe-admin` | 5174 | Naive UI + ECharts + Iconify | 管理后台 |

两个工程都通过 Vite 代理 `/api` 与 `/uploads` 到 `http://localhost:8080`。

## 2. 启动

```bash
cd noframe-web && npm install && npm run dev
cd noframe-admin && npm install && npm run dev
```

构建：

```bash
npm run build
```

## 3. 前台设计体系

- 深色画布 `#0b0b0c`、纸张色 `#f2efe9`、酸性绿 `#c8ff2e`、余烬橙 `#ff5c28`。
- 字体：Space Grotesk（展示）+ Inter（正文）+ JetBrains Mono（标签）+ 中文系统字体。
- 非对称网格、超大标题、细描边、噪点覆盖层（`.grain`）。
- 设计 Token 位于 `src/styles/main.css` 与 `tailwind.config.js`。

### 动画组件（VueBits 风格）

`src/components/bits/`：

- `AuroraBackground.vue`：极光渐变背景
- `LightRays.vue`：全屏旋转光轨（首页 Hero、内页标题、CTA）
- `HyperspeedCanvas.vue`：星速穿梭大屏背景（实验室区块）
- `ParticleField.vue`：Canvas 粒子与鼠标交互
- `ClickSpark.vue`：全局点击火花
- `TextType.vue`：打字机文字
- `MarqueeStrip.vue`：滚动文字带

配合 `v-reveal` 指令实现滚动入场动画，`.shiny-text` 实现流光文字。

全部组件均尊重 `prefers-reduced-motion`，并在移动端自动降低粒子数量 / 关闭动画。

### 3D 内容星图首页

- `src/views/home/HomeSpatialScene.vue`：按需加载的 Three.js 场景，把文章、作品与实验室渲染成可拾取的 3D 物件；包含粒子场、中心核心、轨道环与 DOM 标签避让。
- `src/views/home/HomeSpatialFallback.vue`：静态内容星图，同样可以直接进入文章 / 作品 / 实验详情。
- 鼠标移动驱动相机视差，射线拾取与标签均可点击，滚动首页时相机推进并带动场景旋转。
- 自动降级条件：配置关闭、`prefers-reduced-motion`、视口宽度小于 960px、CPU 核心数 / 设备内存较低、省流量模式、WebGL 不可用，以及 WebGL 上下文丢失。
- 文案、场景开关、物件数量、粒子数量与各区块标题均来自站点配置 `homepage` 分组，在管理后台「系统设置 → 站点配置 → 首页配置」维护；初始值由 Flyway 迁移 `V20261216100000__homepage_scene.sql` 写入。

### AI 数字分身工作台

- `src/modules/ai/composables/useAiPresence.ts` 根据真实 SSE 流状态计算 `idle / thinking / speaking`，同步到悬浮入口、独立工作台状态胶囊和数字人形象。
- `AiDigitalHuman.vue` 提供待机轨道、思考脉冲、说话声纹；`AiMascotButton.vue` 与桌面 / 移动端工作台共用同一状态源。
- `AiMemoryDrawer.vue` + `AiMemoryPanel.vue` 支持查看、新增、编辑、启停、删除跨会话长期记忆；在对话中说「请记住…」「以后请…」也会自动沉淀。
- `AiDistillDialog.vue` 可把云端会话整理成文章草稿（跳转创作中心）或笔记草稿；引用溯源随消息持久化。
- 登录用户通过 `/api/v1/ai/workspace` 恢复会话与消息；未配置 AI 服务时工作台仍可查看人设和记忆管理入口，发送对话会按后端状态提示。

### 明暗主题

- 顶部导航栏、登录页、个人中心均有主题切换按钮。
- 主题存储在 `localStorage.noframe_theme`，`index.html` 内联脚本避免刷新闪烁。
- 颜色全部通过 `src/styles/main.css` 中的 CSS 变量 + Tailwind Token 驱动，新增组件禁止写死颜色。
- 切换时短暂启用全局过渡（`html.theme-transition`）。

### shadcn-vue 风格组件

`src/components/ui/`：

- `BaseButton.vue`（`class-variance-authority` 变体）
- `BaseInput.vue`
- `BaseTextarea.vue`

按需继续添加 Dialog / Popover 等组件时，保持相同的 `cn()` 与 token 约定。

## 4. 状态与请求

- `src/api/http.ts`：Axios 封装，自动注入 `Authorization: Bearer`，统一解包 `{ code, message, data }`。
- `src/stores/auth.ts`：登录态、用户信息、登录 / 注册 / 退出。
- `src/stores/site.ts`：站点配置、Footer、公告、社交链接；`ensureLoaded()` 在 `SiteShell` 中调用。
- Banner、文章、作品、实验室、笔记均由 API 实时获取，前端不硬编码站点配置与 Banner。

## 5. SEO

- `src/composables/useSeo.ts`：动态设置 title、description、keywords、Open Graph、Canonical、Google/Baidu 验证、JSON-LD。
- 页面级调用示例：

```ts
useSeo(() => ({
  title: article.value?.title,
  description: article.value?.summary,
  image: article.value?.cover,
  type: 'article',
  canonical: `/journal/${article.value?.slug}`,
  jsonLd: { '@context': 'https://schema.org', '@type': 'BlogPosting', ... },
}))
```

- 后端提供 `/sitemap.xml`、`/robots.txt`。
- 预渲染（可选）：

```bash
npm run build
npm run prerender   # 需要后端运行；生成 dist/**/index.html 快照
```

脚本会抓取全部静态页与已发布内容详情页，输出带正文和 Meta 的 HTML。Nginx 配置已支持 `$uri/index.html` 深链回退。

## 6. 后台

- 布局：`src/layouts/AdminLayout.vue`（Naive UI 明暗双主题）。
- 主题切换：顶栏与登录页右上角按钮，持久化到 `localStorage.noframe_admin_theme`。
- 自定义颜色统一使用 `--a-*` CSS 变量（`src/styles/main.css`），图表颜色由 `chartTheme` 按主题切换。
- Markdown 编辑器与 ECharts 会随主题自动切换。
- 图标：`@iconify/vue`。
- 图表：`src/components/EChart.vue`（按需注册 Line / Bar / Pie）。
- Markdown 编辑器：`src/components/MarkdownEditor.vue`（md-editor-v3）。
- 图片上传：`src/components/ImageUploader.vue` 复用 `uploadFile()`（凭证 → 直传 → 完成回调）。
- 路由守卫仅做体验层拦截，真实权限由后端 `@SaCheckRole` 校验。

## 7. 代码约定

- 页面视图放在 `views/<模块>/`，通用组件放 `components/`。
- 接口类型与请求集中在 `api/`，避免页面内散落 axios。
- 新增页面必须考虑移动端、空状态、加载态与错误提示。
- 不新增与既有 UI 体系冲突的组件库（前台禁止 Naive UI）。

## 8. PWA 与离线阅读

- Manifest：`public/site.webmanifest`；Service Worker：`public/sw.js`，由 `src/main.ts` 在页面加载后注册。
- 缓存策略：
  - 页面导航：network-first，失败时回退缓存的 SPA 页面或 `/offline` 兜底 HTML；
  - 静态资源：`/assets/*` 与 script/style/font/image 请求 cache-first；
  - 公开站点配置接口（`/api/v1/site/config|footer|nav-menus|banners`）network-first + 缓存；
  - 聊天、通知、鉴权、后台等接口永不进入 Service Worker 缓存。
- 显式离线阅读：文章详情与笔记详情调用 `saveOfflineItem()` 把完整 VO 写入 IndexedDB（库名 `noframe-offline`，store `contents`），离线打开详情页时 API 失败后从 IndexedDB 回退。
- 离线库页面 `/offline` 支持查看、移除与清空；`OfflineSaveButton` 可复用到新的内容类型。
- 修改缓存策略时请同步递增 `sw.js` 中 `CACHE_NAMES` 的版本号，避免旧缓存残留。
- 本地验证：`npm run build && npm run preview`，浏览器 DevTools → Application → Service Workers 勾选 Offline 后访问已保存内容。

## 9. AI 语义检索与问答

- `/ask`：独立 AI 工作台页面（不在 `SiteShell` 内，不显示前台导航、页脚、公告与悬浮入口），复刻自 knowin-front 的 `pages/ai/AiView.vue` + `modules/ai/*`（桌面端 / 移动端两套布局），包含左侧导航、对话历史、技能面板、思考过程折叠与推荐追问。
- AI 模块的 API 适配层在 `src/shared/api/ai.api.ts`：把站内 `streamAsk()` 的 SSE 事件转换为 knowin store 的 `message.delta / citation / done` 事件；会话保存在 localStorage（`noframe_ai_workspace_conversations_v1`，由 `modules/ai/utils/local-conversations.ts` 管理），并自动迁移旧版 `noframe_ai_conversations_v1`。
- 数字人素材位于 `public/media/agent/agent.gif`，头像位于 `public/assets/home/avatar/ai-agent.png`，品牌字标为 `public/assets/brand/noframe-ai-wordmark.svg`；`/api/v1/ai/status` 额外返回 `chatModel` 用于底部模型标签。
- 前台所有公开页面通过 `SiteShell` 挂载悬浮入口 `AiMascotButton`（数字人动图 `/media/agent/agent.gif`），点击进入独立 `/ask` 页面。
- `/search`：AI 可用时出现「关键词 / 语义」切换；语义检索失败会自动回退关键词搜索。
- AI 状态与索引由后台「系统设置 → AI / 语义检索」维护；前台只调用 `/api/v1/ai/*`，不包含任何模型密钥。
- 接口与索引细节见 `docs/ai-rag-plan.md`。
