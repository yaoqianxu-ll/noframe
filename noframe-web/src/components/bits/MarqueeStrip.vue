<template>
  <div class="marquee" :style="{ '--duration': `${duration}s` }">
    <div class="marquee-track">
      <template v-for="loop in 2" :key="loop">
        <span v-for="(item, index) in items" :key="`${loop}-${index}`" class="marquee-item">
          {{ item }}
          <span class="separator">{{ separator }}</span>
        </span>
      </template>
    </div>
  </div>
</template>

<script setup lang="ts">
withDefaults(defineProps<{
  items?: string[]
  separator?: string
  duration?: number
}>(), {
  items: () => [],
  separator: '///',
  duration: 28,
})
</script>

<style scoped>
.marquee {
  overflow: hidden;
  border-top: 1px solid rgb(var(--paper-rgb) / 0.1);
  border-bottom: 1px solid rgb(var(--paper-rgb) / 0.1);
  padding: 14px 0;
  user-select: none;
}
.marquee-track {
  display: flex;
  width: max-content;
  animation: marquee var(--duration) linear infinite;
}
.marquee:hover .marquee-track {
  animation-play-state: paused;
}
.marquee-item {
  display: inline-flex;
  align-items: center;
  font-family: 'Space Grotesk', 'PingFang SC', sans-serif;
  font-size: 13px;
  letter-spacing: 0.24em;
  text-transform: uppercase;
  color: rgb(var(--paper-rgb) / 0.55);
  white-space: nowrap;
}
.separator {
  margin: 0 22px;
  color: rgb(var(--acid-rgb));
}
@keyframes marquee {
  from { transform: translateX(0); }
  to { transform: translateX(-50%); }
}
@media (prefers-reduced-motion: reduce) {
  .marquee-track { animation: none; }
}
</style>
