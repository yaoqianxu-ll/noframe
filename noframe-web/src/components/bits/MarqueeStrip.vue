<template>
  <div class="marquee-band">
    <div class="container-nf">
      <div class="marquee" :style="{ '--duration': `${duration}s` }">
        <div class="marquee-track">
          <template v-for="loop in 2" :key="loop">
            <span v-for="(item, index) in items" :key="`${loop}-${index}`" class="marquee-item">
              <span class="marquee-text">{{ item }}</span>
              <span class="separator" aria-hidden="true">{{ separator }}</span>
            </span>
          </template>
        </div>
      </div>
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
  duration: 32,
})
</script>

<style scoped>
.marquee-band {
  border-top: 1px solid rgb(var(--paper-rgb) / 0.1);
  border-bottom: 1px solid rgb(var(--paper-rgb) / 0.1);
}
.marquee {
  position: relative;
  overflow: hidden;
  padding: 15px 0;
  user-select: none;
  mask-image: linear-gradient(
    90deg,
    transparent 0,
    black 56px,
    black calc(100% - 56px),
    transparent 100%
  );
  -webkit-mask-image: linear-gradient(
    90deg,
    transparent 0,
    black 56px,
    black calc(100% - 56px),
    transparent 100%
  );
}
.marquee-track {
  display: flex;
  align-items: center;
  width: max-content;
  animation: marquee var(--duration) linear infinite;
  will-change: transform;
}
.marquee:hover .marquee-track {
  animation-play-state: paused;
}
.marquee-item {
  display: inline-flex;
  align-items: center;
  height: 20px;
  font-family: 'Space Grotesk', 'PingFang SC', sans-serif;
  font-size: 13px;
  line-height: 20px;
  letter-spacing: 0.24em;
  text-transform: uppercase;
  color: rgb(var(--paper-rgb) / 0.55);
  white-space: nowrap;
}
.marquee-text {
  display: block;
}
.separator {
  display: block;
  margin: 0 20px;
  letter-spacing: 0.06em;
  color: rgb(var(--acid-rgb));
}
@keyframes marquee {
  from { transform: translateX(0); }
  to { transform: translateX(-50%); }
}
@media (prefers-reduced-motion: reduce) {
  .marquee-track { animation: none; }
}
@media (max-width: 768px) {
  .marquee { padding: 13px 0; }
  .separator { margin: 0 15px; }
}
</style>
