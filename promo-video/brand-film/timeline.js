/*
 * NOFRAME 品牌宣传片 · 时间线（画面与声音共用的唯一时间源）
 * 120 BPM：一拍 0.5s，一小节 2s，全片 19 小节 = 38s。
 * 所有镜头切点都落在小节线上，元素入场落在拍点上。
 * 浏览器端挂到 window.TL，Node / Python 端读取同一份数值。
 */
(function (root) {
  const T = {
    fps: 30,
    bpm: 120,
    beat: 0.5,
    bar: 2,
    duration: 38,
    scenes: [
      { id: 's1', label: 'TEMPLATE', start: 0, end: 4 },
      { id: 's2', label: 'BRAND', start: 4, end: 10 },
      { id: 's3', label: 'CONTENT', start: 10, end: 16 },
      { id: 's4', label: 'STUDIO', start: 16, end: 20 },
      { id: 's5', label: 'SOCIAL', start: 20, end: 24 },
      { id: 's6', label: 'ASK', start: 24, end: 28 },
      { id: 's7', label: 'ADMIN', start: 28, end: 32 },
      { id: 's8', label: 'NOFRAME', start: 32, end: 38 }
    ],
    cues: {
      lead: 0.25, // 「长着同一张脸」入场
      labels: [1.0, 1.5, 2.0], // 文章列表 / 侧边栏 / 分页
      slice: 2.75, // 一刀切开模板
      split: 2.95, // 两半分开，露出 NOFRAME 的世界
      hit: 4.0, // 品牌标题入场
      dot: 4.5, // 标题句点
      frameBreak: 5.0, // 外框被打破
      focus: [5.5, 6.0, 6.5, 7.0], // 写代码 / 做设计 / 跑实验 / 记笔记
      desc: 7.5,
      cta: 8.0,
      cards: [10.5, 11.0, 11.5, 12.0], // 文章 / 作品 / 实验室 / 笔记
      chips: [12.5, 12.75, 13.0],
      cardFocus: [13.5, 14.0, 14.5, 15.0], // 四张卡片依次点亮
      typeStart: 16.5,
      typeEnd: 18.4,
      pipe: [16.5, 17.5, 18.5], // 草稿 → 审核 → 发布
      bubbles: [20.5, 21.0, 21.5, 22.0],
      receipt: 22.5,
      toast: 23.0,
      askType: [24.3, 25.2],
      answer: 25.5,
      answerEnd: 26.5,
      sources: [26.75, 27.0, 27.25],
      foot: 27.5,
      tiles: [28.5, 29.0, 29.5, 30.0],
      end: 32.0,
      endEmber: 32.5,
      word: 32.75,
      tagline: 33.5,
      url: 34.0,
      stack: 34.5,
      fadeOut: 37.5
    }
  };
  if (typeof module !== 'undefined' && module.exports) module.exports = T;
  else root.TL = T;
})(typeof window !== 'undefined' ? window : globalThis);
