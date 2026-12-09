import { defineStore } from 'pinia'
import { computed, ref } from 'vue'

export type ThemeMode = 'dark' | 'light'

const STORAGE_KEY = 'noframe_theme'

function initialTheme(): ThemeMode {
  if (typeof window === 'undefined') return 'dark'
  const saved = localStorage.getItem(STORAGE_KEY)
  return saved === 'light' ? 'light' : 'dark'
}

export const useThemeStore = defineStore('theme', () => {
  const theme = ref<ThemeMode>(initialTheme())
  const isDark = computed(() => theme.value === 'dark')

  function applyToDocument(value: ThemeMode) {
    if (typeof document === 'undefined') return
    const root = document.documentElement
    root.dataset.theme = value
    root.style.colorScheme = value
  }

  function apply(value: ThemeMode, persist = true) {
    theme.value = value
    const root = typeof document === 'undefined' ? null : document.documentElement
    if (root) {
      root.classList.add('theme-transition')
      applyToDocument(value)
      window.setTimeout(() => root.classList.remove('theme-transition'), 450)
    }
    if (persist) localStorage.setItem(STORAGE_KEY, value)
  }

  function toggle() {
    apply(theme.value === 'dark' ? 'light' : 'dark')
  }

  // store 首次创建时同步文档状态（index.html 中已有防闪烁脚本）
  applyToDocument(theme.value)

  return { theme, isDark, apply, toggle }
})
