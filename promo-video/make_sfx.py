"""Generate original nonverbal UI clicks and transition swishes (PCM WAV)."""
import math, random, struct, wave
sr=44100; duration=20.0; n=int(sr*duration)
random.seed(42)
x=[0.0]*n

def add_click(t, gain=0.30):
    start=int(t*sr)
    # a compact, two-part glassy interface tick
    for j in range(int(.105*sr)):
        k=start+j
        if k>=n: break
        q=j/sr
        env=math.exp(-q*44)
        v=(math.sin(2*math.pi*1850*q)+.45*math.sin(2*math.pi*2750*q))*env
        if q < .006: v += (random.random()*2-1)*math.exp(-q*620)*1.6
        x[k]+=gain*v
    # softer low-frequency confirmation tap
    start2=start+int(.024*sr)
    for j in range(int(.085*sr)):
        k=start2+j
        if k>=n: break
        q=j/sr
        x[k]+=gain*.30*math.sin(2*math.pi*740*q)*math.exp(-q*48)

def add_swish(t, gain=.17):
    start=int(t*sr); length=int(.30*sr)
    for j in range(length):
        k=start+j
        if k>=n: break
        q=j/sr; p=q/.30
        env=(math.sin(math.pi*p)**1.4)
        # descending filtered-noise-like sweep with a clean tonal air layer
        noise=(random.random()*2-1)*.38
        tone=math.sin(2*math.pi*(950-480*p)*q)*.34
        x[k]+=gain*env*(noise+tone)

# A small click accent on title arrival, then restrained page-transition swishes.
for i,t in enumerate([.12,4.0,8.0,12.0,16.0]):
    add_swish(t-.13, .18 if i else .11)
    add_click(t, .29 if i else .20)
# Two light interaction ticks inside the feature montage.
for t in [5.45,6.72,9.25,10.65,13.25,14.55]: add_click(t,.115)
# fade in/out and conservative peak normalization
for i in range(n):
    t=i/sr
    fade=min(1,t/.16,(duration-t)/.5)
    x[i]*=max(0,fade)
peak=max(abs(v) for v in x) or 1
scale=.84/peak
with wave.open('promo-video/点击与转场音效.wav','wb') as f:
    f.setnchannels(2); f.setsampwidth(2); f.setframerate(sr)
    frames=bytearray()
    for v in x:
        s=max(-32767,min(32767,int(v*scale*32767)))
        frames.extend(struct.pack('<hh',s,s))
    f.writeframes(frames)
