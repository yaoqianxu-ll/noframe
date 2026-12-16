/*
 * NOFRAME 品牌宣传片 · 逐帧渲染脚本
 *
 * 画面是时间 t 的纯函数：window.renderAt(t) 把所有元素的内联样式写到 t 时刻的状态，
 * 不依赖 requestAnimationFrame / CSS 动画 / 随机数，所以同一 t 永远渲染出同一帧。
 * render.mjs 用无头 Chromium 逐帧调用 renderAt 并截图。
 */
(function () {
  'use strict';
  const T = window.TL;
  const C = T.cues;
  const W = 1920;
  const H = 1080;
  const stage = document.getElementById('stage');
  const $ = (s, r = document) => r.querySelector(s);
  const $$ = (s, r = document) => Array.from(r.querySelectorAll(s));

  // ---------- 工具 ----------
  const clamp = (x, a = 0, b = 1) => Math.min(b, Math.max(a, x));
  const prog = (t, a, b) => clamp((t - a) / (b - a));
  const lerp = (a, b, p) => a + (b - a) * p;
  const out3 = p => 1 - Math.pow(1 - p, 3);
  const out5 = p => 1 - Math.pow(1 - p, 5);
  const in3 = p => p * p * p;
  const io3 = p => (p < 0.5 ? 4 * p * p * p : 1 - Math.pow(-2 * p + 2, 3) / 2);
  const back = (p, s = 1.70158) => 1 + (s + 1) * Math.pow(p - 1, 3) + s * Math.pow(p - 1, 2);
  const expo = p => (p >= 1 ? 1 : 1 - Math.pow(2, -10 * p));
  const bump = (t, a, len) => {
    // 0 → 1 → 0 的一次脉冲：a 处开始，len 秒后结束
    const p = prog(t, a, a + len);
    return p <= 0 || p >= 1 ? 0 : Math.sin(p * Math.PI);
  };
  const rnd = i => {
    const x = Math.sin(i * 127.1 + 311.7) * 43758.5453;
    return x - Math.floor(x);
  };
  const el = (tag, cls, html, parent) => {
    const e = document.createElement(tag);
    if (cls) e.className = cls;
    if (html != null) e.innerHTML = html;
    (parent || stage).appendChild(e);
    return e;
  };
  const show = (e, on) => {
    const v = on ? 'block' : 'none';
    if (e.style.display !== v) e.style.display = v;
  };
  const css = (e, o) => {
    for (const k in o) e.style[k] = o[k];
  };
  const fade = (e, p, dy = 0) => {
    e.style.opacity = p.toFixed(3);
    if (dy) e.style.transform = `translate3d(0,${((1 - p) * dy).toFixed(2)}px,0)`;
  };
  const maskRise = (e, p, dx = 0) => {
    e.style.transform = `translate3d(${dx.toFixed(2)}px,${((1 - p) * 100).toFixed(2)}%,0)`;
  };
  const pop = (e, p, from = 0.6, s = 2) => {
    e.style.opacity = clamp(p * 2.5).toFixed(3);
    e.style.transform = `scale(${lerp(from, 1, back(p, s)).toFixed(4)})`;
  };
  const fx = n => n.toFixed(2);
  // 编辑器源码区的字宽（等宽字体 + 中文回退），用来放光标
  const measureCtx = document.createElement('canvas').getContext('2d');
  measureCtx.font = '20px "JetBrains Mono", "PingFang SC", "Hiragino Sans GB", monospace';
  const textWidth = str => measureCtx.measureText(str).width;

  const MARK = `<svg viewBox="0 0 64 64" width="100%" height="100%">
    <rect x="0.5" y="0.5" width="63" height="63" rx="13" fill="#0B0B0C" stroke="rgba(242,239,233,0.16)" stroke-width="0.5"/>
    <g class="mk-br" fill="#F2EFE9"><path d="M6.5 15.0V6.5H15.0V9.7H9.7V15.0Z"/><path d="M6.5 49.0V57.5H15.0V54.3H9.7V49.0Z"/><path d="M57.5 49.0V57.5H49.0V54.3H54.3V49.0Z"/></g>
    <path class="mk-em" d="M56.464 14.937L57.5 6.5L49.063 5.464L48.649 8.839L53.711 9.460L53.089 14.522Z" fill="#FF5C28"/>
    <path class="mk-n" d="M17.397142857142857 51.0V13.0H31.02285714285714L38.56857142857143 46.114285714285714H39.54571428571428V13.0H46.60285714285715V51.0H32.97714285714285L25.43142857142857 17.885714285714286H24.454285714285714V51.0Z" fill="#C8FF2E"/>
  </svg>`;
  const ARROW = `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.6" stroke-linecap="round" stroke-linejoin="round"><path d="M7 17L17 7"/><path d="M8 7h9v9"/></svg>`;

  // ---------- 背景：网格 + 两团光 ----------
  const bg = el('div');
  bg.id = 'bg';
  const cv = el('canvas', null, null, bg);
  cv.width = W;
  cv.height = H;
  const ctx = cv.getContext('2d');
  const a1 = el('div', 'aura a1', null, bg);
  const a2 = el('div', 'aura a2', null, bg);
  el('div', 'vignette', null, bg);

  // 每个场景的光团位置：[a1x, a1y, a1s, a2x, a2y, a2s]
  const AURA = {
    s1: [960, 540, 1.0, 400, 900, 0.9],
    s2: [1400, 436, 1.0, 380, 860, 0.9],
    s3: [960, 760, 1.35, 260, 160, 0.8],
    s4: [1310, 520, 1.15, 260, 320, 0.8],
    s5: [1310, 520, 1.15, 260, 320, 0.8],
    s6: [1310, 520, 1.15, 260, 320, 0.8],
    s7: [1310, 550, 1.2, 260, 320, 0.8],
    s8: [960, 470, 1.3, 960, 1120, 0.95]
  };

  function drawGrid(t) {
    ctx.clearRect(0, 0, W, H);
    const s = 64;
    const off = (t * 9) % s;
    ctx.lineWidth = 1;
    ctx.strokeStyle = 'rgba(242,239,233,0.05)';
    ctx.beginPath();
    for (let x = -s + off; x <= W + s; x += s) {
      const px = Math.round(x) + 0.5;
      ctx.moveTo(px, 0);
      ctx.lineTo(px, H);
    }
    for (let y = -s + off * 0.5; y <= H + s; y += s) {
      const py = Math.round(y) + 0.5;
      ctx.moveTo(0, py);
      ctx.lineTo(W, py);
    }
    ctx.stroke();
  }

  function updateBg(t) {
    drawGrid(t);
    let idx = 0;
    for (let i = 0; i < T.scenes.length; i++) if (t >= T.scenes[i].start) idx = i;
    const cur = AURA[T.scenes[idx].id];
    const prev = AURA[T.scenes[Math.max(0, idx - 1)].id];
    const m = idx === 0 ? 1 : io3(prog(t, T.scenes[idx].start - 0.3, T.scenes[idx].start + 0.7));
    const v = cur.map((c, i) => lerp(prev[i], c, m));
    const dx = 26 * Math.sin(t * 0.37);
    const dy = 18 * Math.cos(t * 0.29);
    a1.style.transform = `translate3d(${(v[0] + dx).toFixed(1)}px,${(v[1] + dy).toFixed(1)}px,0) scale(${v[2].toFixed(3)})`;
    a2.style.transform = `translate3d(${(v[3] - dx * 1.3).toFixed(1)}px,${(v[4] - dy * 1.2).toFixed(1)}px,0) scale(${v[5].toFixed(3)})`;
  }

  // =====================================================================
  // 01 · 模板：大多数个人博客长着同一张脸
  // =====================================================================
  const S1 = (() => {
    const root = el('div', 'scene');
    root.id = 's1';
    const page = `<div class="tpl">
      <div class="t1">MY BLOG / 我的博客</div>
      <div class="lead">大多数个人博客，长着同一张脸</div>
      <div class="win">
        <div class="bar"><i></i><i></i><i></i><span>myblog.example</span></div>
        <div class="main">
          <div class="site-title"></div>
          ${[0, 1, 2, 3].map(() => `<div class="row"><b class="a"></b><b class="b"></b><em></em></div>`).join('')}
          <div class="pager">${[0, 1, 2, 3, 4].map(i => `<i class="${i === 0 ? 'on' : ''}"></i>`).join('')}</div>
        </div>
        <div class="side">
          <div class="about"><u></u><b></b><b class="s"></b></div>
          <div class="cats"><b></b><b></b><b></b><b></b></div>
          <div class="tags">${[64, 92, 48, 80, 56].map(w => `<i style="width:${w}px"></i>`).join('')}</div>
        </div>
      </div>
      <div class="tg tg1">文章列表<span class="ln"></span><span class="dt"></span></div>
      <div class="tg tg2">侧边栏<span class="ln"></span><span class="dt"></span></div>
      <div class="tg tg3">分页<span class="ln"></span><span class="dt"></span></div>
    </div>`;
    root.innerHTML = `<div class="half top">${page}</div><div class="half bot">${page}</div><div id="slice"></div>`;
    const tops = $$('.half.top .tpl', root);
    const bots = $$('.half.bot .tpl', root);
    return {
      root,
      top: $('.half.top', root),
      bot: $('.half.bot', root),
      leads: [$(`.lead`, tops[0]), $(`.lead`, bots[0])],
      wins: [$(`.win`, tops[0]), $(`.win`, bots[0])],
      tgs: [0, 1, 2].map(i => [
        $$(`.tg${i + 1}`, tops[0])[0],
        $$(`.tg${i + 1}`, bots[0])[0]
      ]),
      slice: $('#slice', root)
    };
  })();

  function updateS1(t) {
    show(S1.root, t < 4);
    if (t >= 4) return;
    const lead = out3(prog(t, C.lead, C.lead + 0.55));
    const push = lerp(1.035, 1, out3(prog(t, 0, 2.9)));
    for (const e of S1.leads) fade(e, lead, 22);
    for (const e of S1.wins) e.style.transform = `scale(${push.toFixed(4)})`;
    S1.tgs.forEach((pair, i) => {
      const a = C.labels[i];
      const tp = out3(prog(t, a, a + 0.3));
      const lp = out3(prog(t, a + 0.12, a + 0.42));
      const dp = prog(t, a + 0.34, a + 0.56);
      for (const g of pair) {
        g.style.opacity = tp.toFixed(3);
        g.style.transform = `translate3d(0,${((1 - tp) * 14).toFixed(2)}px,0)`;
        $('.ln', g).style.transform = `scaleX(${lp.toFixed(4)})`;
        const d = $('.dt', g);
        d.style.opacity = dp > 0 ? 1 : 0;
        d.style.transform = `scale(${dp > 0 ? back(dp, 2.4).toFixed(4) : 0})`;
      }
    });
    // 一刀切开
    const sp = prog(t, C.slice, C.slice + 0.2);
    const so = 1 - prog(t, C.split + 0.1, C.split + 0.55);
    S1.slice.style.opacity = (sp > 0 ? so : 0).toFixed(3);
    S1.slice.style.transform = `rotate(-15.71deg) scaleX(${out3(sp).toFixed(4)})`;
    // 两半分开，露出 NOFRAME 的世界
    const d = 980 * io3(prog(t, C.split, C.split + 0.95));
    S1.top.style.transform = `translate3d(${(-0.2706 * d).toFixed(2)}px,${(-0.9627 * d).toFixed(2)}px,0)`;
    S1.bot.style.transform = `translate3d(${(0.2706 * d).toFixed(2)}px,${(0.9627 * d).toFixed(2)}px,0)`;
  }

  // =====================================================================
  // 02 · 品牌：打破框架
  // =====================================================================
  const S2 = (() => {
    const root = el('div', 'scene');
    root.id = 's2';
    const segH = [60, 90, 50, 110, 70, 100, 40, 62];
    let sy = 146;
    const segs = segH
      .map(h => {
        const e = `<i class="fr-seg" style="top:${sy}px;height:${h}px"></i>`;
        sy += h;
        return e;
      })
      .join('');
    root.innerHTML = `
      <div class="s2-glow"></div>
      <div class="s2-rings"><i></i><i></i><i></i></div>
      <i class="orb orb-a"></i><i class="orb orb-b"></i>
      <div class="mk-pulse"></div>
      <div class="s2-mark">${MARK}</div>
      <div class="s2-cap">DESIGNING THE UNKNOWN</div>
      <div class="s2-eyebrow eyebrow">NOFRAME / PERSONAL DIGITAL LAB</div>
      <div class="fr t"></div><div class="fr r"></div><div class="fr b"></div><div class="fr l"></div>
      ${segs}
      <i class="brk-ring"></i><i class="brk-ring"></i>
      <h1 class="s2-title">
        <span class="ln"><span class="in l1">打破</span></span>
        <span class="ln"><span class="in out l2">框架<i class="dot">.</i></span></span>
      </h1>
      <i class="dot-ring"></i>
      <div class="s2-focus"><b><i></i>FOCUS</b>${['写代码', '做设计', '跑实验', '记笔记'].map(w => `<span>${w}</span>`).join('')}<u class="caret"></u></div>
      <p class="s2-desc">在<b>代码</b>、<b>设计</b>与<b>实验</b>之间，构建一个不设边界的数字世界。</p>
      <div class="s2-cta"><div class="btn"><span>进入 Journal</span>${ARROW}</div><span class="ghost">浏览作品</span></div>`;
    const rings = $$('.s2-rings i', root);
    [700, 900, 1120].forEach((d, i) => {
      rings[i].style.width = rings[i].style.height = d + 'px';
      rings[i].style.margin = `${-d / 2}px 0 0 ${-d / 2}px`;
    });
    return {
      root,
      eyebrow: $('.s2-eyebrow', root),
      l1: $('.l1', root),
      l2: $('.l2', root),
      dot: $('.dot', root),
      dotRing: $('.dot-ring', root),
      fr: { t: $('.fr.t', root), r: $('.fr.r', root), b: $('.fr.b', root), l: $('.fr.l', root) },
      segs: $$('.fr-seg', root),
      brk: $$('.brk-ring', root),
      glow: $('.s2-glow', root),
      rings,
      orbs: [$('.orb-a', root), $('.orb-b', root)],
      pulse: $('.mk-pulse', root),
      mark: $('.s2-mark', root),
      mkBr: $('.mk-br', root),
      mkEm: $('.mk-em', root),
      mkN: $('.mk-n', root),
      cap: $('.s2-cap', root),
      focus: $('.s2-focus', root),
      focusLabel: $('.s2-focus b', root),
      words: $$('.s2-focus span', root),
      caret: $('.s2-focus .caret', root),
      desc: $('.s2-desc', root),
      cta: $('.s2-cta', root),
      btn: $('.btn', root),
      btnArrow: $('.btn svg', root),
      ghost: $('.ghost', root),
      dotX: 0,
      dotY: 0
    };
  })();

  function updateS2(t) {
    const on = t >= 2.5 && t < 10.35;
    show(S2.root, on);
    if (!on) return;
    fade(S2.eyebrow, out3(prog(t, C.hit, C.hit + 0.45)), 16);
    const p1 = expo(prog(t, C.hit, C.hit + 0.6));
    const p2 = expo(prog(t, C.hit + 0.18, C.hit + 0.78));
    const shift = 176 * out5(prog(t, C.frameBreak, C.frameBreak + 0.6));
    maskRise(S2.l1, p1);
    maskRise(S2.l2, p2, shift);

    // 框架：顺时针画出，然后被从右侧打破
    const b = out3(prog(t, C.frameBreak, C.frameBreak + 0.6));
    const ft = out3(prog(t, C.hit + 0.05, C.hit + 0.6));
    const fr = out3(prog(t, C.hit + 0.3, C.hit + 0.8));
    const fb = out3(prog(t, C.hit + 0.5, C.hit + 0.95));
    const fl = out3(prog(t, C.hit + 0.7, C.hit + 1.0));
    S2.fr.t.style.transform = `scaleX(${(ft * (1 - 0.4 * b)).toFixed(4)})`;
    S2.fr.b.style.transform = `scaleX(${(fb * (1 - 0.4 * b)).toFixed(4)})`;
    S2.fr.b.style.transformOrigin = '100% 50%';
    S2.fr.l.style.transform = `scaleY(${fl.toFixed(4)})`;
    S2.fr.l.style.transformOrigin = '50% 100%';
    S2.fr.l.style.opacity = (1 - 0.45 * b).toFixed(3);
    S2.fr.r.style.transform = `scaleY(${fr.toFixed(4)})`;
    show(S2.fr.r, t < C.frameBreak);
    S2.segs.forEach((e, i) => {
      const p = prog(t, C.frameBreak + rnd(i) * 0.05, C.frameBreak + 0.5 + rnd(i + 5) * 0.3);
      const e3 = out3(p);
      css(e, {
        opacity: t < C.frameBreak ? 0 : (1 - p).toFixed(3),
        transform: `translate3d(${((240 + 420 * rnd(i + 10)) * e3).toFixed(1)}px,${((rnd(i + 20) - 0.5) * 300 * e3).toFixed(1)}px,0) rotate(${((rnd(i + 30) - 0.5) * 260 * e3).toFixed(1)}deg)`
      });
    });
    S2.brk.forEach((e, i) => {
      const p = prog(t, C.frameBreak + i * 0.09, C.frameBreak + 0.75 + i * 0.09);
      css(e, { opacity: (p > 0 && p < 1 ? (1 - p) * 0.7 : 0).toFixed(3), transform: `translate(-50%,-50%) scale(${(0.3 + 3.4 * out3(p)).toFixed(3)})` });
    });

    // 句点
    const dp = prog(t, C.dot, C.dot + 0.36);
    S2.dot.style.transform = `scale(${dp > 0 ? back(dp, 3).toFixed(4) : 0})`;
    const rp = prog(t, C.dot, C.dot + 0.65);
    css(S2.dotRing, {
      left: S2.dotX + 'px',
      top: S2.dotY + 'px',
      opacity: (rp > 0 && rp < 1 ? (1 - rp) * 0.9 : 0).toFixed(3),
      transform: `translate(-50%,-50%) scale(${(0.2 + 2.4 * out3(rp)).toFixed(3)})`
    });

    // 右侧：品牌标记 + 同心环
    const mp = prog(t, C.hit, C.hit + 0.7);
    const breathe = 1 + 0.012 * Math.sin(t * 1.3);
    css(S2.mark, { opacity: out3(prog(t, C.hit, C.hit + 0.35)).toFixed(3), transform: `scale(${(lerp(0.72, 1, back(mp, 1.3)) * breathe).toFixed(4)})` });
    css(S2.mkBr, { opacity: out3(prog(t, C.hit + 0.1, C.hit + 0.55)).toFixed(3), transform: `scale(${lerp(1.5, 1, out3(prog(t, C.hit + 0.1, C.hit + 0.7))).toFixed(4)})` });
    css(S2.mkN, { opacity: out3(prog(t, C.hit + 0.2, C.hit + 0.6)).toFixed(3), transform: `translateY(${lerp(26, 0, out5(prog(t, C.hit + 0.2, C.hit + 0.85))).toFixed(2)}px)` });
    const ep = prog(t, C.dot, C.dot + 0.42);
    css(S2.mkEm, { opacity: ep > 0 ? 1 : 0, transform: `rotate(${lerp(-140, 0, out3(ep)).toFixed(1)}deg) scale(${ep > 0 ? back(ep, 2.4).toFixed(4) : 0})` });
    const pp = prog(t, C.frameBreak, C.frameBreak + 0.9);
    css(S2.pulse, { opacity: (pp > 0 && pp < 1 ? (1 - pp) * 0.6 : 0).toFixed(3), transform: `translate(-50%,-50%) scale(${lerp(1, 2.1, out3(pp)).toFixed(3)})` });
    const ro = out3(prog(t, C.hit + 0.3, C.hit + 1.0));
    const kick = 0.07 * out3(prog(t, C.frameBreak, C.frameBreak + 0.8));
    S2.rings.forEach((e, i) => {
      css(e, { opacity: (ro * (0.95 - i * 0.22)).toFixed(3), transform: `scale(${(1 + 0.03 * Math.sin(t * 0.9 + i * 2.1) + kick * (1 + i * 0.3)).toFixed(4)})` });
    });
    css(S2.glow, { opacity: (0.75 + 0.25 * Math.sin(t * 1.1)).toFixed(3) });
    const angA = t * 0.7 + 0.6;
    const angB = -t * 0.48 + 2.4;
    css(S2.orbs[0], { opacity: ro.toFixed(3), transform: `translate3d(${(1400 + (350 + 26 * kick * 10) * Math.cos(angA)).toFixed(1)}px,${(436 + (350 + 26 * kick * 10) * Math.sin(angA)).toFixed(1)}px,0)` });
    css(S2.orbs[1], { opacity: (ro * 0.9).toFixed(3), transform: `translate3d(${(1400 + 450 * Math.cos(angB)).toFixed(1)}px,${(436 + 450 * Math.sin(angB)).toFixed(1)}px,0)` });
    fade(S2.cap, out3(prog(t, C.frameBreak, C.frameBreak + 0.5)), 12);

    // FOCUS：写代码 / 做设计 / 跑实验 / 记笔记
    fade(S2.focusLabel, out3(prog(t, C.focus[0] - 0.25, C.focus[0] + 0.1)), 0);
    const all = out3(prog(t, C.desc - 0.1, C.desc + 0.3));
    let caretX = 0;
    let caretOn = false;
    S2.words.forEach((e, i) => {
      const a = C.focus[i];
      const next = i < 3 ? C.focus[i + 1] : C.desc;
      const p = prog(t, a, a + 0.42);
      const active = t >= a && t < next;
      const typed = p >= 1;
      let o = 0;
      if (t >= a) o = typed ? lerp(0.42, 1, all) : 1;
      if (active && !typed) o = 1;
      e.style.opacity = o.toFixed(3);
      e.style.clipPath = `inset(0 ${((1 - p) * 100).toFixed(2)}% 0 0)`;
      if (active) {
        caretX = e.offsetLeft + e.offsetWidth * p + 6;
        caretOn = !typed || Math.floor(t * 4) % 2 === 0;
      }
    });
    css(S2.caret, { opacity: caretOn && t >= C.focus[0] && t < C.desc ? 1 : 0, transform: `translate3d(${caretX.toFixed(1)}px,0,0)` });
    fade(S2.desc, out3(prog(t, C.desc, C.desc + 0.5)), 20);
    const bp = prog(t, C.cta, C.cta + 0.42);
    pop(S2.btn, bp, 0.7, 2.2);
    const nudge = bump(t, C.cta + 0.5, 0.5);
    S2.btnArrow.style.transform = `translate(${(5 * nudge).toFixed(2)}px,${(-5 * nudge).toFixed(2)}px)`;
    fade(S2.ghost, out3(prog(t, C.cta + 0.2, C.cta + 0.6)), 0);
  }

  // =====================================================================
  // 03 · 内容：文章 / 作品 / 实验室 / 笔记
  // =====================================================================
  const CARD_X = [110, 540, 970, 1400];
  const NODES = [
    [78, 122, 15],
    [170, 58, 10],
    [176, 178, 10],
    [268, 112, 17],
    [302, 190, 9],
    [104, 196, 9]
  ];
  const LINKS = [
    [0, 1],
    [0, 2],
    [1, 3],
    [2, 3],
    [3, 4],
    [2, 5]
  ];
  const S3 = (() => {
    const root = el('div', 'scene');
    root.id = 's3';
    const cards = [
      { no: '01', en: 'JOURNAL', zh: '文章', verb: '写下来', desc: 'Markdown 写作，代码高亮、目录与阅读进度', vis: 'v-journal' },
      { no: '02', en: 'WORKS', zh: '作品', verb: '做出来', desc: '项目与作品展示，封面与标签', vis: 'v-works' },
      { no: '03', en: 'LAB', zh: '实验室', verb: '试出来', desc: '实验与 Demo，记录过程和结论', vis: 'v-lab' },
      { no: '04', en: 'NOTES', zh: '笔记', verb: '连起来', desc: '双向链接，知识图谱一目了然', vis: 'v-notes' }
    ];
    const vis = {
      'v-journal': `<b class="t"></b><b class="a"></b><b class="b"></b><div class="code"><i></i><i></i><i></i><u></u></div><div class="bar"></div>`,
      'v-works': `<svg width="350" height="240" viewBox="0 0 350 240">
        <rect x="24" y="22" width="302" height="196" rx="12" fill="#131316" stroke="rgba(242,239,233,.08)"/>
        <circle class="w1" cx="112" cy="120" r="58" fill="#C8FF2E"/>
        <rect class="w2" x="198" y="70" width="100" height="100" rx="14" fill="none" stroke="#F2EFE9" stroke-width="3"/>
        <rect class="w3" x="216" y="92" width="64" height="13" rx="6.5" fill="#F2EFE9"/>
        <rect class="w4" x="216" y="116" width="42" height="13" rx="6.5" fill="rgba(242,239,233,.4)"/>
        <path class="w5" d="M58 184 H292" stroke="#FF5C28" stroke-width="4" stroke-linecap="round" pathLength="1" stroke-dasharray="1" stroke-dashoffset="1"/>
      </svg>`,
      'v-lab': `<svg width="350" height="240" viewBox="0 0 350 240">
        <path d="M24 120 H326" stroke="rgba(242,239,233,.12)" stroke-width="1"/>
        <path class="wv2" fill="none" stroke="#FF5C28" stroke-width="3" stroke-linecap="round" stroke-linejoin="round" opacity=".75"/>
        <path class="wv1" fill="none" stroke="#C8FF2E" stroke-width="4" stroke-linecap="round" stroke-linejoin="round"/>
      </svg>`,
      'v-notes': `<svg width="350" height="240" viewBox="0 0 350 240">
        <g class="lk" stroke="rgba(242,239,233,.34)" stroke-width="2" stroke-linecap="round">${LINKS.map(() => `<line/>`).join('')}</g>
        ${NODES.map((n, i) => `<circle class="nd" cx="${n[0]}" cy="${n[1]}" r="${n[2]}" fill="${i === 3 ? '#C8FF2E' : i === 0 ? '#F2EFE9' : '#3A3A40'}" stroke="#0d0d0f" stroke-width="3"/>`).join('')}
      </svg>`
    };
    root.innerHTML = `
      <div class="s3-eyebrow eyebrow">CONTENT MATRIX / 内容矩阵</div>
      <h1 class="s3-h1"><span class="ln"><span>四种内容，</span></span><span class="ln"><span>同一套标签与搜索</span></span></h1>
      <p class="s3-sub">文章 · 作品 · 实验室 · 笔记，各自独立，又彼此相连</p>
      <div class="s3-chips">${['共享标签', '全站检索', '双向链接'].map(c => `<div class="chip"><i></i>${c}</div>`).join('')}</div>
      ${cards
        .map(
          (c, i) => `<div class="card" style="left:${CARD_X[i]}px">
          <span class="no">${c.no}</span><span class="en">${c.en}</span>
          <div class="vis ${c.vis}">${vis[c.vis]}</div>
          <h3>${c.zh}<em>${c.verb}</em></h3><p>${c.desc}</p></div>`
        )
        .join('')}`;
    return {
      root,
      eyebrow: $('.s3-eyebrow', root),
      h1: $$('.s3-h1 .ln > span', root),
      sub: $('.s3-sub', root),
      chips: $$('.chip', root),
      cards: $$('.card', root),
      j: { t: $('.v-journal .t', root), a: $('.v-journal .a', root), b: $('.v-journal .b', root), code: $$('.v-journal .code i', root), caret: $('.v-journal .code u', root), bar: $('.v-journal .bar', root) },
      w: { c: $('.w1', root), sq: $('.w2', root), l1: $('.w3', root), l2: $('.w4', root), em: $('.w5', root) },
      l: { w1: $('.wv1', root), w2: $('.wv2', root) },
      n: { lk: $$('.lk line', root), nd: $$('.nd', root) }
    };
  })();

  function wave(phase, amp, freq, y0) {
    let d = '';
    for (let x = 0; x <= 350; x += 7) {
      const env = Math.sin((x / 350) * Math.PI);
      const y = y0 + Math.sin(x * freq + phase) * amp * env;
      d += (x ? 'L' : 'M') + x + ' ' + y.toFixed(1);
    }
    return d;
  }

  function updateS3(t) {
    const on = t >= 9.75 && t < 16.35;
    show(S3.root, on);
    if (!on) return;
    fade(S3.eyebrow, out3(prog(t, 10.05, 10.45)), 16);
    maskRise(S3.h1[0], expo(prog(t, 10.1, 10.7)));
    maskRise(S3.h1[1], expo(prog(t, 10.22, 10.82)));
    fade(S3.sub, out3(prog(t, 10.45, 10.9)), 18);

    S3.cards.forEach((e, i) => {
      const a = C.cards[i];
      const cp = expo(prog(t, a, a + 0.7));
      const f = bump(t, C.cardFocus[i], 0.56);
      css(e, {
        opacity: out3(prog(t, a, a + 0.3)).toFixed(3),
        transform: `translate3d(0,${((1 - cp) * 90 - 14 * f).toFixed(2)}px,0) scale(${lerp(0.95, 1, cp).toFixed(4)})`,
        borderColor: `rgba(${lerp(242, 200, f).toFixed(0)},${lerp(239, 255, f).toFixed(0)},${lerp(233, 46, f).toFixed(0)},${lerp(0.12, 0.95, f).toFixed(3)})`,
        boxShadow: `0 ${(36 * f).toFixed(1)}px ${(90 * f).toFixed(1)}px -34px rgba(200,255,46,${(0.5 * f).toFixed(3)})`
      });
    });

    // 卡片里的微动效
    let u = t - C.cards[0];
    css(S3.j.t, { transform: `scaleX(${out3(prog(u, 0.25, 0.65)).toFixed(4)})` });
    css(S3.j.a, { transform: `scaleX(${out3(prog(u, 0.4, 0.85)).toFixed(4)})` });
    css(S3.j.b, { transform: `scaleX(${out3(prog(u, 0.5, 0.95)).toFixed(4)})` });
    S3.j.code.forEach((e, i) => css(e, { transform: `scaleX(${out3(prog(u, 0.7 + i * 0.15, 1.05 + i * 0.15)).toFixed(4)})` }));
    S3.j.caret.style.opacity = u > 0.7 && u < 3 && Math.floor(t * 2.5) % 2 === 0 ? 1 : 0;
    S3.j.bar.style.width = (8 + 92 * prog(u, 0.3, 5.2)).toFixed(2) + '%';

    u = t - C.cards[1];
    const w1 = prog(u, 0.2, 0.62);
    css(S3.w.c, { opacity: clamp(w1 * 3).toFixed(3), transform: `scale(${w1 > 0 ? back(w1, 2).toFixed(4) : 0})` });
    const w2 = prog(u, 0.35, 0.85);
    css(S3.w.sq, { opacity: out3(prog(u, 0.35, 0.6)).toFixed(3), transform: `rotate(${lerp(-24, 0, out3(w2)).toFixed(2)}deg)` });
    css(S3.w.l1, { transform: `scaleX(${out3(prog(u, 0.55, 0.9)).toFixed(4)})` });
    css(S3.w.l2, { transform: `scaleX(${out3(prog(u, 0.68, 1.0)).toFixed(4)})` });
    S3.w.em.style.strokeDashoffset = (1 - out3(prog(u, 0.75, 1.25))).toFixed(4);

    u = t - C.cards[2];
    const amp = out3(prog(u, 0.2, 0.9));
    S3.l.w1.setAttribute('d', wave(t * 2.4, 50 * amp, 0.034, 120));
    S3.l.w2.setAttribute('d', wave(-t * 1.7 + 1.3, 30 * amp, 0.052, 120));

    u = t - C.cards[3];
    S3.n.lk.forEach((e, j) => {
      const [a, b] = LINKS[j];
      const p = out3(prog(u, 0.3 + j * 0.09, 0.68 + j * 0.09));
      e.setAttribute('x1', NODES[a][0]);
      e.setAttribute('y1', NODES[a][1]);
      e.setAttribute('x2', lerp(NODES[a][0], NODES[b][0], p).toFixed(2));
      e.setAttribute('y2', lerp(NODES[a][1], NODES[b][1], p).toFixed(2));
    });
    S3.n.nd.forEach((e, k) => {
      const p = prog(u, 0.2 + k * 0.08, 0.52 + k * 0.08);
      e.setAttribute('r', (NODES[k][2] * (p > 0 ? back(p, 2.6) : 0)).toFixed(2));
    });

    S3.chips.forEach((e, i) => {
      const a = C.chips[i];
      const cp = prog(t, a, a + 0.42);
      const f = bump(t, 15.0 + i * 0.25, 0.6);
      css(e, {
        opacity: out3(prog(t, a, a + 0.25)).toFixed(3),
        transform: `translate3d(0,${((1 - out3(cp)) * 22 - 5 * f).toFixed(2)}px,0) scale(${(1 + 0.05 * f).toFixed(4)})`,
        borderColor: `rgba(${lerp(242, 200, f).toFixed(0)},${lerp(239, 255, f).toFixed(0)},${lerp(233, 46, f).toFixed(0)},${lerp(0.2, 0.95, f).toFixed(3)})`,
        background: `rgba(200,255,46,${(0.04 + 0.1 * f).toFixed(3)})`
      });
    });
  }

  // =====================================================================
  // 04–07 共用：左文右图
  // =====================================================================
  function buildLeft(root, eyebrow, l1, l2, sub, bullets) {
    const box = el('div', 'left', null, root);
    box.innerHTML = `<div class="eyebrow">${eyebrow}</div>
      <div class="h1"><span class="ln"><span>${l1}</span></span><span class="ln"><span>${l2}</span></span></div>
      <p class="sub">${sub}</p>
      <div class="bullets">${bullets.map((b, i) => `<div class="bullet"><i>0${i + 1}</i>${b}</div>`).join('')}</div>`;
    return {
      box,
      eyebrow: $('.eyebrow', box),
      h1: $$('.h1 .ln > span', box),
      sub: $('.sub', box),
      bullets: $$('.bullet', box)
    };
  }
  function updateLeft(L, t, t0) {
    fade(L.eyebrow, out3(prog(t, t0 + 0.05, t0 + 0.45)), 16);
    maskRise(L.h1[0], expo(prog(t, t0 + 0.12, t0 + 0.72)));
    maskRise(L.h1[1], expo(prog(t, t0 + 0.24, t0 + 0.84)));
    fade(L.sub, out3(prog(t, t0 + 0.45, t0 + 0.9)), 18);
    L.bullets.forEach((e, i) => {
      const a = t0 + 0.75 + i * 0.25;
      const p = out3(prog(t, a, a + 0.4));
      css(e, { opacity: p.toFixed(3), transform: `translate3d(${((1 - p) * -24).toFixed(2)}px,0,0)` });
    });
  }
  function panelIn(panel, t, t0) {
    const p = expo(prog(t, t0, t0 + 0.75));
    css(panel, { opacity: out3(prog(t, t0, t0 + 0.3)).toFixed(3), transform: `translate3d(0,${((1 - p) * 54).toFixed(2)}px,0) scale(${lerp(0.95, 1, p).toFixed(4)})` });
  }

  // =====================================================================
  // 04 · 创作中心
  // =====================================================================
  const SRC = [
    ['h', '# 检索是怎么做的'],
    ['', ''],
    ['', '全文检索由 **Elasticsearch** 承担。'],
    ['', ''],
    ['', '- BM25 与向量各取一批'],
    ['', '- RRF 融合排序'],
    ['', '- 不可用时回退 MySQL'],
    ['', ''],
    ['q', '```java'],
    ['k', '@Query("match")'],
    ['q', '```']
  ];
  const SRC_TOTAL = SRC.reduce((n, l) => n + l[1].length, 0);
  const S4 = (() => {
    const root = el('div', 'scene');
    root.id = 's4';
    const L = buildLeft(root, 'STUDIO / 创作中心', '打开浏览器，', '就能写完', 'Markdown 编辑器 · 实时预览 · 草稿自动保存', ['提交审核，管理员通过后发布', '版本历史，随时回滚', '一键分享到聊天会话']);
    const panel = el(
      'div',
      'panel short',
      `<div class="pbar"><i></i><i></i><i></i><span>studio / 新建文章</span><em>自动保存</em></div>
      <div class="ed-tools">${['B', 'I', 'H1', '&lt;/&gt;', '引用', '列表', '代码'].map(x => `<b>${x}</b>`).join('')}</div>
      <div class="ed-src">${SRC.map(() => `<div></div>`).join('')}</div>
      <div class="ed-pre">
        <h4>检索是怎么做的</h4>
        <p>全文检索由 <b>Elasticsearch</b> 承担。</p>
        <ul><li>BM25 与向量各取一批</li><li>RRF 融合排序</li><li>不可用时回退 MySQL</li></ul>
        <pre><b>@Query</b>("match")</pre>
      </div>`,
      root
    );
    const pipe = el(
      'div',
      'pipe',
      `<div class="step" style="left:0"><i>01</i><b>草稿</b><em>DRAFT</em></div>
      <div class="link" style="left:300px"><i></i></div>
      <div class="step" style="left:360px"><i>02</i><b>审核</b><em>REVIEW</em></div>
      <div class="link" style="left:660px"><i></i></div>
      <div class="step" style="left:720px"><i>03</i><b>发布</b><em>PUBLISH</em></div>`,
      root
    );
    return {
      root,
      L,
      panel,
      lines: $$('.ed-src div', panel),
      caret: el('u', 'ed-caret', null, panel),
      pre: [$('.ed-pre h4', panel), $('.ed-pre p', panel), $$('.ed-pre li', panel), $('.ed-pre pre', panel)],
      steps: $$('.step', pipe),
      links: $$('.link i', pipe),
      typed: -1
    };
  })();

  function updateS4(t) {
    const on = t >= 15.75 && t < 20.35;
    show(S4.root, on);
    if (!on) return;
    updateLeft(S4.L, t, 16);
    panelIn(S4.panel, t, 16);

    // 打字：源码逐字出现，预览随之成形
    const typed = Math.round(SRC_TOTAL * prog(t, C.typeStart, C.typeEnd));
    if (typed !== S4.typed) {
      S4.typed = typed;
      let left = typed;
      let cur = 0;
      let done = false;
      SRC.forEach((l, i) => {
        const n = Math.min(l[1].length, left);
        left -= n;
        const e = S4.lines[i];
        e.className = l[0];
        e.textContent = l[1].slice(0, n);
        if (!done && n > 0) cur = i; // 光标停在最后一个有内容的行上
        if (left === 0) done = true;
      });
      S4.cur = cur;
    }
    const blink = t < C.typeEnd || Math.floor(t * 3) % 2 === 0;
    css(S4.caret, { opacity: blink ? 1 : 0, transform: `translate3d(${($('.ed-src', S4.panel).offsetLeft + 28 + textWidth(S4.lines[S4.cur].textContent)).toFixed(1)}px,${(108 + 26 + S4.cur * 38 + 8).toFixed(1)}px,0)` });
    const done = i => C.typeStart + ((C.typeEnd - C.typeStart) * SRC.slice(0, i + 1).reduce((n, l) => n + l[1].length, 0)) / SRC_TOTAL;
    fade(S4.pre[0], out3(prog(t, done(0), done(0) + 0.25)), 10);
    fade(S4.pre[1], out3(prog(t, done(2), done(2) + 0.25)), 10);
    S4.pre[2].forEach((e, i) => fade(e, out3(prog(t, done(4 + i), done(4 + i) + 0.25)), 10));
    fade(S4.pre[3], out3(prog(t, done(10), done(10) + 0.25)), 10);

    // 流程：草稿 → 审核 → 发布
    S4.steps.forEach((e, i) => {
      const p = out3(prog(t, C.pipe[i], C.pipe[i] + 0.3));
      const hot = i === 2 ? bump(t, C.pipe[2] + 0.1, 0.7) : 0;
      const c = e.firstChild;
      css(e, {
        opacity: lerp(0.45, 1, p).toFixed(3),
        transform: `translate3d(0,${(-6 * hot).toFixed(2)}px,0) scale(${(1 + 0.04 * hot).toFixed(4)})`,
        borderColor: `rgba(${lerp(242, 200, p).toFixed(0)},${lerp(239, 255, p).toFixed(0)},${lerp(233, 46, p).toFixed(0)},${lerp(0.12, 0.8, p).toFixed(3)})`,
        background: `rgba(200,255,46,${(0.03 + 0.06 * p + 0.08 * hot).toFixed(3)})`
      });
      css(c, { background: p > 0.5 ? '#c8ff2e' : 'transparent', color: p > 0.5 ? '#0b0b0c' : 'rgba(242,239,233,.6)', borderColor: p > 0.5 ? '#c8ff2e' : 'rgba(242,239,233,.2)' });
    });
    S4.links.forEach((e, j) => css(e, { transform: `scaleX(${out3(prog(t, C.pipe[j + 1] - 0.42, C.pipe[j + 1])).toFixed(4)})` }));
  }

  // =====================================================================
  // 05 · 实时社交
  // =====================================================================
  const CH = [
    ['创', '#C8FF2E', '创作群', true],
    ['设', '#F2EFE9', '设计小组', false],
    ['读', '#FF5C28', '读书会', false],
    ['通', '#6084FF', '通知中心', false]
  ];
  const S5 = (() => {
    const root = el('div', 'scene');
    root.id = 's5';
    const L = buildLeft(root, 'REAL-TIME / 实时社交', '让想法，', '继续发生', '好友 · 私信 · 群聊 · 已读回执 · 通知中心', ['Netty 长连接，消息即时送达', 'RabbitMQ 异步投递，消息落库', '文章一键分享进会话']);
    const panel = el(
      'div',
      'panel',
      `<div class="pbar"><i></i><i></i><i></i><span>chat / 创作群</span><em>WebSocket · 在线</em></div>
      <div class="ch-side">
        <h5>消息</h5><div class="search">搜索会话</div>
        ${CH.map((c, i) => `<div class="ch-item${c[3] ? ' on' : ''}" style="top:${140 + i * 92}px"><span class="av" style="background:${c[1]}">${c[0]}</span><b>${c[2]}</b><u></u></div>`).join('')}
      </div>
      <div class="ch-main">
        <div class="ch-head"><b>创作群</b><i></i><span>3 人在线</span></div>
        <span class="bub-av" style="top:116px;background:#F2EFE9">设</span>
        <div class="bub l" style="top:104px">新文章发你了，看下封面</div>
        <div class="bub r" style="top:204px">收到，这版排版很干净</div>
        <span class="bub-av" style="top:316px;background:#FF5C28">读</span>
        <div class="bub l" style="top:304px">已分享到群聊 · 检索方案</div>
        <div class="bub r" style="top:404px">今晚一起对一下发布流程？</div>
        <div class="receipt">已读<i style="background:#C8FF2E"></i><i style="background:#F2EFE9"></i><i style="background:#FF5C28"></i></div>
        <div class="ch-input">输入消息…<i></i></div>
      </div>
      <div class="toast"><b><i></i>NOTIFICATION</b><span>你的文章已通过审核</span></div>`,
      root
    );
    return {
      root,
      L,
      panel,
      bubs: $$('.bub', panel),
      avs: $$('.bub-av', panel),
      receipt: $('.receipt', panel),
      toast: $('.toast', panel),
      live: $('.ch-head i', panel)
    };
  })();

  function updateS5(t) {
    const on = t >= 19.75 && t < 24.35;
    show(S5.root, on);
    if (!on) return;
    updateLeft(S5.L, t, 20);
    panelIn(S5.panel, t, 20);
    S5.bubs.forEach((e, i) => {
      const a = C.bubbles[i];
      const p = prog(t, a, a + 0.36);
      css(e, { opacity: out3(prog(t, a, a + 0.15)).toFixed(3), transform: `translate3d(0,${((1 - out3(p)) * 16).toFixed(2)}px,0) scale(${lerp(0.6, 1, back(p, 2.2)).toFixed(4)})` });
    });
    S5.avs.forEach((e, i) => {
      const a = C.bubbles[i * 2];
      pop(e, prog(t, a, a + 0.36), 0.4, 2.4);
    });
    fade(S5.receipt, out3(prog(t, C.receipt, C.receipt + 0.35)), 10);
    const tp = expo(prog(t, C.toast, C.toast + 0.5));
    css(S5.toast, { opacity: out3(prog(t, C.toast, C.toast + 0.2)).toFixed(3), transform: `translate3d(0,${((1 - tp) * -34).toFixed(2)}px,0)` });
    S5.live.style.transform = `scale(${(1 + 0.25 * Math.sin(t * 5)).toFixed(3)})`;
  }

  // =====================================================================
  // 06 · 站内问答
  // =====================================================================
  const QUESTION = 'NOFRAME 的检索是怎么做的？';
  const ANSWER = '全文检索由 Elasticsearch 承担：BM25 与向量各取一批结果，用 RRF 融合排序；不可用时自动回退 MySQL。';
  const S6 = (() => {
    const root = el('div', 'scene');
    root.id = 's6';
    const L = buildLeft(root, 'ASK / 站内问答', '问一句，', '站点来回答', '语义检索 + 站内 RAG，答案来自自己的内容', ['BM25 与向量混合召回', '多轮对话，带上下文记忆', '回答标注引用来源']);
    const src = [
      ['ARTICLE', '全站检索方案', 'BM25 与向量混合召回'],
      ['NOTE', '语义检索与 RAG', '多轮记忆 · 引用来源'],
      ['WORK', '系统架构', 'Spring Boot 3 · Sa-Token']
    ];
    const panel = el(
      'div',
      'panel',
      `<div class="pbar"><i></i><i></i><i></i><span>ask / 站内问答</span><em>SSE 流式</em></div>
      <div class="ask-head"><i></i>ASK · RAG<span>BM25 + 向量</span></div>
      <div class="ask-input"><span class="q"></span><u></u><i>${ARROW}</i></div>
      <div class="ask-label">ANSWER</div>
      <div class="ask-ans"><span class="a"></span><u></u></div>
      <div class="ask-src-label">SOURCES · 引用来源</div>
      ${src.map((s, i) => `<div class="src" style="left:${36 + i * 324}px"><i>${s[0]}</i><b>${s[1]}</b><span>${s[2]}</span><u style="width:${[100, 82, 64][i]}%"></u></div>`).join('')}
      <div class="ask-foot"><span>多轮记忆</span><span>引用来源</span><span>SSE 流式</span></div>`,
      root
    );
    return {
      root,
      L,
      panel,
      q: $('.ask-input .q', panel),
      qCaret: $('.ask-input u', panel),
      send: $('.ask-input i', panel),
      label: $('.ask-label', panel),
      a: $('.ask-ans .a', panel),
      aCaret: $('.ask-ans u', panel),
      srcLabel: $('.ask-src-label', panel),
      srcs: $$('.src', panel),
      foot: $('.ask-foot', panel)
    };
  })();

  function updateS6(t) {
    const on = t >= 23.75 && t < 28.35;
    show(S6.root, on);
    if (!on) return;
    updateLeft(S6.L, t, 24);
    panelIn(S6.panel, t, 24);
    const qn = Math.round(QUESTION.length * prog(t, C.askType[0], C.askType[1]));
    S6.q.textContent = QUESTION.slice(0, qn);
    S6.qCaret.style.opacity = t < C.askType[1] || Math.floor(t * 3) % 2 === 0 ? 1 : 0;
    const sp = bump(t, C.askType[1], 0.3);
    css(S6.send, { transform: `scale(${(1 - 0.16 * sp).toFixed(4)})` });
    fade(S6.label, out3(prog(t, C.answer - 0.2, C.answer + 0.1)), 0);
    const an = Math.round(ANSWER.length * prog(t, C.answer, C.answerEnd));
    S6.a.textContent = ANSWER.slice(0, an);
    S6.aCaret.style.opacity = t >= C.answer && (t < C.answerEnd || Math.floor(t * 3) % 2 === 0) ? 1 : 0;
    fade(S6.srcLabel, out3(prog(t, C.sources[0] - 0.2, C.sources[0] + 0.1)), 0);
    S6.srcs.forEach((e, i) => {
      const a = C.sources[i];
      const p = expo(prog(t, a, a + 0.55));
      css(e, { opacity: out3(prog(t, a, a + 0.25)).toFixed(3), transform: `translate3d(0,${((1 - p) * 46).toFixed(2)}px,0)` });
    });
    fade(S6.foot, out3(prog(t, C.foot, C.foot + 0.4)), 10);
  }

  // =====================================================================
  // 07 · 管理后台
  // =====================================================================
  const TREND = Array.from({ length: 26 }, (_, i) => {
    const x = i / 25;
    const v = 0.12 + 0.66 * Math.pow(x, 1.15) + 0.1 * Math.sin(i * 1.9) * (0.4 + x) + 0.05 * Math.sin(i * 4.3 + 1);
    return clamp(v, 0.06, 0.97);
  });
  const SLICES = [
    [0.46, '#C8FF2E', '文章'],
    [0.22, '#F2EFE9', '作品'],
    [0.14, '#FF5C28', '实验室'],
    [0.18, '#8D8D93', '笔记']
  ];
  const S7 = (() => {
    const root = el('div', 'scene');
    root.id = 's7';
    const L = buildLeft(root, 'ADMIN / 管理后台', '一个人，', '也能好好运营', '仪表盘 · 内容管理 · 评论审核 · 用户角色', ['ECharts 访问趋势与内容分布', '文章审核、通知公告、头像审核', '登录与操作日志，TOTP 两步验证']);
    const C2 = 2 * Math.PI * 92;
    let acc = 0;
    const donut = SLICES.map((s, i) => {
      const start = acc;
      acc += s[0];
      return `<circle class="sl" cx="150" cy="222" r="92" fill="none" stroke="${s[1]}" stroke-width="34" stroke-dasharray="0 ${C2.toFixed(2)}" transform="rotate(${(-90 + start * 360 + 1.2).toFixed(2)} 150 222)"/>`;
    }).join('');
    const tiles = el(
      'div',
      null,
      `<div class="tile" style="left:800px;top:150px"><h5>访问趋势<span>TREND</span></h5>
        <svg width="495" height="385" viewBox="0 0 495 385">
          <defs><linearGradient id="tg" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#C8FF2E" stop-opacity=".34"/><stop offset="1" stop-color="#C8FF2E" stop-opacity="0"/></linearGradient></defs>
          ${[0, 1, 2, 3].map(i => `<path d="M34 ${110 + i * 72} H461" stroke="rgba(242,239,233,.08)" stroke-width="1"/>`).join('')}
          <path class="area" fill="url(#tg)"/><path class="line" fill="none" stroke="#C8FF2E" stroke-width="4" stroke-linecap="round" stroke-linejoin="round"/>
          <circle class="end" r="8" fill="#C8FF2E" stroke="#101012" stroke-width="3"/>
        </svg></div>
      <div class="tile" style="left:1325px;top:150px"><h5>内容分布<span>CONTENT</span></h5>
        <svg width="495" height="385" viewBox="0 0 495 385">
          <circle cx="150" cy="222" r="92" fill="none" stroke="rgba(242,239,233,.06)" stroke-width="34"/>
          ${donut}
        </svg>
        <div class="legend">${SLICES.map(s => `<div><i style="background:${s[1]}"></i>${s[2]}</div>`).join('')}</div></div>
      <div class="tile" style="left:800px;top:565px"><h5>文章排行<span>TOP</span></h5>
        ${[88, 71, 54, 39].map((w, i) => `<div class="rank" style="top:${96 + i * 64}px"><i>0${i + 1}</i><b style="width:${[150, 118, 132, 104][i]}px"></b><u><s style="width:${w}%"></s></u></div>`).join('')}</div>
      <div class="tile" style="left:1325px;top:565px"><h5>评论审核<span>REVIEW</span></h5>
        ${[['通过', 'ok'], ['通过', 'ok'], ['待审', 'wait']].map((c, i) => `<div class="cmt" style="top:${92 + i * 98}px"><i></i><b class="a"></b><b class="c"></b><span class="${c[1]}">${c[0]}</span></div>`).join('')}</div>`,
      root
    );
    return {
      root,
      L,
      tiles: $$('.tile', tiles),
      line: $('.line', tiles),
      area: $('.area', tiles),
      end: $('.end', tiles),
      slices: $$('.sl', tiles),
      C2,
      bars: $$('.rank s', tiles),
      cmts: $$('.cmt', tiles)
    };
  })();

  function updateS7(t) {
    const on = t >= 27.75 && t < 32.3;
    show(S7.root, on);
    if (!on) return;
    updateLeft(S7.L, t, 28);
    S7.tiles.forEach((e, i) => {
      const a = C.tiles[i];
      const p = expo(prog(t, a, a + 0.65));
      const f = bump(t, 30.75 + i * 0.25, 0.55);
      css(e, {
        opacity: out3(prog(t, a, a + 0.25)).toFixed(3),
        transform: `translate3d(0,${((1 - p) * 70 - 8 * f).toFixed(2)}px,0) scale(${lerp(0.92, 1, p).toFixed(4)})`,
        borderColor: `rgba(${lerp(242, 200, f).toFixed(0)},${lerp(239, 255, f).toFixed(0)},${lerp(233, 46, f).toFixed(0)},${lerp(0.12, 0.9, f).toFixed(3)})`
      });
    });
    // 趋势线
    const tp = out3(prog(t, C.tiles[0] + 0.2, C.tiles[0] + 1.7));
    const X = i => 34 + (i / 25) * 427;
    const Y = v => 326 - v * 216;
    const pos = tp * 25;
    const n = Math.floor(pos);
    const fr = pos - n;
    let d = '';
    let ex = X(pos);
    let ey = 0;
    for (let i = 0; i <= n; i++) d += (i ? 'L' : 'M') + X(i).toFixed(1) + ' ' + Y(TREND[i]).toFixed(1);
    if (n < 25) {
      ey = lerp(Y(TREND[n]), Y(TREND[n + 1]), fr);
      d += 'L' + ex.toFixed(1) + ' ' + ey.toFixed(1);
    } else {
      ey = Y(TREND[25]);
    }
    S7.line.setAttribute('d', d);
    S7.area.setAttribute('d', `${d}L${ex.toFixed(1)} 326L34 326Z`);
    S7.end.setAttribute('cx', ex.toFixed(1));
    S7.end.setAttribute('cy', ey.toFixed(1));
    S7.end.setAttribute('r', (8 * (1 + 0.18 * Math.sin(t * 6))).toFixed(2));
    // 环形图
    const dp = prog(t, C.tiles[1] + 0.2, C.tiles[1] + 1.3);
    let acc = 0;
    S7.slices.forEach((e, i) => {
      const len = SLICES[i][0] * S7.C2;
      const p = out3(clamp(dp * 4 - i * 0.75));
      e.setAttribute('stroke-dasharray', `${Math.max(0, len - 7) * p} ${S7.C2.toFixed(2)}`);
      acc += SLICES[i][0];
    });
    S7.bars.forEach((e, j) => css(e, { transform: `scaleX(${out3(prog(t, C.tiles[2] + 0.2 + j * 0.12, C.tiles[2] + 0.8 + j * 0.12)).toFixed(4)})` }));
    S7.cmts.forEach((e, j) => {
      const a = C.tiles[3] + 0.2 + j * 0.16;
      const p = out3(prog(t, a, a + 0.4));
      css(e, { opacity: p.toFixed(3), transform: `translate3d(${((1 - p) * 26).toFixed(2)}px,0,0)` });
    });
  }

  // =====================================================================
  // 08 · 收尾
  // =====================================================================
  const S8 = (() => {
    const root = el('div', 'scene');
    root.id = 's8';
    root.innerHTML = `<div class="end-body">
      <div class="end-frame"><i class="tl"></i><i class="tr"></i><i class="bl"></i><i class="br"></i></div>
      <div class="end-mark">${MARK}</div>
      <div class="end-word">${'NOFRAME'.split('').map(c => `<span>${c}</span>`).join('')}</div>
      <div class="end-row end-tag"><span>个人数字实验室</span></div>
      <div class="end-row end-url"><span><i></i>noframe.bikeshare.online</span></div>
      <div class="end-row end-stack"><span>VUE 3 · SPRING BOOT 3 · MYSQL · REDIS · ELASTICSEARCH · DOCKER</span></div>
    </div>`;
    return {
      root,
      body: $('.end-body', root),
      corners: $$('.end-frame i', root),
      mark: $('.end-mark', root),
      letters: $$('.end-word span', root),
      tag: $('.end-tag span', root),
      url: $('.end-url span', root),
      stack: $('.end-stack span', root)
    };
  })();

  function updateS8(t) {
    const on = t >= 31.8;
    show(S8.root, on);
    if (!on) return;
    const ip = out3(prog(t, 31.8, 32.3));
    S8.root.style.clipPath = `inset(0 ${((1 - ip) * 50).toFixed(3)}% 0 ${((1 - ip) * 50).toFixed(3)}%)`;
    S8.body.style.transform = `scale(${lerp(1, 1.03, prog(t, 32, 38)).toFixed(5)})`;
    const cp = expo(prog(t, C.end, C.end + 0.55));
    const dirs = [[-1, -1], [1, -1], [-1, 1], [1, 1]];
    S8.corners.forEach((e, i) => {
      const o = (1 - cp) * 70;
      css(e, { opacity: out3(prog(t, C.end, C.end + 0.2)).toFixed(3), transform: `translate3d(${(dirs[i][0] * o).toFixed(2)}px,${(dirs[i][1] * o).toFixed(2)}px,0)` });
    });
    // 右上角被「打破」，换成品牌的橙色碎片
    const eb = prog(t, C.endEmber, C.endEmber + 0.4);
    if (eb > 0) {
      css(S8.corners[1], {
        borderColor: '#FF5C28',
        transform: `translate3d(${(14 * out3(eb)).toFixed(2)}px,${(-12 * out3(eb)).toFixed(2)}px,0) rotate(${(16 * out3(eb)).toFixed(2)}deg)`
      });
    }
    const mp = prog(t, C.end, C.end + 0.6);
    css(S8.mark, { opacity: out3(prog(t, C.end, C.end + 0.2)).toFixed(3), transform: `scale(${mp > 0 ? back(mp, 1.8).toFixed(4) : 0})` });
    S8.letters.forEach((e, i) => maskRise(e, expo(prog(t, C.word + i * 0.055, C.word + 0.6 + i * 0.055))));
    const tg = out3(prog(t, C.tagline, C.tagline + 0.55));
    css(S8.tag, { opacity: tg.toFixed(3), transform: `translate3d(0,${((1 - tg) * 24).toFixed(2)}px,0)`, letterSpacing: `${lerp(0.34, 0.14, out3(prog(t, C.tagline, C.tagline + 1.2))).toFixed(4)}em` });
    pop(S8.url, prog(t, C.url, C.url + 0.45), 0.8, 2);
    fade(S8.stack, out3(prog(t, C.stack, C.stack + 0.5)), 14);
  }

  // =====================================================================
  // 叠加层：光束转场、闪白、HUD、颗粒、淡入淡出
  // =====================================================================
  const beam = el('div');
  beam.id = 'beam';
  const flash = el('div');
  flash.id = 'flash';
  const hud = el(
    'div',
    null,
    `<div class="hud-tl">${MARK}<span>NOFRAME</span></div>
    <div class="hud-note">界面为示意动画 · 非实际截图</div>
    <div class="hud-tr"><b>01</b> / 08 · <span>TEMPLATE</span></div>
    <div class="hud-bar">${T.scenes.map(() => `<b><i></i></b>`).join('')}</div>`
  );
  hud.id = 'hud';
  const grain = el('div');
  grain.id = 'grain';
  const fadeOut = el('div');
  fadeOut.id = 'fade';
  const hudNo = $('.hud-tr b', hud);
  const hudLabel = $('.hud-tr span', hud);
  const hudSegs = $$('.hud-bar i', hud);

  const CUTS = T.scenes.slice(2, 7).map(s => s.start); // 10 / 16 / 20 / 24 / 28
  function updateOverlays(t, frame) {
    // 新场景从左向右揭开，光束正好在拍点（切点）扫过画面中心
    let beamOn = false;
    for (const cut of CUTS) {
      const p = io3(prog(t, cut - 0.25, cut + 0.35));
      if (p > 0 && p < 1) {
        beamOn = true;
        css(beam, { transform: `translate3d(${(p * W).toFixed(1)}px,0,0)`, opacity: clamp(Math.sin(p * Math.PI) * 1.6).toFixed(3) });
      }
    }
    show(beam, beamOn);
    let fl = 0;
    if (t >= C.slice) fl = Math.max(fl, 0.2 * (1 - prog(t, C.slice, C.slice + 0.22)));
    if (t >= C.end) fl = Math.max(fl, 0.3 * (1 - prog(t, C.end, C.end + 0.32)));
    flash.style.opacity = fl.toFixed(3);

    const ho = out3(prog(t, C.hit, C.hit + 0.6)) * (1 - prog(t, 31.8, 32));
    hud.style.opacity = ho.toFixed(3);
    if (ho > 0) {
      let idx = 0;
      for (let i = 0; i < T.scenes.length; i++) if (t >= T.scenes[i].start) idx = i;
      const s = T.scenes[idx];
      const txtNo = String(idx + 1).padStart(2, '0');
      if (hudNo.textContent !== txtNo) hudNo.textContent = txtNo;
      if (hudLabel.textContent !== s.label) hudLabel.textContent = s.label;
      hudSegs.forEach((e, i) => css(e, { transform: `scaleX(${prog(t, T.scenes[i].start, T.scenes[i].end).toFixed(4)})` }));
    }
    grain.style.backgroundPosition = `${(frame * 53) % 240}px ${(frame * 97) % 240}px`;
    fadeOut.style.opacity = Math.max(0.35 * (1 - out3(prog(t, 0, 0.45))), prog(t, C.fadeOut, T.duration - 1 / T.fps)).toFixed(3);
  }

  // 场景裁切：光束从左扫到右，扫过的地方旧场景让位给新场景，背景始终连续
  const wipe = (t, cut) => io3(prog(t, cut - 0.25, cut + 0.35));
  function updateClips(t) {
    const pair = (root, cutIn, cutOut) => {
      const wIn = cutIn ? wipe(t, cutIn) : 1; // 入场：光束扫过之处可见 → 可见区间 [0, wIn]
      const wOut = cutOut ? wipe(t, cutOut) : 0; // 退场：光束扫过之处让位 → 可见区间 [wOut, 1]
      const right = 1 - wIn;
      const left = wOut;
      root.style.clipPath = left <= 0 && right <= 0 ? 'none' : `inset(0 ${(right * 100).toFixed(3)}% 0 ${(left * 100).toFixed(3)}%)`;
    };
    pair(S2.root, 0, 10);
    pair(S3.root, 10, 16);
    pair(S4.root, 16, 20);
    pair(S5.root, 20, 24);
    pair(S6.root, 24, 28);
    pair(S7.root, 28, 0);
  }

  // ---------- 测量（字体就绪后执行一次） ----------
  function measure() {
    for (const s of [S1.root, S2.root, S3.root, S4.root, S5.root, S6.root, S7.root, S8.root]) s.style.display = 'block';
    const r = S2.dot.getBoundingClientRect();
    const b = S2.root.getBoundingClientRect();
    S2.dotX = r.left - b.left + r.width / 2;
    S2.dotY = r.top - b.top + r.height * 0.72;
  }

  function renderAt(t) {
    t = clamp(t, 0, T.duration);
    const frame = Math.round(t * T.fps);
    updateBg(t);
    updateS2(t);
    updateS3(t);
    updateS4(t);
    updateS5(t);
    updateS6(t);
    updateS7(t);
    updateS8(t);
    updateClips(t);
    updateS1(t);
    updateOverlays(t, frame);
    return t;
  }

  window.renderAt = renderAt;
  window.__ready = Promise.all([
    document.fonts.load('700 100px "Space Grotesk"'),
    document.fonts.load('500 100px "Space Grotesk"'),
    document.fonts.load('500 100px "JetBrains Mono"'),
    document.fonts.load('400 100px "JetBrains Mono"')
  ])
    .then(() => document.fonts.ready)
    .then(() => {
      measure();
      renderAt(0);
      return true;
    });
})();
