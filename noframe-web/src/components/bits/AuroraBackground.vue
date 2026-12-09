<template>
  <div class="aurora" aria-hidden="true">
    <div class="blob blob-a" />
    <div class="blob blob-b" />
    <div class="blob blob-c" />
    <div class="grid-overlay" />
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
  filter: blur(90px);
  opacity: 0.5;
  will-change: transform;
}
.blob-a {
  width: 52vw;
  height: 52vw;
  left: -12vw;
  top: -18vw;
  background: radial-gradient(circle at 30% 30%, rgb(var(--acid-rgb) / 0.28), transparent 65%);
  animation: drift-a 22s ease-in-out infinite alternate;
}
.blob-b {
  width: 42vw;
  height: 42vw;
  right: -10vw;
  bottom: -16vw;
  background: radial-gradient(circle at 60% 40%, rgb(var(--ember-rgb) / 0.2), transparent 66%);
  animation: drift-b 26s ease-in-out infinite alternate;
}
.blob-c {
  width: 30vw;
  height: 30vw;
  left: 38%;
  top: 24%;
  background: radial-gradient(circle at 50% 50%, rgba(120, 120, 255, 0.14), transparent 70%);
  animation: drift-c 30s ease-in-out infinite alternate;
}
.grid-overlay {
  position: absolute;
  inset: 0;
  background-image:
    linear-gradient(rgb(var(--paper-rgb) / 0.045) 1px, transparent 1px),
    linear-gradient(90deg, rgb(var(--paper-rgb) / 0.045) 1px, transparent 1px);
  background-size: 72px 72px;
  mask-image: radial-gradient(circle at 50% 35%, black 0%, transparent 78%);
  -webkit-mask-image: radial-gradient(circle at 50% 35%, black 0%, transparent 78%);
}
@keyframes drift-a {
  from { transform: translate3d(0, 0, 0) scale(1); }
  to { transform: translate3d(8vw, 6vw, 0) scale(1.15); }
}
@keyframes drift-b {
  from { transform: translate3d(0, 0, 0) scale(1.05); }
  to { transform: translate3d(-6vw, -5vw, 0) scale(0.95); }
}
@keyframes drift-c {
  from { transform: translate3d(0, 0, 0); }
  to { transform: translate3d(-4vw, 6vw, 0); }
}
@media (prefers-reduced-motion: reduce) {
  .blob { animation: none; }
}
@media (max-width: 768px) {
  .blob { filter: blur(60px); opacity: 0.38; }
}
</style>
