<template>
  <span class="chat-avatar" :style="{ width: `${size}px`, height: `${size}px`, fontSize: `${Math.round(size * 0.375)}px` }" :class="{ group }">
    <span class="avatar-content">
      <img v-if="src" :src="src" :alt="name" />
      <template v-else>{{ initial }}</template>
    </span>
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
  box-sizing: border-box;
  border-radius: 999px;
  border: 1px solid rgb(var(--acid-rgb) / 0.4);
  background: rgb(var(--acid-rgb) / 0.14);
  color: rgb(var(--acid-rgb));
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-weight: 700;
  letter-spacing: 0.02em;
}
.avatar-content {
  display: grid;
  place-items: center;
  width: 100%;
  height: 100%;
  overflow: hidden;
  border-radius: inherit;
}
.chat-avatar img {
  width: 100%;
  height: 100%;
  border-radius: inherit;
  object-fit: cover;
}
.chat-avatar.group {
  border-radius: 10px;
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
