<template>
  <div class="presence-badge" :data-state="presence" role="status" aria-live="polite">
    <i aria-hidden="true" />
    <span>{{ name }}</span>
    <em>{{ presenceLabel }}</em>
  </div>
</template>

<script setup lang="ts">
import { useAiPresence } from '../composables/useAiPresence'

defineProps<{
  name: string
}>()

const { presence, presenceLabel } = useAiPresence()
</script>

<style scoped>
.presence-badge {
  --presence-color: #6f7bff;
  display: inline-flex;
  align-items: center;
  gap: 14px;
  padding: 14px 22px;
  border: 1px solid rgb(17 24 39 / 0.08);
  border-radius: 999px;
  background: rgb(255 255 255 / 0.86);
  box-shadow: 0 6px 20px rgb(15 23 42 / 0.06);
  color: #344054;
  font-size: 22px;
  line-height: 1;
  backdrop-filter: blur(10px);
}
.presence-badge[data-state='thinking'] {
  --presence-color: #f59e0b;
}
.presence-badge[data-state='speaking'] {
  --presence-color: #22c55e;
}
.presence-badge i {
  width: 11px;
  height: 11px;
  border-radius: 999px;
  background: var(--presence-color);
  box-shadow: 0 0 9px color-mix(in srgb, var(--presence-color) 65%, transparent);
  animation: badge-pulse 1.6s ease-in-out infinite;
}
.presence-badge span {
  font-weight: 700;
}
.presence-badge em {
  color: var(--presence-color);
  font-style: normal;
  font-weight: 700;
}
@keyframes badge-pulse {
  50% {
    opacity: 0.45;
    transform: scale(0.78);
  }
}
@media (prefers-reduced-motion: reduce) {
  .presence-badge i {
    animation: none;
  }
}
</style>
