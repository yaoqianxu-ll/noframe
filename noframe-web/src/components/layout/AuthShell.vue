<template>
  <div class="auth-shell grain">
    <ThemeToggle class="auth-theme" />
    <aside class="auth-visual">
      <div class="auth-orbit auth-orbit--one" />
      <div class="auth-orbit auth-orbit--two" />
      <div class="auth-glow" />
      <div class="relative z-10 flex h-full flex-col justify-between p-8 md:p-14">
        <RouterLink to="/" class="flex items-center gap-3">
          <span class="grid h-10 w-10 place-items-center bg-acid font-display text-xl font-bold text-ink">N</span>
          <span class="font-display text-sm font-semibold tracking-[0.3em]">NOFRAME</span>
        </RouterLink>
        <div>
          <p class="eyebrow mb-6">PERSONAL DIGITAL LAB</p>
          <h1 class="display-title text-[clamp(3rem,7vw,7rem)] leading-[0.9]">
            打破<br />
            <span class="text-acid">框架</span>
          </h1>
          <p class="mt-8 max-w-sm text-sm leading-relaxed text-paper/45">
            在代码、设计与创造力之间游走。登录后可以评论、点赞与收藏，也可以管理你的数字世界。
          </p>
        </div>
        <p class="font-mono text-[10px] uppercase tracking-[0.3em] text-paper/25">NOFRAME © {{ new Date().getFullYear() }}</p>
      </div>
    </aside>
    <main class="auth-form-wrap">
      <div class="w-full max-w-md">
        <slot />
      </div>
    </main>
  </div>
</template>

<script setup lang="ts">
import { RouterLink } from 'vue-router'
import ThemeToggle from '@/components/ThemeToggle.vue'
</script>

<style scoped>
.auth-shell {
  position: relative;
  display: grid;
  min-height: 100vh;
  grid-template-columns: 1.1fr 1fr;
  background: rgb(var(--ink-rgb));
}
.auth-visual {
  position: relative;
  overflow: hidden;
  border-right: 1px solid rgb(var(--paper-rgb) / 0.08);
  background:
    radial-gradient(circle at 20% 80%, rgb(var(--acid-rgb) / 0.12), transparent 45%),
    radial-gradient(circle at 80% 15%, rgb(var(--ember-rgb) / 0.1), transparent 40%),
    rgb(var(--ink-rgb));
}
.auth-orbit {
  position: absolute;
  border: 1px solid rgb(var(--paper-rgb) / 0.08);
  border-radius: 999px;
}
.auth-orbit--one {
  width: 78vw;
  height: 78vw;
  right: -46vw;
  top: -18vw;
}
.auth-orbit--two {
  width: 52vw;
  height: 52vw;
  left: -18vw;
  bottom: -22vw;
  border-color: rgb(var(--acid-rgb) / 0.14);
}
.auth-glow {
  position: absolute;
  width: 420px;
  height: 420px;
  right: 10%;
  bottom: 12%;
  background: rgb(var(--acid-rgb) / 0.08);
  filter: blur(120px);
}
.auth-theme {
  position: fixed;
  top: 24px;
  right: 28px;
  z-index: 30;
}
.auth-form-wrap {
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 40px 28px;
}
@media (max-width: 900px) {
  .auth-shell {
    grid-template-columns: 1fr;
  }
  .auth-visual {
    display: none;
  }
}
</style>
