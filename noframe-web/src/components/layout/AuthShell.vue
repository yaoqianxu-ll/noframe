<template>
  <div class="auth-shell grain">
    <div class="auth-ambient" aria-hidden="true">
      <Aurora
        class="auth-layer"
        :color-stops="auroraStops"
        :speed="0.28"
        :height="0.52"
        :amplitude="0.9"
        :blend="0.6"
        :layers="2"
        :glow="0.55"
        :brightness="theme.isDark ? 0.95 : 0.85"
        :opacity="theme.isDark ? 0.24 : 0.14"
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
        :light-spread="theme.isDark ? 0.5 : 0.6"
        :ray-length="2.4"
        :ray-density="1.2"
        :ray-sharpness="theme.isDark ? 0.62 : 0.55"
        :glow="theme.isDark ? 0.32 : 0.45"
        :haze="theme.isDark ? 0.06 : 0.03"
        :atmosphere="theme.isDark ? 0.6 : 0.2"
        :intensity="theme.isDark ? 0.8 : 1.1"
        :saturation="theme.isDark ? 0.28 : 0.14"
        :fade-distance="1.2"
        :opacity="theme.isDark ? 0.7 : 0.9"
        :light-mode="!theme.isDark"
        :follow-mouse="false"
        :cursor-shadow="false"
        :click-pulse="false"
      />
      <Particles
        class="auth-layer"
        :particle-count="theme.isDark ? 90 : 70"
        :particle-spread="12"
        :speed="0.04"
        :particle-colors="particleColors"
        :particle-base-size="48"
        :size-randomness="1.1"
        :glow="theme.isDark ? 0.55 : 0.12"
        :twinkle="0.5"
        :opacity="theme.isDark ? 0.65 : 0.45"
        :light-mode="!theme.isDark"
        :move-particles-on-hover="false"
        :connections="false"
        :click-burst="false"
        :depth-of-field="0.4"
        :camera-distance="18"
        :intro="true"
      />
    </div>
    <ClickSpark />
    <ThemeToggle class="auth-theme" />
    <aside class="auth-visual">
      <div class="auth-orbit auth-orbit--one" />
      <div class="auth-orbit auth-orbit--two" />
      <div class="auth-glow" />
      <div class="relative z-10 flex h-full flex-col justify-between p-8 md:p-14">
        <RouterLink to="/" class="auth-brand flex items-center gap-3">
          <img src="/brand-mark.svg" alt="NOFRAME" class="auth-brand-mark" />
          <span class="font-display text-sm font-semibold tracking-[0.3em]">NOFRAME</span>
        </RouterLink>
        <div class="auth-copy">
          <p class="eyebrow auth-eyebrow mb-6">
            <TextType :words="['PERSONAL DIGITAL LAB', 'CODE / DESIGN / EXPERIMENT', 'NO FRAME, NO LIMITS']" />
          </p>
          <h1 class="display-title text-[clamp(3rem,7vw,7rem)] leading-[0.9]">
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
  theme.isDark ? ['#c8ff2e', '#1fbf9a', '#c8ff2e'] : ['#7d9a00', '#9fd400', '#7d9a00'],
)
const raysColor = computed(() => (theme.isDark ? '#f2ffd8' : '#ffffff'))
const particleColors = computed(() =>
  theme.isDark ? ['#c8ff2e', '#e9ffbe'] : ['#141418', '#5c6068'],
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
}
@media (prefers-reduced-motion: reduce) {
  .auth-orbit--one,
  .auth-orbit--two,
  .auth-glow,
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
