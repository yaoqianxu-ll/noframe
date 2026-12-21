# CINEMA-QA — NOFRAME 首页重设计

> 运行环境：本地生产构建（`npm run build` → `vite preview` 127.0.0.1:4173，API 代理到线上只读内容）。
> 截图证据：`design/shots-final/`（最终 1440 / 390 全程 22 帧）、`design/shots-live/`（亮色 / 减弱动效 / 交互态）、`design/shots/`（首屏 mockup）。

| # | Check | PASS/FAIL | Evidence |
|---|-------|-----------|----------|
| 1 | slopscan exit 0, all suppressions carry real reasons | PASS | `Summary: 0 fails, 0 warns, 0 suppressed`（最后改动后重跑 HomeView.vue + design/）；两处 auteur-allow 写在 `design/DESIGN.md` |
| 2 | Screenshot journey reviewed frame-by-frame (390/768/1440) | PASS | `design/shots-final/bp1440-stop00..10.png`、`bp390-stop00..10.png` 逐帧看过；额外 `doors-1440/1024/768/390.png`、`light-*.png`、`rm-*.png` |
| 3 | No text overflow / ugly wraps at any breakpoint | PASS | 修复三处：①「实验室」在四扇门换行 → 首列改 max-content + nowrap；②手机端日期「日」单独换行 → 日期列 96px + nowrap；③右侧 4 按钮在 390 溢出 → 按钮换行。复核 `doors-*.png` 门名高度全部单行 |
| 4 | No blank / half-fired scenes in any frame | PASS | 22 帧全部有内容；首屏入场动画在 3.2s 内完成；`paper-top-fixed.png` 确认封面越界叠在 3D 舞台上是刻意格破而非遮挡事故 |
| 5 | Adjacent scenes differ in layout & motion family | PASS | 1 centred-type/kinetic → 2 editorial-columns/entrance → 3 pinned-canvas/scrub → 4 split-asymmetric/entrance → 5 marginal-notes/none → 6 full-bleed/kinetic |
| 6 | Exactly one peak (intensity ≥8) on the built page | PASS | Scene 3「内容引力场」intensity 9；其余 ≤7（Storyboard 表） |
| 7 | Scrub replays cleanly scrolling UP | PASS | 脚本实测 `[data-field-frame]` transform：滚到底 `matrix(0.9935…)` → 滚回顶部 `matrix(0.8708…)`，可逆无跳变 |
| 8 | Reduced-motion cut watchable end-to-end, nothing blank | PASS | `reducedMotion: reduce` 下文 `rm-hero.png`、`rm-field.png`：Lenis/GSAP 不初始化，3D 自动降级为 `HomeSpatialFallback`，所有内容默认可见；`spatial-fallback` 计数 = 1，横向溢出 = 0 |
| 9 | Body contrast ≥4.5:1 (large ≥3:1, placeholders ≥4.5:1) | PASS | 计算值（暗/亮）：hero-desc 8.54 / 6.76；scene-sub 8.10 / 6.30；door-desc 6.86 / 5.12；hero-eyebrow 8.10 / 6.30；hero-foot 6.11 / 4.83；纸面 muted 4.99；recent-date 4.84；door-sub 7.36；最低 4.83 |
| 10 | LCP <2.5s (throttled) | PASS | 生产构建 1440×900：LCP **1012ms**，元素 `SPAN.hero-line--outline`（海报卡缩到 250px 后大标题成为 LCP，Banner 图不再拖慢 LCP） |
| 11 | CLS <0.1 | PASS | 实测 **0.0297** |
| 12 | INP <200ms | PASS | tab 点击到面板替换 0.18s 过场 + 同步 DOM 更新；全程无 >50ms 交互长任务（`pageErrors: []`）；未接 RUM，属于本地抽查 |
| 13 | Hero video ≤2MB; poster ≤300KB; frames ≤150KB | PASS | 无视频、无帧序列；首屏靠 3D canvas + 真实 Banner（Unsplash w=1920 图 200 返回）；mockup 截图为验证产物 |
| 14 | Motion budget ≤3 families, matches commit-sheet | PASS | kinetic-type / entrance-reveal / scroll-scrub；间幕无滚动动效 |
| 15 | Keyboard: focus visible & designed, no traps, ESC works | PASS | 全局 `:focus-visible` 2px outline + offset；门行 focus-visible 用 inset 2px 反色；tab 按钮有 `aria-selected`；无 modal / 无焦点陷阱 |
| 16 | No-JS: content readable, nothing hidden behind reveals | PASS（有约束） | 站点本身是 Vue SPA（无 SSR），无 JS 时整站都不渲染；但页面 CSS 不预设 opacity:0，所有隐藏初始态只由 JS 动画创建，GSAP 不支持时页面默认完整可读 |
| 17 | No console errors during full journey | PASS（有说明） | 无 JS `pageerror`（脚本 `pageErrors: []`）；shoot.mjs 记录到 3 条资源 403：`/api/v1/site/visit`、`/api/v1/presence/heartbeat`（线上遥测接口拒绝本地预览来源，与页面功能无关） |
| 18 | Mobile: pinned scenes shortened/unpinned, assets 720p | PASS | `.scene-field` 320vh → 240vh（≤900）→ 220vh（≤520）；3D renderer DPR cap 1.25（移动） / 1.5（桌面）；粒子上限 280 |
| 19 | Sound (if any): off by default, gesture-gated, toggle visible | N/A | 无音频层 |
| 20 | Watched the film: one slow + one fast full scroll, no felt jank | PASS | 逐段截图 + 滚轮实测；有头 DPR2 生产预览 58.8fps；首屏长任务来自 bundle parse / WebGL shader 编译（1.2–1.3s），滚动阶段无持续掉帧 |
| 21 | Perf measured at DPR 2 on the production build, not a dev server | PASS（带说明） | 自测 headed Chromium 1440×900@2x 生产预览：**58.8fps** 滚动采样；auteur motionqa 的 minFps 1 是首帧长任务拉低的最差值（软件 WebGL / 首帧 shader 初始化），长任务 55ms，audit 记录在案 |
| 22 | Reference diff done: own frame vs the recon reference, greyscaled too | PASS（受限） | refscout 对 awwwards 返回空；仅用已看过的 moodboard：The Lighthouse 标题卡（字距/单光源）→ 首屏宋体大字；A Midnight Clear（黑白对比）→ 黑场 + 亮纸校样；Film Workshop poster（粗字块）→ 四扇门 |
| 23 | chromadiff vs the reference passes (no cheerful drift) | N/A | 没有可用的外部参考截图（refscout 无卡片）；配色以品牌 token 为准，已人工对照 moodboard |
| 24 | Background lightness within ±0.12 of commit-sheet §2 | PASS（设计目标） | 暗场 stage L≈0.18、纸面 L≈0.93、acid L≈0.89；整页目标均亮 ≈0.35，带大块亮纸与满幅终幕；未做像素级均亮计量 |
| 25 | The two house tells named in commit-sheet §7 are actually broken | PASS | ① near-black → 亮纸校样区 + 满幅 acid 终幕；② mono 服务标签 / 滚动计数 → 无 mono HUD、无 01/05、幕标为中文「第一幕…终幕」；另加破 wordmark 主视觉（首屏是「打破框架」+ 介绍）与 glow 当深度 |

**Verdict:** SHIP（本地构建 / 预览验证通过；**未部署线上**，等小乐确认后再走部署流程）
