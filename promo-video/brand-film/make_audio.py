"""NOFRAME 品牌宣传片 · 原创配乐与音效（纯合成，无人声、无采样）

120 BPM，一小节 2 秒，全片 19 小节 = 38 秒。所有时间点取自 timeline.js 的 cues，
所以画面元素入场时声音一定落在同一拍上。

用法：python3 make_audio.py            # 生成 build/soundtrack.wav
"""
import json
import os
import subprocess
import wave

import numpy as np

HERE = os.path.dirname(os.path.abspath(__file__))
SR = 48000


def load_timeline():
    """timeline.js 是浏览器与 Node 共用的，这里让 Node 直接导出成 JSON，避免两套解析。"""
    js = "process.stdout.write(JSON.stringify(require('./timeline.js')))"
    out = subprocess.run(['node', '-e', js], cwd=HERE, check=True, capture_output=True, text=True).stdout
    return json.loads(out)


T = load_timeline()
DUR = T['duration']
N = SR * DUR
BEAT = T['beat']
BAR = T['bar']
C = T['cues']
rng = np.random.default_rng(20261216)

L = np.zeros(N)
R = np.zeros(N)


def put(buf, start, gain=1.0, pan=0.0):
    """把一段单声道信号叠加到立体声总线。pan: -1 左 … 1 右。"""
    s = int(round(start * SR))
    if s >= N or s + len(buf) <= 0:
        return
    if s < 0:
        buf = buf[-s:]
        s = 0
    buf = buf[: N - s]
    a = (pan + 1) * np.pi / 4
    L[s:s + len(buf)] += buf * gain * np.cos(a)
    R[s:s + len(buf)] += buf * gain * np.sin(a)


def tgrid(dur):
    return np.arange(int(dur * SR)) / SR


def lowpass(x, cutoff):
    """一阶低通（向量化近似：频域截断，足够平滑且没有循环依赖）。"""
    spec = np.fft.rfft(x)
    f = np.fft.rfftfreq(len(x), 1 / SR)
    spec *= 1 / np.sqrt(1 + (f / cutoff) ** 4)
    return np.fft.irfft(spec, len(x))


def highpass(x, cutoff):
    return x - lowpass(x, cutoff)


def fade(x, a=0.004, b=0.01):
    n = len(x)
    na, nb = min(n, int(a * SR)), min(n, int(b * SR))
    env = np.ones(n)
    env[:na] = np.linspace(0, 1, na)
    env[n - nb:] *= np.linspace(1, 0, nb)
    return x * env


def note(midi):
    return 440.0 * 2 ** ((midi - 69) / 12)


# ---------- 音色 ----------
def kick():
    t = tgrid(0.32)
    f = 46 + 110 * np.exp(-t * 34)
    body = np.sin(2 * np.pi * np.cumsum(f) / SR) * np.exp(-t * 11)
    click = highpass(rng.standard_normal(len(t)), 2500) * np.exp(-t * 320) * 0.18
    return fade(body + click, 0.001, 0.03)


def hat(length=0.05, tone=8200):
    t = tgrid(length)
    return fade(highpass(rng.standard_normal(len(t)), tone) * np.exp(-t * (2.6 / length)), 0.0005, 0.004)


def clap():
    t = tgrid(0.2)
    noise = highpass(rng.standard_normal(len(t)), 1100)
    env = np.exp(-t * 22)
    for d in (0.0, 0.011, 0.023):  # 三次紧挨的脉冲，像一次击掌
        k = int(d * SR)
        env[k:] += 0.7 * np.exp(-t[: len(t) - k] * 60)
    return fade(lowpass(noise * env, 6500) * 0.5, 0.0005, 0.02)


def bass(midi, dur):
    t = tgrid(dur)
    f = note(midi)
    x = np.sin(2 * np.pi * f * t) + 0.32 * np.sin(2 * np.pi * 2 * f * t) * np.exp(-t * 6)
    env = np.minimum(1, t / 0.008) * np.exp(-t * 1.6)
    return fade(x * env, 0.002, 0.04)


def pad(midis, dur, cutoff=1500):
    t = tgrid(dur)
    x = np.zeros(len(t))
    for i, m in enumerate(midis):
        f = note(m)
        for det in (-0.07, 0.0, 0.08):  # 三路微失谐，叠出宽度
            ph = rng.uniform(0, 2 * np.pi)
            x += np.sin(2 * np.pi * f * (1 + det / 100) * t + ph)
            x += 0.35 * np.sin(2 * np.pi * 2 * f * (1 + det / 100) * t + ph)
    env = np.minimum(1, t / 0.5) * np.minimum(1, (dur - t) / 0.6)
    return lowpass(x * env / (len(midis) * 3), cutoff)


def pluck(midi, dur=0.5, bright=1.0):
    t = tgrid(dur)
    f = note(midi)
    x = np.zeros(len(t))
    for h in range(1, 7):
        x += np.sin(2 * np.pi * f * h * t) * np.exp(-t * (5 + h * 3.2 * (2 - bright))) / h
    return fade(x * np.minimum(1, t / 0.003), 0.001, 0.05)


def bell(midi, dur=0.9):
    t = tgrid(dur)
    f = note(midi)
    x = np.sin(2 * np.pi * f * t) + 0.5 * np.sin(2 * np.pi * f * 2.76 * t) * np.exp(-t * 9)
    x += 0.25 * np.sin(2 * np.pi * f * 5.4 * t) * np.exp(-t * 14)
    return fade(x * np.exp(-t * 4.2), 0.002, 0.08)


def tick(tone=2100, dur=0.05):
    """界面点击：很短的玻璃质「嗒」。"""
    t = tgrid(dur)
    x = (np.sin(2 * np.pi * tone * t) + 0.5 * np.sin(2 * np.pi * tone * 1.5 * t)) * np.exp(-t * 70)
    x += highpass(rng.standard_normal(len(t)), 3000) * np.exp(-t * 500) * 0.5
    return fade(x, 0.0005, 0.006)


def key(dur=0.035, tone=1500):
    """打字声：比点击更闷、更轻。"""
    t = tgrid(dur)
    x = np.sin(2 * np.pi * tone * t) * np.exp(-t * 120)
    x += lowpass(rng.standard_normal(len(t)), 3500) * np.exp(-t * 260) * 0.8
    return fade(x, 0.0005, 0.004)


def pop(tone=520, dur=0.12):
    """气泡弹出：快速上滑的短音。"""
    t = tgrid(dur)
    f = tone * (1 + 0.9 * np.minimum(1, t / 0.05))
    return fade(np.sin(2 * np.pi * np.cumsum(f) / SR) * np.exp(-t * 26), 0.001, 0.02)


def whoosh(dur=0.6, lo=400, hi=6000, peak=0.5):
    """转场气流：带通噪声，音量先升后降，同时中心频率上扫。"""
    n = int(dur * SR)
    noise = rng.standard_normal(n)
    t = np.arange(n) / n
    env = np.where(t < peak, (t / peak) ** 2, ((1 - t) / (1 - peak)) ** 1.6)
    out = np.zeros(n)
    bands = 8
    for b in range(bands):
        centre = lo * (hi / lo) ** (b / (bands - 1))
        w = np.exp(-((b / (bands - 1) - t * 1.0) ** 2) / 0.06)  # 各频带依次出现，形成上扫
        out += highpass(lowpass(noise, centre * 1.5), centre * 0.6) * w
    return fade(out * env, 0.01, 0.03)


def riser(dur=1.0):
    t = tgrid(dur)
    f = 180 * (2 ** (t / dur * 2.2))
    x = np.sin(2 * np.pi * np.cumsum(f) / SR) * 0.5
    x += highpass(rng.standard_normal(len(t)), 1800) * 0.5
    return fade(x * (t / dur) ** 2.2, 0.01, 0.004)


def impact(dur=1.6):
    """落点：低频下坠 + 短促噪声 + 一点金属泛音。"""
    t = tgrid(dur)
    f = 38 + 90 * np.exp(-t * 18)
    sub = np.sin(2 * np.pi * np.cumsum(f) / SR) * np.exp(-t * 3.2)
    air = lowpass(rng.standard_normal(len(t)), 5000) * np.exp(-t * 9) * 0.35
    metal = np.sin(2 * np.pi * 1320 * t) * np.exp(-t * 7) * 0.12
    return fade(sub + air + metal, 0.001, 0.2)


# ---------- 编曲 ----------
# Am – F – C – G，每小节一个和弦；A 小调，自然收束在 C 上
CHORDS = [
    (45, [57, 60, 64, 69]),  # Am
    (41, [57, 60, 65, 69]),  # F
    (48, [55, 60, 64, 67]),  # C
    (43, [55, 59, 62, 67]),  # G
]
HIT = C['hit']   # 4.0  品牌入场
END = C['end']   # 32.0 收尾

# 引子：只有低沉的铺底和一次渐强，把空间留给「模板」
put(pad([33, 45, 52], HIT + 0.4, 500), 0.0, 0.34)
put(pad([57, 64], HIT + 0.4, 1200), 0.0, 0.16)
put(riser(C['slice'] - 2.0), 2.0, 0.22)

# 落点
put(impact(), C['hit'], 0.95)
put(impact(1.2), END, 0.8)

# 鼓：4.0–32.0 四拍踩镲，28.0 起加击掌，最后一小节留白
k = kick()
beat = HIT
while beat < END - 1e-6:
    bar_pos = (beat - HIT) % BAR
    put(k, beat, 0.74)
    if bar_pos >= BAR - BEAT - 1e-6 and beat + BEAT < END and beat < 28:
        put(k, beat + BEAT, 0.4)  # 偶尔的切分
    put(hat(), beat + BEAT / 2, 0.3, 0.25)
    if beat >= 8:
        put(hat(0.03, 9500), beat + BEAT * 0.75, 0.14, -0.3)
    if beat >= 12 and abs(bar_pos - BEAT) < 1e-6:
        put(clap(), beat, 0.5)
    beat += BEAT

# 贝斯与铺底
bar = HIT
i = 0
while bar < END - 1e-6:
    root, tones = CHORDS[i % 4]
    put(pad(tones, BAR + 0.5, 2000 if bar < 28 else 2600), bar, 0.46)
    for off in (0.0, 0.75, 1.0, 1.5):
        put(bass(root - 12 if root > 43 else root, 0.42), bar + off, 0.34 if off in (0.0, 1.0) else 0.22)
    if bar >= 8:  # 琶音点缀：品牌段后半起，到「创作中心」后更亮
        for j, m in enumerate(tones):
            put(pluck(m + 12, 0.5, 0.9 if bar < 12 else 1.2), bar + j * 0.25 + 0.125, 0.12 if bar < 12 else 0.17, -0.5 + j * 0.33)
    bar += BAR
    i += 1

# 收尾：F → C 两个长和弦，随画面一起淡出
put(pad([53, 57, 60, 65], 2.6, 2400), END, 0.5)
put(pad([48, 55, 60, 64, 72], 4.2, 2800), END + 2, 0.54)
put(bass(29, 2.4), END, 0.34)
put(bass(36, 3.6), END + 2, 0.3)

# 转场气流：每个镜头切点
for cut in (10, 16, 20, 24, 28):
    put(whoosh(0.6, 500, 7000, 0.45), cut - 0.3, 0.3, -0.2)
put(whoosh(0.5, 900, 9000, 0.6), C['slice'] - 0.2, 0.34, 0.2)
put(whoosh(0.9, 300, 5000, 0.3), END - 0.35, 0.36)

# 与画面元素一一对应的提示音
for i, t in enumerate(C['labels']):          # 文章列表 / 侧边栏 / 分页
    put(tick(1500 + i * 240), t, 0.3, (-0.6, 0.6, 0.0)[i])
put(tick(3200, 0.08), C['slice'], 0.42)
put(bell(81, 1.2), C['dot'], 0.4, -0.3)      # 标题句点
put(bell(76, 0.8), C['frameBreak'], 0.3, 0.4)  # 框架被打破
for i, t in enumerate(C['focus']):           # 写代码 / 做设计 / 跑实验 / 记笔记
    put(key(), t + 0.04, 0.34)
    put(key(), t + 0.2, 0.28)
put(pop(700, 0.1), C['cta'], 0.22)

for i, t in enumerate(C['cards']):           # 四张内容卡片
    put(pluck((69, 72, 76, 81)[i], 0.7, 1.2), t, 0.28, -0.6 + i * 0.4)
    put(tick(1900 + i * 150), t, 0.2, -0.6 + i * 0.4)
for i, t in enumerate(C['chips']):
    put(tick(2400), t, 0.18, 0.5)
for i, t in enumerate(C['cardFocus']):
    put(pop(560 + i * 70, 0.1), t, 0.2, -0.6 + i * 0.4)

# 打字：按平均每字 0.06 秒铺开，略有抖动
t = C['typeStart']
while t < C['typeEnd']:
    put(key(0.03, rng.uniform(1300, 1900)), t, rng.uniform(0.16, 0.24), rng.uniform(-0.5, -0.2))
    t += rng.uniform(0.045, 0.085)
for i, t in enumerate(C['pipe']):            # 草稿 → 审核 → 发布
    put(pluck((64, 67, 72)[i], 0.6, 1.0), t, 0.28, -0.2 + i * 0.3)

for i, t in enumerate(C['bubbles']):         # 聊天气泡
    put(pop(480 if i % 2 == 0 else 640), t, 0.32, -0.3 if i % 2 == 0 else 0.5)
put(tick(2600), C['receipt'], 0.2, 0.4)
put(bell(84, 0.8), C['toast'], 0.3, 0.4)    # 通知

t = C['askType'][0]
while t < C['askType'][1]:
    put(key(0.03, rng.uniform(1400, 2000)), t, rng.uniform(0.16, 0.23), rng.uniform(-0.1, 0.3))
    t += rng.uniform(0.05, 0.09)
put(tick(2000), C['askType'][1], 0.2, 0.5)   # 发送
t = C['answer']
while t < C['answerEnd']:
    put(key(0.022, rng.uniform(2200, 3000)), t, rng.uniform(0.08, 0.13), rng.uniform(-0.1, 0.3))
    t += rng.uniform(0.03, 0.055)
for i, t in enumerate(C['sources']):
    put(pluck((72, 76, 79)[i], 0.6, 1.1), t, 0.26, -0.1 + i * 0.3)

for i, t in enumerate(C['tiles']):           # 后台四块面板
    put(tick(1700 + i * 180), t, 0.26, -0.1 + i * 0.2)
    put(pluck((67, 72, 76, 79)[i], 0.6, 1.0), t, 0.2, -0.1 + i * 0.2)

put(bell(72, 1.6), C['endEmber'], 0.32, 0.5)  # 橙色碎片
put(bell(76, 1.4), C['word'], 0.28)
put(bell(79, 1.6), C['tagline'], 0.26)
put(pop(820, 0.12), C['url'], 0.28)

# ---------- 母带：软限幅、淡入淡出、归一化 ----------
mix = np.stack([L, R], axis=1)
mix = np.stack([highpass(mix[:, 0], 32), highpass(mix[:, 1], 32)], axis=1)
peak = np.max(np.abs(mix)) or 1.0
mix = np.tanh(mix / peak * 1.5) / np.tanh(1.5)  # 轻微软限幅，把峰值压圆
tt = np.arange(N) / SR
env = np.minimum(1, tt / 0.35) * np.clip((DUR - tt) / (DUR - C['fadeOut'] + 0.02), 0, 1) ** 1.5
mix *= env[:, None]
mix *= 0.89 / (np.max(np.abs(mix)) or 1.0)

os.makedirs(os.path.join(HERE, 'build'), exist_ok=True)
out = os.path.join(HERE, 'build', 'soundtrack.wav')
with wave.open(out, 'wb') as f:
    f.setnchannels(2)
    f.setsampwidth(2)
    f.setframerate(SR)
    f.writeframes((mix * 32767).astype('<i2').tobytes())
print(out, f'{DUR}s', f'peak={np.max(np.abs(mix)):.2f}', f'rms={np.sqrt(np.mean(mix ** 2)):.3f}')
