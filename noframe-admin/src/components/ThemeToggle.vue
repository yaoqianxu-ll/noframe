<template>
  <button
    class="admin-theme-toggle"
    :title="theme.isDark ? '切换到亮色模式' : '切换到暗色模式'"
    :aria-label="theme.isDark ? '切换到亮色模式' : '切换到暗色模式'"
    @click="theme.toggle"
  >
    <Icon :icon="theme.isDark ? 'carbon:sun' : 'carbon:moon'" />
  </button>
</template>

<script setup lang="ts">
import { Icon } from '@iconify/vue'
import { useAdminThemeStore } from '@/stores/theme'

const theme = useAdminThemeStore()
</script>

<style scoped>
.admin-theme-toggle {
  display: grid;
  place-items: center;
  width: 34px;
  height: 34px;
  flex: none;
  border: 1px solid var(--a-border);
  border-radius: 999px;
  color: var(--a-muted);
  font-size: 17px;
  transition: color 0.2s, border-color 0.2s, transform 0.3s;
}
.admin-theme-toggle:hover {
  color: var(--a-primary);
  border-color: var(--a-primary);
  transform: rotate(18deg);
}
</style>
