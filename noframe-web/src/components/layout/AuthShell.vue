<template>
  <div class="auth-shell grain">
    <div class="auth-ambient" aria-hidden="true">
      <Aurora
        class="auth-layer"
        :color-stops="auroraStops"
        :speed="0.28"
        :height="theme.isDark ? 0.52 : 0.58"
        :amplitude="0.9"
        :blend="0.6"
        :layers="2"
        :glow="theme.isDark ? 0.55 : 0.62"
        :brightness="theme.isDark ? 0.95 : 1"
        :opacity="theme.isDark ? 0.24 : 0.26"
        :light-mode="!theme.isDark"
        direction="bottom"
        :mouse-interaction="false"
        :intro="true"
      />
      <LightRays
        class="auth-layer"
        rays-origin="top-center"
        :rays-color="raysColor"
        :rays-speed="0.22"
        :light-spread="theme.isDark ? 0.5 : 0.66"
        :ray-length="2.4"
        :ray-density="theme.isDark ? 1.2 : 1.05"
        :ray-sharpness="theme.isDark ? 0.62 : 0.46"
        :glow="theme.isDark ? 0.32 : 0.58"
        :haze="theme.isDark ? 0.06 : 0.02"
        :atmosphere="theme.isDark ? 0.6 : 0.3"
        :intensity="theme.isDark ? 0.8 : 0.9"
        :saturation="theme.isDark ? 0.28 : 0.55"
        :fade-distance="1.2"
        :opacity="theme.isDark ? 0.7 : 0.55"
        :light-mode="!theme.isDark"
        :follow-mouse="false"
        :cursor-shadow="false"
        :click-pulse="false"
      />
      <Particles
        class="auth-layer"
        :particle-count="theme.isDark ? 90 : 100"
        :particle-spread="12"
        :speed="theme.isDark ? 0.04 : 0.05"
        :particle-colors="particleColors"
        :particle-base-size="theme.isDark ? 48 : 42"
        :size-randomness="1.1"
        :glow="theme.isDark ? 0.55 : 0.25"
        :twinkle="theme.isDark ? 0.5 : 0.7"
        :opacity="theme.isDark ? 0.65 : 0.8"
        :light-mode="!theme.isDark"
        :move-particles-on-hover="false"
        :connections="false"
        :click-burst="false"
        :depth-of-field="theme.isDark ? 0.4 : 0.3"
        :camera-distance="18"
        :intro="true"
      />
    </div>
    <ClickSpark />
    <ThemeToggle class="auth-theme" />
    <aside class="auth-visual">
      <div class="auth-grid" />
      <div class="auth-sun" />
      <div class="auth-halftone" />
      <div class="auth-orbit auth-orbit--one" />
      <div class="auth-orbit auth-orbit--two" />
      <div class="auth-orbit auth-orbit--three" />
      <div class="auth-glow" />
      <span class="auth-vertical" aria-hidden="true">NO FRAME · NO LIMITS · {{ new Date().getFullYear() }}</span>
      <div class="relative z-10 flex h-full flex-col justify-between p-8 md:p-14">
        <RouterLink to="/" class="auth-brand flex items-center gap-3">
          <img src="/brand-mark.svg" alt="NOFRAME" class="auth-brand-mark" />
          <span class="font-display text-sm font-semibold tracking-[0.3em]">NOFRAME</span>
        </RouterLink>
        <div class="auth-copy">
          <p class="eyebrow auth-eyebrow mb-6">
            <TextType :words="['PERSONAL DIGITAL LAB', 'CODE / DESIGN / EXPERIMENT', 'NO FRAME, NO LIMITS']" />
          </p>
          <h1 class="display-title auth-title text-[clamp(3rem,7vw,7rem)] leading-[0.9]">
            打破<br />
            <span class="text-acid">框架</span>
          </h1>
          <p class="auth-lead mt-8 max-w-sm text-sm leading-relaxed text-paper/55">
            在代码、设计与创造力之间游走。登录后可以评论、点赞与收藏，也可以管理你的数字世界。
          </p>
        </div>
        <p class="auth-foot flex items-center gap-2 font-mono text-[10px] uppercase tracking-[0.3em] text-paper/25">
          <span class="auth-dot" />
          NOFRAME © {{ new Date().getFullYear() }}
        </p>
      </div>
    </aside>
    <main class="auth-form-wrap">
      <div class="auth-panel w-full max-w-md">
        <slot />
      </div>
    </main>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { RouterLink } from 'vue-router'
import Aurora from '@/components/bits/vuebits/Aurora.vue'
import LightRays from '@/components/bits/vuebits/LightRays.vue'
import Particles from '@/components/bits/vuebits/Particles.vue'
import ClickSpark from '@/components/bits/ClickSpark.vue'
import TextType from '@/components/bits/TextType.vue'
import ThemeToggle from '@/components/ThemeToggle.vue'
import { useThemeStore } from '@/stores/theme'

const theme = useThemeStore()
const auroraStops = computed(() =>
  theme.isDark ? ['#c8ff2e', '#1fbf9a', '#c8ff2e'] : ['#b8ef3a', '#2dd4bf', '#fde047'],
)
const raysColor = computed(() => (theme.isDark ? '#f2ffd8' : '#9ad612'))
const particleColors = computed(() =>
  theme.isDark ? ['#c8ff2e', '#e9ffbe'] : ['#5c7a00', '#0f766e'],
)
</script>

<style scoped>
.auth-shell {
  position: relative;
  display: grid;
  min-height: 100vh;
  grid-template-columns: 1.1fr 1fr;
  background: rgb(var(--ink-rgb));
  overflow: hidden;
}
.auth-ambient {
  position: absolute;
  inset: 0;
  z-index: 0;
  pointer-events: none;
}
.auth-layer {
  position: absolute;
  inset: 0;
}
/* 日间装饰层：网格、太阳、半调与轨道环只在亮色出现，暗色保持原样 */
.auth-grid,
.auth-sun,
.auth-halftone,
.auth-orbit--three,
.auth-vertical {
  display: none;
}
.auth-visual {
  position: relative;
  z-index: 1;
  overflow: hidden;
  border-right: 1px solid rgb(var(--paper-rgb) / 0.08);
  background:
    radial-gradient(circle at 20% 80%, rgb(var(--acid-rgb) / 0.16), transparent 45%),
    radial-gradient(circle at 80% 15%, rgb(var(--ember-rgb) / 0.12), transparent 40%),
    linear-gradient(180deg, rgb(var(--ink-rgb) / 0.28), rgb(var(--ink-rgb) / 0.52));
}
.auth-orbit {
  position: absolute;
  border: 1px solid rgb(var(--paper-rgb) / 0.08);
  border-radius: 999px;
  will-change: transform;
}
.auth-orbit--one {
  width: 78vw;
  height: 78vw;
  right: -46vw;
  top: -18vw;
  animation: auth-orbit-drift 26s ease-in-out infinite alternate;
}
.auth-orbit--two {
  width: 52vw;
  height: 52vw;
  left: -18vw;
  bottom: -22vw;
  border-color: rgb(var(--acid-rgb) / 0.14);
  animation: auth-orbit-drift 34s ease-in-out infinite alternate-reverse;
}
.auth-glow {
  position: absolute;
  width: 420px;
  height: 420px;
  right: 10%;
  bottom: 12%;
  background: rgb(var(--acid-rgb) / 0.08);
  filter: blur(120px);
  animation: auth-glow-pulse 9s ease-in-out infinite;
}
[data-theme='light'] .auth-visual {
  border-right-color: rgb(var(--paper-rgb) / 0.1);
  background:
    radial-gradient(circle at 16% 82%, rgb(var(--fx-acid-rgb) / 0.24), transparent 48%),
    radial-gradient(circle at 84% 10%, rgb(var(--fx-amber-rgb) / 0.2), transparent 46%),
    linear-gradient(180deg, rgb(var(--surface-rgb) / 0.82), rgb(var(--surface-3-rgb) / 0.92));
}
[data-theme='light'] .auth-grid {
  display: block;
  position: absolute;
  inset: 0;
  background-image:
    linear-gradient(rgb(var(--paper-rgb) / 0.055) 1px, transparent 1px),
    linear-gradient(90deg, rgb(var(--paper-rgb) / 0.055) 1px, transparent 1px);
  background-size: 64px 64px;
  mask-image: radial-gradient(ellipse 78% 72% at 32% 42%, black 8%, transparent 78%);
  -webkit-mask-image: radial-gradient(ellipse 78% 72% at 32% 42%, black 8%, transparent 78%);
}
[data-theme='light'] .auth-sun {
  display: block;
  position: absolute;
  top: -22%;
  right: -18%;
  width: 78%;
  aspect-ratio: 1;
  border-radius: 999px;
  background: radial-gradient(
    circle at 50% 50%,
    rgb(var(--fx-amber-rgb) / 0.34),
    rgb(var(--fx-acid-rgb) / 0.2) 38%,
    transparent 68%
  );
  filter: blur(46px);
  animation: auth-sun-breathe 13s ease-in-out infinite;
}
[data-theme='light'] .auth-halftone {
  display: block;
  position: absolute;
  left: -12%;
  bottom: -16%;
  width: 70%;
  aspect-ratio: 1;
  background-image: radial-gradient(rgb(var(--paper-rgb) / 0.24) 1.1px, transparent 1.1px);
  background-size: 9px 9px;
  mask-image: radial-gradient(circle at 34% 64%, black 0%, rgb(0 0 0 / 0.5) 36%, transparent 68%);
  -webkit-mask-image: radial-gradient(circle at 34% 64%, black 0%, rgb(0 0 0 / 0.5) 36%, transparent 68%);
  opacity: 0.5;
}
[data-theme='light'] .auth-orbit--three {
  display: block;
  position: absolute;
  left: 6%;
  top: 20%;
  width: 68%;
  aspect-ratio: 1;
  border: 1px dashed rgb(var(--fx-acid-rgb) / 0.45);
  border-radius: 999px;
  animation: auth-ring-spin 52s linear infinite;
}
[data-theme='light'] .auth-orbit--three::after {
  content: '';
  position: absolute;
  top: -4px;
  left: 50%;
  width: 8px;
  height: 8px;
  border-radius: 999px;
  background: rgb(var(--fx-acid-rgb));
  box-shadow: 0 0 18px rgb(var(--fx-acid-rgb) / 0.9);
  transform: translateX(-50%);
}
[data-theme='light'] .auth-orbit--one {
  border-color: rgb(var(--paper-rgb) / 0.12);
}
[data-theme='light'] .auth-orbit--two {
  border-color: rgb(var(--acid-rgb) / 0.22);
}
[data-theme='light'] .auth-glow {
  background: rgb(var(--fx-acid-rgb) / 0.16);
}
[data-theme='light'] .auth-vertical {
  display: block;
  position: absolute;
  right: 20px;
  top: 50%;
  transform: translateY(-50%);
  writing-mode: vertical-rl;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.38em;
  text-transform: uppercase;
  color: rgb(var(--paper-rgb) / 0.28);
}
[data-theme='light'] .auth-title {
  text-shadow: 0.035em 0.045em 0 rgb(var(--fx-acid-rgb) / 0.45);
}
[data-theme='light'] .auth-lead {
  color: rgb(var(--paper-rgb) / 0.62);
}
.auth-theme {
  position: fixed;
  top: 24px;
  right: 28px;
  z-index: 30;
}
.auth-form-wrap {
  position: relative;
  z-index: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 40px 28px;
  background: radial-gradient(
    120% 95% at 50% 42%,
    rgb(var(--ink-rgb) / 0.78) 0%,
    rgb(var(--ink-rgb) / 0.52) 58%,
    rgb(var(--ink-rgb) / 0.16) 100%
  );
}
[data-theme='light'] .auth-form-wrap {
  background: radial-gradient(
    120% 95% at 50% 42%,
    rgb(var(--surface-rgb) / 0.92) 0%,
    rgb(var(--surface-rgb) / 0.56) 58%,
    rgb(var(--ink-rgb) / 0.12) 100%
  );
}
[data-theme='light'] .auth-panel {
  padding: 38px 34px;
  border: 1px solid rgb(var(--paper-rgb) / 0.1);
  background: rgb(var(--surface-rgb) / 0.72);
  backdrop-filter: blur(16px);
  box-shadow:
    0 30px 70px -44px rgb(52 43 24 / 0.45),
    12px 12px 0 rgb(var(--fx-acid-rgb) / 0.16);
}
.auth-panel {
  animation: auth-fade 0.5s ease both;
}
.auth-panel > :slotted(*) {
  animation: auth-rise 0.85s cubic-bezier(0.16, 1, 0.3, 1) both;
}
.auth-panel > :slotted(*:nth-child(2)) {
  animation-delay: 0.06s;
}
.auth-panel > :slotted(*:nth-child(3)) {
  animation-delay: 0.12s;
}
.auth-panel > :slotted(*:nth-child(4)) {
  animation-delay: 0.18s;
}
.auth-panel > :slotted(*:nth-child(5)) {
  animation-delay: 0.24s;
}
.auth-panel > :slotted(*:nth-child(6)) {
  animation-delay: 0.3s;
}
.auth-brand {
  animation: auth-fade 0.9s ease 0.1s both;
}
.auth-brand-mark {
  width: 40px;
  height: 40px;
  flex: none;
  border-radius: 10px;
  box-shadow:
    0 0 0 1px rgb(var(--paper-rgb) / 0.12),
    0 6px 18px rgb(0 0 0 / 0.28);
}
.auth-eyebrow {
  animation: auth-rise 0.9s cubic-bezier(0.16, 1, 0.3, 1) 0.18s both;
}
.auth-copy h1 {
  animation: auth-rise 0.9s cubic-bezier(0.16, 1, 0.3, 1) 0.28s both;
}
.auth-lead {
  animation: auth-rise 0.9s cubic-bezier(0.16, 1, 0.3, 1) 0.4s both;
}
.auth-foot {
  animation: auth-fade 1s ease 0.6s both;
}
.auth-dot {
  display: inline-block;
  width: 5px;
  height: 5px;
  border-radius: 999px;
  background: rgb(var(--acid-rgb));
  box-shadow: 0 0 12px rgb(var(--acid-rgb) / 0.8);
  animation: auth-dot-pulse 2.4s ease-in-out infinite;
}
@keyframes auth-rise {
  from {
    opacity: 0;
    transform: translateY(26px);
  }
  to {
    opacity: 1;
    transform: none;
  }
}
@keyframes auth-fade {
  from {
    opacity: 0;
  }
  to {
    opacity: 1;
  }
}
@keyframes auth-orbit-drift {
  from {
    transform: translate3d(0, 0, 0) scale(1);
    opacity: 0.55;
  }
  to {
    transform: translate3d(-2vw, 2vw, 0) scale(1.04);
    opacity: 1;
  }
}
@keyframes auth-glow-pulse {
  0%,
  100% {
    opacity: 0.6;
    transform: scale(1);
  }
  50% {
    opacity: 1;
    transform: scale(1.12);
  }
}
@keyframes auth-dot-pulse {
  0%,
  100% {
    opacity: 1;
    box-shadow: 0 0 12px rgb(var(--acid-rgb) / 0.8);
  }
  50% {
    opacity: 0.35;
    box-shadow: 0 0 4px rgb(var(--acid-rgb) / 0.3);
  }
}
@keyframes auth-sun-breathe {
  0%,
  100% {
    opacity: 0.75;
    transform: scale(1);
  }
  50% {
    opacity: 1;
    transform: scale(1.06);
  }
}
@keyframes auth-ring-spin {
  to {
    transform: rotate(360deg);
  }
}
@media (max-width: 900px) {
  .auth-shell {
    grid-template-columns: 1fr;
  }
  .auth-visual {
    display: none;
  }
  .auth-form-wrap {
    padding: 72px 22px 48px;
    background: radial-gradient(
      120% 80% at 50% 32%,
      rgb(var(--ink-rgb) / 0.7) 0%,
      rgb(var(--ink-rgb) / 0.42) 62%,
      rgb(var(--ink-rgb) / 0.08) 100%
    );
  }
  [data-theme='light'] .auth-form-wrap {
    background: radial-gradient(
      120% 80% at 50% 32%,
      rgb(var(--surface-rgb) / 0.86) 0%,
      rgb(var(--surface-rgb) / 0.52) 62%,
      rgb(var(--ink-rgb) / 0.08) 100%
    );
  }
  [data-theme='light'] .auth-panel {
    padding: 28px 22px;
  }
}
@media (prefers-reduced-motion: reduce) {
  .auth-orbit--one,
  .auth-orbit--two,
  .auth-orbit--three,
  .auth-glow,
  .auth-sun,
  .auth-dot {
    animation: none;
  }
  .auth-panel,
  .auth-panel > :slotted(*),
  .auth-brand,
  .auth-eyebrow,
  .auth-copy h1,
  .auth-lead,
  .auth-foot {
    animation: none;
  }
}
</style>
