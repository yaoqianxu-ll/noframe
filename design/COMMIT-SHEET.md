# COMMIT-SHEET — NOFRAME 首页重设计

## 1. Peak / Signature
第三幕「内容引力场」：现有 3D 内容索引（文章 = 二十面体、作品 = 立方体、实验 = 环面纽结）被装进一个 300vh 的 pinned 舞台——随滚动从 88% 的带框窗口展开到全屏，3D 世界旋转推近，每个物件都是真实内容，可拖动视角、可点击进入。它不是首屏装饰，而是整部片子的高潮。
> 旧版把 3D 场景放在首屏右侧当「视觉」，新片让它占满银幕、成为观众会向朋友描述的那一幕。

## 2. Color
- 主色：acid green `oklch(0.89 0.26 126)`（取自品牌 #C8FF2E），tier: **committed**——acid 是放映机的光：终幕满幅铺开、hover 填色、3D 里的文章节点。
- 类型色：ember `oklch(0.68 0.22 35)`（作品）、teal `oklch(0.68 0.12 174)`（实验），只承担内容类型编码，与 3D 场景材质一致。
- 为什么不是 lavender、不是 cream：品牌本来就是荧光绿 + 墨黑的工作室气质；纸面段用 chroma≈0 的冷调校样纸（`#f4f2ec`，不是暖米色）。
- **背景亮度：** 暗色主题的「放映厅」段 L≈0.18，但第四 / 间幕是固定纸面 L≈0.93，终幕是 acid L≈0.89，整页平均 L 目标 ≈ 0.35（暗色）/ ≈ 0.78（亮色）。亮色主题整页纸面 L≈0.93。页面在「黑场放映」与「亮纸校样」之间交替，不做整页 near-black 的“高级感”。

## 3. Type
- display：**Noto Serif SC**（700 / 900，中文宋体）+ Space Grotesk 700（拉丁 / 数字）
- text：**Space Grotesk** + PingFang SC（备用 Microsoft YaHei）
- 对比轴：高对比中文宋体 × 中性 grotesque。Inter 被否掉——它是 2024–26 的 AI 默认；JetBrains Mono 也不做角落小标签（site header 原有样式保留，但首页正文不再用等宽 HUD 字）。
- 为什么：电影标题卡需要宋体的分量和编辑感；技术标签、数据用 Space Grotesk 的小号大写字，不用 mono。

## 4. Grid break
1. 第三幕 3D 舞台突破 1200px 内容栏，全宽铺开，并且随滚动从带框窗口（scale 0.88 + 细边）突破到 100% 全屏。
2. 第四幕主推文章的封面从 7/5 非对称分栏里溢出，压到上一幕的暗场与下一节纸面的分界线上（负 margin 重叠）。
3. 终幕整幅 acid 色块切掉左右留白，edge-to-edge。

## 5. Motion budget
一共 3 个滚动动效家族：
1. **kinetic-type** — 第一幕标题错位 / 终幕超大标题随滚动放大横移
2. **scroll-scrub** — 第三幕 300vh pinned 3D 舞台（展开 + 旋转 + 推近）
3. **entrance-reveal** — 第二幕四扇门、第四幕编辑内容按行遮罩错峰揭示
间幕无滚动动效（仅 hover / tab 短淡入）。其他都不做滚动触发。`prefers-reduced-motion` 时：取消 pin 与 scrub，首屏 / 终幕静止，第三幕改为降级列表或静态 3D，内容全部直接可见。

## 6. Reflex check
a) **第一反射（普通 AI 会做的个人博客 / 作品集首页）：** near-black 底 + 荧光绿辉光 + 巨大「NOFRAME」字标居中 + 跑马灯 + 漂浮 3D 球 + 角落等宽小标签。  
b) **第二反射（刻意躲开 a 会做的）：** 米色编辑风 + 衬线大标题 + 大量留白 + 反科技的极简。  
c) **我们的偏离：** 一部六幕的短片——宋体标题卡、把真实内容做成 pinned 3D 引力场、翻到一页亮纸校样、最后用满幅 acid 的「门一直开着」收尾。保留品牌的 acid 与 3D，但让它们承担叙事，而不是当壁纸。

## 7. House tells broken
1. **near-black by default** → 黑场只是放映厅；第四 / 间幕切到固定亮纸校样（L≈0.93），终幕满幅 acid（L≈0.89），整页平均亮度被拉开。
2. **mono service labels / scroll-instruction counter** → 没有任何等宽角落标签、没有 01/05 计数、没有「SCROLL TO EXPLORE」；幕标用中文「第一幕 … 终幕」，正文标签用 Space Grotesk。
3. **wordmark-as-hero** → 首屏是「打破框架」这句话 + 真实介绍 + 按钮，不是把 NOFRAME 字标放到最大。
4. **glow as depth** → 深度来自 3D 线框几何、scale、遮罩和纸面硬边；辉光只保留在 3D 线框的 emissive 上，不拿来做 CSS 大面积发光。
