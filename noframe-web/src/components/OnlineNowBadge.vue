<template>
  <div v-if="visible" class="online-now" :title="tooltip">
    <span class="online-dot" aria-hidden="true" />
    <span class="online-text">
      {{ online }} 人在线
      <template v-if="primaryReading">
        <span class="online-sep">·</span>
        正在读《{{ primaryReading.title }}》
        <span v-if="extraReading > 0"> +{{ extraReading }}</span>
      </template>
    </span>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { usePresence } from '@/composables/usePresence'

const { summary } = usePresence()

const online = computed(() => summary.value?.online ?? 0)
const reading = computed(() => summary.value?.reading ?? [])
const visible = computed(() => online.value > 0)
const primaryReading = computed(() => reading.value[0] ?? null)
const extraReading = computed(() => Math.max(0, reading.value.length - 1))

const tooltip = computed(() => {
  if (!reading.value.length) return `${online.value} 人在线`
  return reading.value.map((item) => `${item.title}（${item.count} 人）`).join('\n')
})
</script>

<style scoped>
.online-now {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  font-family: 'JetBrains Mono', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 11px;
  letter-spacing: 0.04em;
  color: rgb(var(--paper-rgb) / 0.5);
  user-select: none;
}
.online-dot {
  width: 7px;
  height: 7px;
  flex: none;
  border-radius: 999px;
  background: rgb(var(--acid-rgb));
  box-shadow: 0 0 8px rgb(var(--acid-rgb) / 0.7);
  animation: onlinePulse 2s ease-in-out infinite;
}
.online-text {
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  max-width: 60vw;
}
.online-sep {
  color: rgb(var(--paper-rgb) / 0.3);
  padding: 0 2px;
}
@keyframes onlinePulse {
  0%,
  100% {
    opacity: 0.4;
    transform: scale(0.85);
  }
  50% {
    opacity: 1;
    transform: scale(1.1);
  }
}
@media (prefers-reduced-motion: reduce) {
  .online-dot {
    animation: none;
    opacity: 0.9;
  }
}
</style>
