# DESIGN — NOFRAME 首页（六幕短片）

> 样式契约。上线后所有对首页的改动都先读这份文件；与它冲突的新样式视为漂移，除非先更新这份文件。

## Identity
- **The one feeling:** 像推开一间还亮着灯的工作室——想留下来看看这个人到底在做什么。
- **Signature / peak:** 第三幕「内容引力场」— 现有 3D 内容索引被装进 300vh pinned 舞台，随滚动从 88% 带框窗口展开到全屏，3D 世界旋转推近，每个物件都是真实内容，可拖动、可点击。
- **Register:** direct（电影感滚动叙事）
- **来源文件：** `noframe-web/src/views/home/HomeView.vue`（页面）、`HomeSpatialScene.vue`（3D）、`design/STORYBOARD.md`、`design/COMMIT-SHEET.md`

## Tokens (verbatim from the shipped CSS)
```css
/* 全站既有 token（src/styles/main.css）— 首页直接消费 */
:root {
  --ink-rgb: 11 11 12;          /* 深色主题底色 */
  --paper-rgb: 242 239 233;     /* 深色主题文字 */
  --acid-rgb: 200 255 46;       /* 品牌酸绿 */
  --ember-rgb: 255 92 40;       /* 作品类型色 */
  --fx-teal-rgb: 31 191 154;    /* 实验类型色 */
  --surface-rgb: 19 19 21;
  --surface-2-rgb: 15 15 17;
  --fx-teal-rgb: 31 191 154;
}

/* 亮纸校样区（第四 / 间幕，固定不随主题） */
--paper-bg: #f4f2ec;
--paper-ink: #12140f;
--paper-line: rgb(18 20 15 / 0.14);
--paper-muted: rgb(18 20 15 / 0.62);
--paper-soft: rgb(18 20 15 / 0.44);
--paper-acid: #5c7600;
--paper-ember: #be3e16;
--paper-teal: #0f7a6a;

/* 终幕固定酸绿 */
--door-bg: #c8ff2e;
--door-ink: #0b0e0a;

/* 字号（clamp） */
.hero-title       { font-size: clamp(84px, 13.6vw, 204px); line-height: .86; letter-spacing: -.035em; }
.scene-title      { font-size: clamp(38px, 5.4vw, 84px);  line-height: 1.06; letter-spacing: -.03em; }
.door-title       { font-size: clamp(54px, 8.6vw, 148px); line-height: .98; letter-spacing: -.035em; }
.scene-sub        { font-size: 14px; line-height: 1.8; }

/* 间距 */
.film-container   { max-width: 1280px; padding-inline: clamp(20px, 4.2vw, 56px); }
.scene-doors      { padding-block: clamp(76px, 12vh, 136px) clamp(64px, 10vh, 110px); }
.paper-sheet      { padding-top: clamp(96px, 15vh, 150px); padding-bottom: clamp(56px, 8vh, 96px); }

/* 动效 */
--scrub-hero: 0.6;      /* hero 错位 scrub */
--scrub-field: 0.5;     /* 3D 舞台展开 scrub */
--enter-duration: 0.85s; --enter-ease: power3.out; --enter-stagger: 0.08s;
--ui-fast: 0.16s;       /* hover / focus 颜色切换 */
```

## Typography
- **Display:** `'Noto Serif SC', 'Songti SC', 'STSong', serif`，700 / 900。用于 hero 大标题、每幕 scene-title、纸面文章标题、door-title。字距 `-0.03em ~ -0.035em`；`text-wrap: balance`。
- **Text:** `'IBM Plex Sans', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif`。正文 13–17px，行高 1.6–1.85；`text-wrap: pretty`。标签 10–12px，字距 0.1–0.24em，**不用等宽字体**（首页正文层）。
- **Pairing axis:** 高对比中文宋体 × 中性 grotesque。Inter / Space Grotesk 不作为首页第一字体（全站其它页面保持原样）。
- 新文本样式必须复用这三档（display / body / label），不得引入新字体。

## Color rules
- Commitment tier: **committed** — 酸绿 `#c8ff2e` 是「放映机的光」：终幕满幅、hover 填色、3D 文章节点。
- 语义：articles = acid；works = ember；lab = teal；notes = paper。只承担类型编码，不装饰。
- 纸面段 `#f4f2ec` / `#ece9e0` 固定亮色（暗色主题下是翻到一页校样），墨色文字 #12140f。
- **禁止：** 紫蓝渐变；整页 near-black；暖米色 `#f5e9d5` 类“温暖感”底色；大面积 CSS 辉光；玻璃拟态卡片；把 acid 只当 5% 点缀。

## Motion vocabulary
共 3 个滚动家族，禁止新增第四个：
1. **kinetic-type** — hero 入场（`power3.out`，0.7–1.1s，错峰 0.12s）；hero 滚动错位（ScrollTrigger scrub 0.6）；door 两行文字 scrub 0.5（`xPercent ±5~6 → 0`，opacity 0.45 → 1）。
2. **scroll-scrub** — `.scene-field`（320vh 桌面 / 240vh 平板 / 220vh 手机）+ `.field-sticky` sticky；`[data-field-frame]` scale `0.87 → 1`，ScrollTrigger `start: top top / end: bottom bottom / scrub: 0.5`；3D 自身按 `[data-scene-travel]` 进度旋转/推近（renderer DPR cap 1.5 / 1.25，粒子上限 280）。
3. **entrance-reveal** — 门 / 纸面：`gsap.from` y 28–46 + opacity，`power3.out`，0.8–1.0s，错峰 0.07–0.08s；`ScrollTrigger.batch('.door-row')` start `top 86%`；scrub 关闭时用 `gsap.context().revert()` 还原。
- 间幕：无滚动动效，仅 tab 切换 0.18s 淡入（150–220ms 范围）。
- Hover/focus：颜色/边框 0.16–0.18s ease；按钮 `translateY(-2px)`；门行 hover 背景填满类型色 + `padding-left` 0.18s。
- `prefers-reduced-motion`：不初始化 Lenis / GSAP；3D 因 `sceneCapable=false` 自动降级为 `HomeSpatialFallback`；所有内容默认可见。
- 无 `transition: all`；无 `window.addEventListener('scroll')`（3D 组件例外：既有 ScrollTrigger-free 进度读取，配合 Lenis 使用）。

## Layout patterns
- Grid：`1280px` 内容栏 + 全宽 bleed。Grid break：① 3D 舞台全宽并 scale 展开；② `.proof-cover` 负 margin `-30vh` 越过纸面/暗场边界；③ 终幕 acid 满幅。
- Section 开场：统一「幕标」`act-label`（第一幕 / 第二幕 / 第三幕 / 第四幕 / 间幕 / 终幕）— 这是全站唯一的 kicker 系统，不要再加第二套 eyebrow。
- 组件模式：`door-row`（大字入口行）、`field-frame`（3D 舞台）、`proof-cover` + `side-article`（编辑跨页）、`work-feature` / `work-small` / `lab-cell`（作品与实验，三种不同结构）、`recent-*`（账本/网格/留言/专栏四种不同列表）、`door-title`（终幕）。
- 圆角：首页 0 圆角（直角、细线、硬阴影）；唯一圆形是终幕装饰圆与状态点。

## Copy voice
- 三个词：**动手、具体、不装**。例：「没有栏目，只有四扇门。」「写下来的，做出来的。」
- 按钮说动作：「进入 Journal」「阅读文章」「打开实验」「了解更多关于我」。
- 禁用：Revolutionize / Seamless / Effortless / Unleash / Elevate；不堆形容词；不写「SCROLL TO EXPLORE」；破折号能不用就不用。
- 管理后台文案：hero 四字段（eyebrow / title / titleAccent / description / primary / secondary / sceneHint / journalDescription / worksDescription / labsDescription / CTA）继续从 `site.config.homepage` 读取，不在前端硬编码覆盖。

## Project ban additions
- **auteur-allow 1：** `HomeSpatialScene.vue` 里既有 `window.addEventListener('scroll', updateScrollProgress)` 保留——这是 Three.js 渲染进度读取，不是滚动事件绑定动画；动画仍由 rAF 驱动，且已适配 `[data-scene-travel]` pinned 舞台。替换为 ScrollTrigger 需要把 Three 场景生命周期耦合进全局 timeline，收益不抵风险。
- **auteur-allow 2：** 3D 场景内原有的 `backdrop-filter`（编号标签）保留——它服务于 3D 标签在亮/暗场景上的可读性，不是卡片玻璃效果。
- 新增禁止：首页不得引回旧版 Aurora / LightRays / Particles / Hyperspace 背景层；不得把 3D 场景再放回首屏右侧当装饰；不得删除 `data-scene-travel` 外层，否则 3D 滚动进度停留在 0。
- 首页字体不得改回 Inter / 等宽服务标签。

## Rejected — decisions that already have a history

| What was tried | Why it lost | What is there instead |
|---|---|---|
| 旧版首屏：左侧标题 + 右侧 3D 场景 + Aurora/LightRays/Particles 叠加 | 首屏元素互相抢，3D 只是装饰，滚动后没有叙事；也踩中 auteur「首屏炸裂」禁区 | 标题卡 + 倾斜海报；3D 移到第三幕 pinned 全屏当主角 |
| 首屏保留 hero-stat 数字行（篇文章 / 个作品 / 项实验） | 落入 hero-metric 模板；数字在第二幕四扇门里更有用 | 数字移入每扇门的 `door-meta` |
| 深色底使用旧版 acid 辉光 + 半透明玻璃卡片 | 与「近黑 + 酸绿 + 辉光」的 AI 默认签名撞车 | 黑场 + 亮纸校样交替；深度靠 3D 几何/硬阴影/细线，不靠 glow |
| 页面中使用等宽 JetBrains Mono 做幕标 | house tell #2（mono service labels） | 幕标 = 中文宋体/IBM Plex Sans 小号字；3D 内部原有编号标签保留 |
| 第一版 hero 用 Space Grotesk 作正文字体 | slopscan 直接判 FAIL（AI 默认字体） | IBM Plex Sans（并由 Noto Serif SC 承担 display） |

## Editing protocol
1. 修改首页前先读本文件与 `design/STORYBOARD.md`。
2. 新内容段 → 复用现有幕标 + 现有 3 个动效家族之一 + 现有 token。
3. 改完运行 `node ~/.agents/skills/auteur/scripts/slopscan.mjs noframe-web/src/views/home/HomeView.vue`，并在 1440/390 重截图比对。
4. 需要新动效家族 / 新字体 / 新色 → 先改本文件再改代码。
5. 不要「修正」Rejected 表里的旧方案；那是已经交过学费的决定。
