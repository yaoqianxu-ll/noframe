<template>
  <button
    class="theme-toggle"
    :aria-label="theme.isDark ? '切换到亮色模式' : '切换到暗色模式'"
    :title="theme.isDark ? '切换到亮色模式' : '切换到暗色模式'"
    @click="theme.toggle"
  >
    <Transition name="theme-icon" mode="out-in">
      <Sun v-if="theme.isDark" key="sun" :size="16" />
      <Moon v-else key="moon" :size="16" />
    </Transition>
  </button>
</template>

<script setup lang="ts">
import { Moon, Sun } from 'lucide-vue-next'
import { useThemeStore } from '@/stores/theme'

const theme = useThemeStore()
</script>

<style scoped>
.theme-toggle {
  display: grid;
  place-items: center;
  width: 36px;
  height: 36px;
  flex: none;
  border: 1px solid rgb(var(--paper-rgb) / 0.14);
  border-radius: 999px;
  color: rgb(var(--paper-rgb) / 0.7);
  transition: color 0.2s, border-color 0.2s, transform 0.3s;
}
.theme-toggle:hover {
  color: rgb(var(--acid-rgb));
  border-color: rgb(var(--acid-rgb) / 0.5);
  transform: rotate(18deg);
}
.theme-icon-enter-active,
.theme-icon-leave-active {
  transition: opacity 0.18s ease, transform 0.18s ease;
}
.theme-icon-enter-from {
  opacity: 0;
  transform: rotate(-60deg) scale(0.6);
}
.theme-icon-leave-to {
  opacity: 0;
  transform: rotate(60deg) scale(0.6);
}
</style>
