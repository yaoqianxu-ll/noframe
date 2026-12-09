<template>
  <div class="light-rays" aria-hidden="true">
    <div class="beam-layer beam-layer-a" />
    <div class="beam-layer beam-layer-b" />
    <div class="beam-glow" />
  </div>
</template>

<style scoped>
.light-rays {
  position: absolute;
  inset: -35% -25% 0;
  z-index: -1;
  overflow: hidden;
  pointer-events: none;
  isolation: isolate;
}
.beam-layer {
  position: absolute;
  left: 50%;
  top: -55%;
  width: 180vmax;
  height: 180vmax;
  transform: translateX(-50%);
  background: conic-gradient(
    from 180deg at 50% 50%,
    transparent 0deg,
    rgb(var(--acid-rgb) / 0.14) 7deg,
    transparent 17deg,
    transparent 35deg,
    rgb(var(--scrim-text-rgb) / 0.07) 45deg,
    transparent 58deg,
    transparent 91deg,
    rgb(var(--ember-rgb) / 0.1) 101deg,
    transparent 114deg,
    transparent 160deg,
    rgb(var(--acid-rgb) / 0.08) 170deg,
    transparent 184deg
  );
  -webkit-mask-image: radial-gradient(ellipse at 50% 28%, black 0%, rgba(0, 0, 0, 0.45) 34%, transparent 68%);
  mask-image: radial-gradient(ellipse at 50% 28%, black 0%, rgba(0, 0, 0, 0.45) 34%, transparent 68%);
  animation: rays-turn 46s linear infinite;
}
.beam-layer-b {
  background: conic-gradient(
    from 0deg at 50% 50%,
    transparent 0deg,
    rgb(var(--paper-rgb) / 0.05) 12deg,
    transparent 24deg,
    transparent 70deg,
    rgb(var(--acid-rgb) / 0.08) 82deg,
    transparent 96deg
  );
  animation-duration: 68s;
  animation-direction: reverse;
  opacity: 0.7;
}
.beam-glow {
  position: absolute;
  left: 50%;
  top: 0;
  width: 70vw;
  height: 32vw;
  transform: translateX(-50%);
  background: radial-gradient(ellipse at 50% 0%, rgb(var(--acid-rgb) / 0.12), transparent 65%);
  filter: blur(40px);
}
@keyframes rays-turn {
  from {
    transform: translateX(-50%) rotate(0deg);
  }
  to {
    transform: translateX(-50%) rotate(360deg);
  }
}
@media (prefers-reduced-motion: reduce) {
  .beam-layer {
    animation: none;
  }
}
</style>
