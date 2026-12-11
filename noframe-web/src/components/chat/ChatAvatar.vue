<template>
  <span class="chat-avatar" :style="{ width: `${size}px`, height: `${size}px`, fontSize: `${Math.round(size * 0.36)}px` }" :class="{ group }">
    <img v-if="src" :src="src" :alt="name" />
    <template v-else>{{ initial }}</template>
    <span v-if="online" class="online-dot" />
  </span>
</template>

<script setup lang="ts">
import { computed } from 'vue'

const props = withDefaults(defineProps<{
  src?: string
  name?: string
  size?: number
  online?: boolean
  group?: boolean
}>(), {
  src: '',
  name: '',
  size: 40,
  online: false,
  group: false,
})

const initial = computed(() => {
  const value = props.name.trim()
  return value ? value.slice(0, 1).toUpperCase() : '?'
})
</script>

<style scoped>
.chat-avatar {
  position: relative;
  display: grid;
  place-items: center;
  flex: none;
  overflow: visible;
  border-radius: 999px;
  border: 1px solid rgb(var(--paper-rgb) / 0.16);
  background: rgb(var(--paper-rgb) / 0.05);
  color: rgb(var(--paper-rgb) / 0.65);
  font-family: 'Space Grotesk', 'PingFang SC', sans-serif;
  font-weight: 600;
  letter-spacing: 0.02em;
}
.chat-avatar.group {
  border-radius: 10px;
  color: rgb(var(--acid-rgb));
  border-color: rgb(var(--acid-rgb) / 0.35);
  background: rgb(var(--acid-rgb) / 0.07);
}
.chat-avatar img {
  width: 100%;
  height: 100%;
  border-radius: inherit;
  object-fit: cover;
}
.online-dot {
  position: absolute;
  right: -1px;
  bottom: -1px;
  width: 9px;
  height: 9px;
  border-radius: 999px;
  background: rgb(var(--acid-rgb));
  border: 2px solid rgb(var(--ink-rgb));
  box-shadow: 0 0 8px rgb(var(--acid-rgb) / 0.6);
}
</style>
