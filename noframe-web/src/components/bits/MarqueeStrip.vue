<template>
  <div class="marquee-band">
    <div class="container-nf">
      <div ref="viewportRef" class="marquee" :style="{ '--duration': `${trackDuration}s` }">
        <div class="marquee-track">
          <div v-for="loop in totalLoops" :key="loop" class="marquee-loop">
            <span v-for="(item, index) in items" :key="`${loop}-${index}`" class="marquee-item">
              <span class="marquee-text">{{ item }}</span>
              <span class="separator" aria-hidden="true">{{ separator }}</span>
            </span>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'

const props = withDefaults(defineProps<{
  items?: string[]
  separator?: string
  /** 单组内容滚过所需秒数 */
  duration?: number
}>(), {
  items: () => [],
  separator: '///',
  duration: 32,
})

const viewportRef = ref<HTMLElement | null>(null)
const halfLoops = ref(3)
const totalLoops = computed(() => halfLoops.value * 2)
const trackDuration = computed(() => halfLoops.value * props.duration)

let observer: ResizeObserver | null = null

// 复制足够多组内容，保证任意时刻轨道宽度都盖满容器，不会滚到"末尾"露出空白
function measure() {
  const viewport = viewportRef.value
  const loop = viewport?.querySelector('.marquee-loop') as HTMLElement | null
  if (!viewport || !loop) return
  const loopWidth = loop.offsetWidth
  if (!loopWidth) return
  halfLoops.value = Math.max(1, Math.ceil(viewport.clientWidth / loopWidth) + 1)
}

onMounted(async () => {
  await nextTick()
  measure()
  document.fonts?.ready.then(measure)
  if (viewportRef.value) {
    observer = new ResizeObserver(() => measure())
    observer.observe(viewportRef.value)
  }
})

watch(() => props.items, async () => {
  await nextTick()
  measure()
}, { deep: true })

onBeforeUnmount(() => observer?.disconnect())
</script>

<style scoped>
.marquee-band {
  border-top: 1px solid rgb(var(--paper-rgb) / 0.1);
  border-bottom: 1px solid rgb(var(--paper-rgb) / 0.1);
}
[data-theme='light'] .marquee-band {
  border-color: rgb(var(--paper-rgb) / 0.14);
  background:
    linear-gradient(
      90deg,
      rgb(var(--fx-acid-rgb) / 0.12),
      rgb(var(--surface-rgb) / 0.5) 38%,
      rgb(var(--surface-rgb) / 0.5) 62%,
      rgb(var(--fx-teal-rgb) / 0.07)
    );
}
[data-theme='light'] .marquee-item {
  color: rgb(var(--paper-rgb) / 0.62);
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
.marquee-loop {
  display: flex;
  align-items: center;
  flex: none;
}
.marquee-item {
  display: inline-flex;
  align-items: center;
  height: 20px;
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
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
