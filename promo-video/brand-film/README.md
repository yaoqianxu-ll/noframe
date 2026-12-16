# NOFRAME 品牌宣传片

成片：[`out/NOFRAME_品牌宣传片_38s.mp4`](out/NOFRAME_品牌宣传片_38s.mp4)（1920×1080 · 30fps · 38s · H.264 + AAC）

画面全部由 `film.html` 逐帧绘制，**没有使用项目里的任何图片**（`docs/images`、`design/app-icon` 等都没有引用），
界面是示意动画，不是实际截图；配乐与音效由 `make_audio.py` 纯合成，无人声、无采样。

## 分镜

120 BPM，一小节 2 秒，镜头切点都落在小节线上。

| 时间 | 镜头 | 画面 | 文案 |
| --- | --- | --- | --- |
| 0–4s | 01 TEMPLATE | 灰暗的通用博客模板，被一刀切开并滑出画面 | 大多数个人博客，长着同一张脸 |
| 4–10s | 02 BRAND | 「打破框架」入场，外框被打破，品牌标记出现 | 写代码 · 做设计 · 跑实验 · 记笔记 |
| 10–16s | 03 CONTENT | 四张内容卡片依次入场并点亮 | 四种内容，同一套标签与搜索 |
| 16–20s | 04 STUDIO | 左侧文案，右侧编辑器逐字打字并实时预览，流程点亮 | 打开浏览器，就能写完 |
| 20–24s | 05 SOCIAL | 聊天气泡弹出、已读回执、通知 | 让想法，继续发生 |
| 24–28s | 06 ASK | 提问、回答逐字出现、引用来源 | 问一句，站点来回答 |
| 28–32s | 07 ADMIN | 四块数据面板依次入场 | 一个人，也能好好运营 |
| 32–38s | 08 NOFRAME | 取景框四角归位，右上角换成橙色碎片，品牌名与站点 | NOFRAME · 个人数字实验室 |

时间点的唯一来源是 `timeline.js`，画面（`film.js`）与声音（`make_audio.py`）都读它。

## 重新生成

```bash
python3 make_audio.py                                   # build/soundtrack.wav
node render.mjs --workers=4                             # build/frames/*.png（1140 帧，约 2 分钟）
swift encode.swift build/frames 30 build/soundtrack.wav out/NOFRAME_品牌宣传片_38s.mp4
swift probe.swift out/NOFRAME_品牌宣传片_38s.mp4        # 核对时长、分辨率、帧数、音轨
```

`build/` 是中间产物（约 1.2GB 的 PNG 序列），可以随时删掉。

调试用：

```bash
node preview.mjs 9.0 12.4 27.6 --scale=1   # 导出指定时间点的静帧到 build/preview
node sheet.mjs --name=flow 3.0 3.3 3.6     # 多个时间点拼成一张接触表
```

## 依赖

- Node.js + `playwright-core`（脚本会优先用本目录的 `node_modules`，否则借用 `noframe-web/node_modules`）
- Python 3 + `numpy`
- Swift 5.9+ / macOS 13+（`encode.swift`、`probe.swift` 走系统 AVFoundation，不需要 ffmpeg）
- 字体：中文用系统的苹方（PingFang SC），英文与数字用 `assets/fonts/` 里的 Space Grotesk、JetBrains Mono（均为 SIL OFL 1.1，许可文本同目录）

## 改动入口

- 改文案：搜 `film.js` 里的字符串，或 `film.css` 里的 `.left` / `.card` 样式
- 改节奏：`timeline.js` 的 `scenes` 与 `cues`（声音会跟着变）
- 改配色：`film.css` 顶部的 CSS 变量（与前台 `src/styles/main.css` 的设计 Token 一致）

## 发布前

- 画面右下角标了「界面为示意动画 · 非实际截图」，如果平台有「虚构演示」类声明要求，按平台规则勾选。
- 文案里的功能点均来自 `README.md` 与 `docs/`（检索方案、实时聊天、站内问答、后台等），新增功能点前请先对照文档核对。
- 片中检索示例把 `docs/search-plan.md` 的降级条件概括为「不可用时回退 MySQL」，原文是「Elasticsearch 不可用时自动回退 MySQL」。
- 配乐为本地合成的原创内容；如要换曲，请使用平台曲库或确认授权。
