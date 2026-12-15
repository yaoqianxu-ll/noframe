<template>
  <RouterLink
    v-if="!hidden"
    to="/ask"
    class="ai-mascot"
    aria-label="打开 NOFRAME AI 助手"
    title="问问 NOFRAME AI"
  >
    <span class="mascot-tip">问问我 ↗</span>
    <span class="mascot-frame">
      <img src="/ai-mascot.gif" alt="" width="88" height="88" draggable="false" />
      <span class="mascot-badge">AI</span>
    </span>
  </RouterLink>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { RouterLink, useRoute } from 'vue-router'

const route = useRoute()
const hidden = computed(() => ['ask', 'studio', 'chat', 'notifications'].includes(String(route.name)))
</script>

<style scoped>
.ai-mascot {
  position: fixed;
  right: 24px;
  bottom: 24px;
  z-index: 70;
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 8px;
  text-decoration: none;
  animation: mascot-float 3.4s ease-in-out infinite;
}
.mascot-frame {
  position: relative;
  display: block;
  width: 88px;
  height: 88px;
  filter: drop-shadow(0 14px 26px rgb(0 0 0 / 0.35));
  transition: transform 0.25s cubic-bezier(0.22, 1, 0.36, 1), filter 0.25s;
}
.mascot-frame img {
  display: block;
  width: 100%;
  height: 100%;
  user-select: none;
}
.ai-mascot:hover .mascot-frame,
.ai-mascot:focus-visible .mascot-frame {
  transform: translateY(-4px) scale(1.06) rotate(-2deg);
  filter: drop-shadow(0 18px 32px rgb(var(--acid-rgb) / 0.22));
}
.mascot-badge {
  position: absolute;
  right: 2px;
  bottom: 6px;
  padding: 2px 6px;
  border: 1.5px solid rgb(var(--ink-rgb));
  background: rgb(var(--acid-rgb));
  color: rgb(var(--ink-rgb));
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 8px;
  font-weight: 700;
  letter-spacing: 0.08em;
  line-height: 1.2;
  box-shadow: 0 4px 10px rgb(0 0 0 / 0.25);
}
.mascot-tip {
  padding: 6px 10px;
  border: 1px solid rgb(var(--paper-rgb) / 0.15);
  background: rgb(var(--surface-rgb) / 0.92);
  color: rgb(var(--paper-rgb) / 0.75);
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.08em;
  white-space: nowrap;
  opacity: 0;
  transform: translateY(4px);
  transition: opacity 0.2s, transform 0.2s;
  pointer-events: none;
  backdrop-filter: blur(8px);
}
.ai-mascot:hover .mascot-tip,
.ai-mascot:focus-visible .mascot-tip {
  opacity: 1;
  transform: translateY(0);
}
@keyframes mascot-float {
  0%, 100% { transform: translateY(0); }
  50% { transform: translateY(-6px); }
}
@media (prefers-reduced-motion: reduce) {
  .ai-mascot {
    animation: none;
  }
  .mascot-frame {
    transition: none;
  }
}
@media (max-width: 640px) {
  .ai-mascot {
    right: 14px;
    bottom: 16px;
  }
  .mascot-frame {
    width: 72px;
    height: 72px;
  }
  .mascot-tip {
    display: none;
  }
}
</style>
