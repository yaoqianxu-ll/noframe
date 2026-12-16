<template>
  <div class="digital-human" :data-state="presence" role="img" :aria-label="`${name}，${presenceLabel}`">
    <div class="dh-orbit" aria-hidden="true">
      <span class="dh-ring dh-ring--outer" />
      <span class="dh-ring dh-ring--inner" />
      <span class="dh-orbit-dot" />
    </div>
    <img
      class="dh-portrait"
      :src="imageSrc"
      :alt="name"
      draggable="false"
      @error="useFallbackPortrait"
    />
    <div v-if="presence === 'speaking'" class="dh-voice" aria-hidden="true">
      <span v-for="index in 5" :key="index" :style="{ '--bar-index': index }" />
    </div>
    <div class="dh-caption">
      <i aria-hidden="true" />
      <span>{{ presenceLabel }}</span>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { useAiPresence } from '../composables/useAiPresence'

const props = withDefaults(defineProps<{
  name: string
  portrait?: string
  description?: string
}>(), {
  portrait: '/media/agent/agent.gif',
  description: '',
})

const { presence, presenceLabel } = useAiPresence()
const imageSrc = computed(() => props.portrait?.trim() || '/media/agent/agent.gif')

function useFallbackPortrait(event: Event) {
  const image = event.target as HTMLImageElement | null
  if (image && !image.src.endsWith('/media/agent/agent.gif')) {
    image.src = '/media/agent/agent.gif'
  }
}
</script>

<style scoped>
.digital-human {
  --human-accent: #6f7bff;
  position: relative;
  display: grid;
  width: 100%;
  height: 100%;
  min-height: 0;
  place-items: center;
  overflow: hidden;
  isolation: isolate;
}
.digital-human[data-state='thinking'] {
  --human-accent: #f59e0b;
}
.digital-human[data-state='speaking'] {
  --human-accent: #22c55e;
}
.dh-orbit {
  position: absolute;
  inset: 10%;
  display: grid;
  place-items: center;
  pointer-events: none;
}
.dh-ring {
  position: absolute;
  border: 1px solid color-mix(in srgb, var(--human-accent) 28%, transparent);
  border-radius: 999px;
  transition: border-color 0.25s;
}
.dh-ring--outer {
  width: min(92%, 300px);
  aspect-ratio: 1;
  border-style: dashed;
  animation: dh-spin 20s linear infinite;
}
.dh-ring--inner {
  width: min(68%, 220px);
  aspect-ratio: 1;
  border-color: color-mix(in srgb, var(--human-accent) 42%, transparent);
  animation: dh-spin 13s linear infinite reverse;
}
.dh-orbit-dot {
  position: absolute;
  top: 4%;
  left: 50%;
  width: 14px;
  height: 14px;
  border-radius: 999px;
  background: var(--human-accent);
  box-shadow: 0 0 18px color-mix(in srgb, var(--human-accent) 72%, transparent);
  transform: translateX(-50%);
  transition: background 0.25s;
}
.dh-portrait {
  position: relative;
  z-index: 1;
  width: 100%;
  height: 100%;
  object-fit: contain;
  object-position: center bottom;
  pointer-events: none;
  transition: filter 0.25s;
}
.digital-human[data-state='thinking'] .dh-portrait {
  filter: saturate(0.9) drop-shadow(0 0 24px rgb(245 158 11 / 0.18));
  animation: dh-think 1.8s ease-in-out infinite;
}
.digital-human[data-state='speaking'] .dh-portrait {
  filter: drop-shadow(0 0 26px rgb(34 197 94 / 0.2));
  animation: dh-speak 0.72s ease-in-out infinite alternate;
}
.dh-voice {
  position: absolute;
  z-index: 2;
  right: 15%;
  bottom: 21%;
  display: flex;
  height: 58px;
  align-items: flex-end;
  gap: 8px;
  padding: 14px 16px;
  border-radius: 999px;
  background: rgb(255 255 255 / 0.9);
  box-shadow: 0 10px 24px rgb(34 197 94 / 0.16);
}
.dh-voice span {
  width: 7px;
  height: calc(10px + var(--bar-index) * 5px);
  border-radius: 999px;
  background: #22c55e;
  transform-origin: bottom;
  animation: dh-voice 0.7s ease-in-out infinite alternate;
  animation-delay: calc(var(--bar-index) * -0.12s);
}
.dh-caption {
  position: absolute;
  z-index: 3;
  bottom: 20px;
  left: 50%;
  display: inline-flex;
  align-items: center;
  gap: 10px;
  padding: 10px 18px;
  border: 1px solid rgb(17 24 39 / 0.08);
  border-radius: 999px;
  background: rgb(255 255 255 / 0.9);
  box-shadow: 0 8px 24px rgb(15 23 42 / 0.08);
  color: #475467;
  font-size: 22px;
  font-weight: 700;
  white-space: nowrap;
  backdrop-filter: blur(8px);
  transform: translateX(-50%);
}
.dh-caption i {
  width: 10px;
  height: 10px;
  border-radius: 999px;
  background: var(--human-accent);
  box-shadow: 0 0 10px color-mix(in srgb, var(--human-accent) 70%, transparent);
}
@keyframes dh-spin {
  to {
    transform: rotate(360deg);
  }
}
@keyframes dh-think {
  50% {
    transform: translateY(-4px) scale(0.985);
  }
}
@keyframes dh-speak {
  from {
    transform: translateY(0) scale(1);
  }
  to {
    transform: translateY(-5px) scale(1.018);
  }
}
@keyframes dh-voice {
  from {
    transform: scaleY(0.35);
  }
  to {
    transform: scaleY(1.1);
  }
}
@media (prefers-reduced-motion: reduce) {
  .dh-ring,
  .dh-portrait,
  .dh-voice span {
    animation: none;
  }
}
</style>
