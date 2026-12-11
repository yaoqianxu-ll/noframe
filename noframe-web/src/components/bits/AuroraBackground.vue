<template>
  <div class="aurora" aria-hidden="true">
    <div class="blob blob-a" />
    <div class="blob blob-b" />
    <div class="grid-overlay" />
    <div class="vignette" />
  </div>
</template>

<style scoped>
.aurora {
  position: absolute;
  inset: 0;
  overflow: hidden;
  pointer-events: none;
}
.blob {
  position: absolute;
  border-radius: 9999px;
  filter: blur(var(--fx-aura-blur, 80px));
  will-change: transform;
}
.blob-a {
  width: 46vw;
  height: 46vw;
  left: -14vw;
  top: -20vw;
  background: radial-gradient(circle at 40% 40%, var(--fx-aura-1), transparent 68%);
  animation: drift-a 26s ease-in-out infinite alternate;
}
.blob-b {
  width: 36vw;
  height: 36vw;
  right: -12vw;
  top: 8%;
  background: radial-gradient(circle at 50% 50%, var(--fx-aura-2), transparent 70%);
  animation: drift-b 34s ease-in-out infinite alternate;
}
.grid-overlay {
  position: absolute;
  inset: 0;
  background-image: radial-gradient(rgb(var(--paper-rgb) / var(--fx-grid-alpha, 0.06)) 1px, transparent 1px);
  background-size: var(--fx-grid-size, 28px) var(--fx-grid-size, 28px);
  mask-image: radial-gradient(ellipse 75% 65% at 50% 30%, black 10%, transparent 78%);
  -webkit-mask-image: radial-gradient(ellipse 75% 65% at 50% 30%, black 10%, transparent 78%);
}
.vignette {
  position: absolute;
  inset: 0;
  background: radial-gradient(ellipse 120% 90% at 50% 20%, transparent 45%, rgb(var(--ink-rgb) / 0.55) 100%);
}
[data-theme='light'] .vignette {
  background: radial-gradient(ellipse 120% 90% at 50% 20%, transparent 55%, rgb(var(--ink-rgb) / 0.85) 100%);
}
@keyframes drift-a {
  from { transform: translate3d(0, 0, 0) scale(1); }
  to { transform: translate3d(6vw, 4vw, 0) scale(1.12); }
}
@keyframes drift-b {
  from { transform: translate3d(0, 0, 0) scale(1.06); }
  to { transform: translate3d(-5vw, 5vw, 0) scale(0.94); }
}
@media (prefers-reduced-motion: reduce) {
  .blob { animation: none; }
}
@media (max-width: 768px) {
  .blob { filter: blur(48px); }
  .blob-b { display: none; }
}
</style>
