# STORYBOARD — NOFRAME 首页重设计

## Film meta
- **Product:** NOFRAME 个人数字实验室（博客 / 作品 / 实验室 / 笔记 / 社区）
- **Audience:** 好奇的访客、开发者与设计师、朋友、潜在合作者
- **The one feeling:** 像推开一间还亮着灯的工作室——想留下来看看这个人到底在做什么（亲密感 + 持续动手的劲头）
- **Peak scene:** Scene 3「内容引力场」— 3D 内容索引从画框里展开到全屏，随滚动旋转推近，可拖动、可点开每一件真实内容
- **Assets available up front:** 现有 `HomeSpatialScene.vue`（Three.js 3D 内容索引）、真实内容 API（文章 / 作品 / 实验 / 相册 / 留言 / 专栏）、文章封面与 Banner 图
- **Sourced-asset findings:** 现有 3D 场景已经按内容类型映射几何体（文章 = 二十面体、作品 = 立方体、实验 = 环面纽结），自带 hover / 点击 / 滚动旋转推近逻辑；只需让它的滚动进度读取外层 pinned 容器即可当作第三幕的滚动驱动器。旧版首页把它当首屏装饰，新片让它当叙事主角。
- **Assumptions made:** 用户已确认「电影感滚动叙事」+「改 NOFRAME 博客首页」；保留 3D 场景；继续复用站点主题 token 与真实数据接口；不新增生成式插画 / 视频素材（本轮以类型与现有 3D / 真实内容图为主）
- **References taken:** moodboard contact sheet — The Lighthouse 标题卡（字距拉开的单一光源标题）、A Midnight Clear（黑白电影海报式对比）、Film Workshop poster（粗重字体块面）；mechanic：标题卡 + 单一光源 + 电影海报式字块。live refscout 不可用（awwwards listing 返回空），仅用已看到的 moodboard 参考
- **Moodboard read:** 取「黑场 + 单一光源 + 信号色」的关系，避免右下角复古橙棕「午夜魔盒」式的奇幻道具感
- **Style gate verdict:** approved with carried notes — mockup `design/mockup-hero.html` shot at 1440/390 (`design/shots/bp1440-stop00.png`, `design/shots/bp390-stop00.png`), slopscan 0 fails / 0 warns. Carried notes: (1) Noto Serif SC / IBM Plex Sans load from Google Fonts with Songti SC + PingFang SC fallback; (2) hero poster card uses live Banner images in production (mockup used a typographic placeholder); (3) 3D field pixel ratio capped at 1.5 and particles capped at 280 to keep DPR2 scroll smooth.

## Arc

| # | Scene | Beat | Intensity (1–10) | layout family | motion family |
|---|-------|------|------------------|---------------|---------------|
| 1 | 第一幕 · 一张还没装框的标题卡 | hook | 7 | centred-type | kinetic-type |
| 2 | 第二幕 · 四扇门 | rising | 5 | editorial-columns | entrance-reveal |
| 3 | 第三幕 · 内容引力场（PEAK） | peak | 9 | pinned-canvas | scroll-scrub |
| 4 | 第四幕 · 写下的，做过的 | proof | 6 | split-asymmetric | entrance-reveal |
| 5 | 间幕 · 角落里还在发生 | proof | 3 | marginal-notes | none（仅 hover / tab，无滚动动效） |
| 6 | 终幕 · 门一直开着 | door | 7 | full-bleed-media | kinetic-type |

---

### Scene 1 — 第一幕 · 一张还没装框的标题卡   | beat: hook | intensity: 7
- **purpose:** feel: 灯光亮起，银幕要开始了 / learn: 这是 NOFRAME，一个个人数字实验室
- **subject:** 超大宋体标题 + 一张倾斜的「本期展映」海报卡
- **layout_family / motion_family:** centred-type / kinetic-type
- **camera:** eye-level，正面像看一块银幕
- **lighting:** hard contrast，黑场里一盏灯
- **motion:** 滚动时两行标题向左右错开、副标题与按钮错峰浮现；画面四角的裁切标记（crop marks）向外退开；海报卡轻微倾斜跟随
- **transition_in / out:** cut / curtain（暗场过渡到第二幕）
- **scroll_len:** content（约 110vh）
- **copy:** H: 「打破 / 框架」（沿用后台 `home.title` + `home.titleAccent`） / sub: 「在代码、设计与实验之间，构建一个不设边界的数字世界。」 / kicker: NOFRAME / PERSONAL DIGITAL LAB（沿用 `home.eyebrow`）/ 幕标：第一幕 · 开场
- **media:**
  - type: none (type-led) + 一张站点真实 Banner 图（poster card）
  - route: SOURCE（站点 Banner 数据，不生成）
  - frame prompt: 不需要生成；Banner 图以 4:5 裁切，倾斜 1.6° 贴在标题右侧，像贴在墙上的电影海报
  - motion prompt: 无
  - score: none
- **fallback:** 纯排版首屏；无 Banner 时海报卡显示「NOFRAME · 个人数字实验室」字卡

### Scene 2 — 第二幕 · 四扇门   | beat: rising | intensity: 5
- **purpose:** feel: 这里不被栏目框住 / learn: 四个入口：文章、作品、实验室、笔记
- **subject:** 四行超大宋体条目，每行是一个入口
- **layout_family / motion_family:** editorial-columns / entrance-reveal
- **camera:** high-angle overview
- **lighting:** studio（暗场，彩色条目标记）
- **motion:** 行内容用遮罩从下往上揭开，30–80ms 错峰；hover 时该行被类型色填满、文字反白、最新标题滑入
- **transition_in / out:** curtain / wipe-mask
- **scroll_len:** content
- **copy:** H: 「没有栏目，只有四扇门。」 / sub: 「文章、作品、实验室、笔记。想从哪儿进，就从哪儿进。」
  - 文章 JOURNAL —「写下来的想法，才开始有形状。」
  - 作品 WORKS —「从想法到上线，会被长期维护的东西。」
  - 实验室 LAB —「在浏览器里跑起来的实验，欢迎上手。」
  - 笔记 NOTES —「刚弄明白的事，趁热记下。」
- **media:**
  - type: none (type-led) + 实时条数 / 最新标题
  - route: SOURCE（站点 API 真实数据）
  - frame prompt: 无
  - motion prompt: 无
  - score: none
- **fallback:** 四行静态链接列表

### Scene 3 — 第三幕 · 内容引力场（PEAK）   | beat: peak | intensity: 9
- **purpose:** feel: 整个站点是一个活的、可触碰的场 / learn: 每个物件都是真实内容，可以点进去
- **subject:** 现有 3D 内容索引（文章二十面体 / 作品立方体 / 实验环面纽结）
- **layout_family / motion_family:** pinned-canvas / scroll-scrub
- **camera:** orbital（可拖动视角）+ 随滚动缓慢推近
- **lighting:** studio black + 三色 practical lights（acid / ember / teal）
- **motion:** 容器 pin 约 300vh；滚动时画面从 88% 的带框「窗口」展开到全屏，3D 世界旋转、镜头推近，底部索引条常驻；对象可 hover / 点击
- **transition_in / out:** letterbox / wipe-mask
- **scroll_len:** 300vh（移动端缩短到 180vh，解除 pin 时退回普通高度）
- **copy:** H: 「所有东西，被放进同一张图。」 / sub: 「每个物件都是真实内容。拖动视角，或者直接点开一个。」
- **media:**
  - type: live 3D scene（现有 Three.js 组件）
  - route: 复用 `HomeSpatialScene.vue`，不生成新资产；在其滚动进度读取最近的 `[data-scene-travel]` 外层容器，从而支持 pinned 滚动
  - frame prompt: 不改材质：文章 `IcosahedronGeometry(0.5,1)`、作品 `BoxGeometry`、实验 `TorusKnotGeometry`；深色 acid `0xc8ff2e` / ember `0xff5c28` / teal `0x1fbf9a`，浅色 `0x5c7600` / `0xbe3e16` / `0x14b299`；地板网格 + 420 粒子
  - motion prompt: 无视频；运动由 Three.js 渲染循环 + 滚动进度驱动
  - score: none
- **fallback:** 现有 `HomeSpatialFallback.vue`（可点击的内容列表）+ 降级文案

### Scene 4 — 第四幕 · 写下的，做过的   | beat: proof | intensity: 6
- **purpose:** feel: 这里真的有东西 / learn: 最新文章、精选作品与实验室
- **subject:** 纸面编辑跨页：一篇主推文章 + 三篇列表 + 作品/实验条
- **layout_family / motion_family:** split-asymmetric / entrance-reveal
- **camera:** macro（封面裁切）+ eye-level（文字）
- **lighting:** paper-flat（固定亮纸面，暗色主题下像翻到一页校样）
- **motion:** 标题按行遮罩上移；封面从 1.06 回落到 1；错峰 40–70ms
- **transition_in / out:** depth-parallax / cut
- **scroll_len:** content
- **copy:** H: 「写下来的，做出来的。」 / sub: 「最新文章、精选作品，还有几项还在玩的实验。」
- **media:**
  - type: still（真实封面 / Banner 图；无图时文字封面占位）
  - route: SOURCE（内容 API 封面），不生成
  - frame prompt: 无
  - motion prompt: 无
  - score: none
- **fallback:** 无封面时用大号首字 + 类型色块作杂志式文字封面

### Scene 5 — 间幕 · 角落里还在发生   | beat: proof | intensity: 3
- **purpose:** feel: 这个站是有人在生活的 / learn: 相册、留言、专栏的最近动态
- **subject:** 三栏账本式近况 + 可切换 tab
- **layout_family / motion_family:** marginal-notes / none（仅 hover / tab，无滚动动效）
- **camera:** high-angle overview
- **lighting:** paper-flat（接第四幕纸面）
- **motion:** 无滚动触发；tab 切换用短淡入（150–220ms）
- **transition_in / out:** cut / cut
- **scroll_len:** content
- **copy:** H: 「角落里还在发生。」 / sub: 「相册、留言、专栏——站点的日常。」
- **media:**
  - type: none (type-led) + 真实数据
  - route: SOURCE（站点 API）
  - frame prompt: 无
  - motion prompt: 无
  - score: none
- **fallback:** 空数据时显示安静的留白句

### Scene 6 — 终幕 · 门一直开着   | beat: door | intensity: 7
- **purpose:** feel: 被邀请 / learn: 怎么联系、下一步去哪
- **subject:** 满幅 acid 色块上的超大宋体标题
- **layout_family / motion_family:** full-bleed-media / kinetic-type
- **camera:** low-angle（仰望）
- **lighting:** 白天硬光（满幅 acid）
- **motion:** 标题随滚动缓慢放大 / 横移，邮箱箭头跟随；滚动结束停稳
- **transition_in / out:** cut / end
- **scroll_len:** content
- **copy:** H: 「有一个想法？ / 一起把它做出来。」（沿用 `home.ctaTitle` + `home.ctaAccent`）/ sub: 「产品、交互实验或一篇长文，都欢迎来信聊聊。」（沿用 `home.ctaDescription`）+ 邮箱链接 + 「了解更多关于我 →」
- **media:**
  - type: none (type-led)
  - route: 无
  - frame prompt: 无
  - motion prompt: 无
  - score: none
- **fallback:** 静态 CTA 面板

## Gate 0 checklist
- [x] exactly one scene with intensity ≥8（Scene 3 = 9）
- [x] no two adjacent scenes share layout family or motion family
- [x] ≤3 distinct motion families across the whole page（kinetic-type / entrance-reveal / scroll-scrub；间幕无滚动动效）
- [x] every scene has real copy and a fallback
- [x] every `media:` block is filled（type-led 场景明确写 none；3D 场景给出对渲染器的镜头/灯光/配色指令）
- [x] storyboard self-reviewed against the one feeling（用户已选「电影感滚动叙事 + NOFRAME 博客首页 + 保留 3D」）
