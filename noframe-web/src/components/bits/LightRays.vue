<template>
  <div class="light-rays" aria-hidden="true">
    <span v-for="beam in beams" :key="beam.key" class="beam" :class="beam.key" :style="beam.style" />
    <div class="glow" />
  </div>
</template>

<script setup lang="ts">
const beams = [
  { key: 'a', style: { left: '22%', width: '3.2vw', animationDelay: '0s' } },
  { key: 'b', style: { left: '33%', width: '1.6vw', animationDelay: '-4s' } },
  { key: 'c', style: { left: '47%', width: '2.2vw', animationDelay: '-9s' } },
  { key: 'd', style: { left: '61%', width: '4.2vw', animationDelay: '-2s' } },
  { key: 'e', style: { left: '72%', width: '1.4vw', animationDelay: '-12s' } },
]
</script>

<style scoped>
.light-rays {
  position: absolute;
  inset: -20% -10% 0;
  overflow: hidden;
  pointer-events: none;
  isolation: isolate;
}
.beam {
  position: absolute;
  top: -30%;
  height: 155%;
  transform-origin: top center;
  filter: blur(9px);
  background: linear-gradient(
    90deg,
    transparent 0%,
    var(--fx-beam) 38%,
    var(--fx-beam) 62%,
    transparent 100%
  );
  mask-image: linear-gradient(
    to bottom,
    rgb(0 0 0 / 0) 4%,
    rgb(0 0 0 / 0.45) 16%,
    rgb(0 0 0 / 0.85) 45%,
    rgb(0 0 0 / 0.2) 80%,
    transparent 96%
  );
  -webkit-mask-image: linear-gradient(
    to bottom,
    rgb(0 0 0 / 0) 4%,
    rgb(0 0 0 / 0.45) 16%,
    rgb(0 0 0 / 0.85) 45%,
    rgb(0 0 0 / 0.2) 80%,
    transparent 96%
  );
  will-change: transform, opacity;
  animation: beam-sway 26s ease-in-out infinite alternate;
}
.beam.b,
.beam.e {
  background: linear-gradient(
    90deg,
    transparent 0%,
    var(--fx-beam-alt) 40%,
    var(--fx-beam-alt) 60%,
    transparent 100%
  );
}
.beam.b {
  animation-duration: 19s;
}
.beam.c {
  animation-duration: 31s;
}
.beam.d {
  animation-duration: 23s;
}
.beam.e {
  animation-duration: 17s;
  filter: blur(7px);
}
.glow {
  position: absolute;
  left: 50%;
  top: -8%;
  width: 62vw;
  height: 30vw;
  transform: translateX(-50%);
  background: radial-gradient(ellipse at 50% 40%, var(--fx-glow), transparent 70%);
  filter: blur(20px);
}
@keyframes beam-sway {
  from { transform: rotate(-19deg) translateX(-1.4vw); opacity: 0.65; }
  to { transform: rotate(-15deg) translateX(1.6vw); opacity: 1; }
}
/* 纯白主题下光柱会变成灰色污渍，改为只保留顶部光晕 */
[data-theme='light'] .beam {
  display: none;
}
@media (prefers-reduced-motion: reduce) {
  .beam { animation: none; transform: rotate(-17deg); }
}
@media (max-width: 768px) {
  .beam { filter: blur(6px); }
  .beam.b,
  .beam.e { display: none; }
  .glow { width: 110vw; height: 48vw; }
}
</style>
