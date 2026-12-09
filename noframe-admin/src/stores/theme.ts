import { defineStore } from 'pinia'
import { computed, ref } from 'vue'

export type AdminTheme = 'dark' | 'light'

const STORAGE_KEY = 'noframe_admin_theme'

function initialTheme(): AdminTheme {
  if (typeof window === 'undefined') return 'dark'
  return localStorage.getItem(STORAGE_KEY) === 'light' ? 'light' : 'dark'
}

export const useAdminThemeStore = defineStore('admin-theme', () => {
  const theme = ref<AdminTheme>(initialTheme())
  const isDark = computed(() => theme.value === 'dark')

  function applyToDocument(value: AdminTheme) {
    if (typeof document === 'undefined') return
    document.documentElement.dataset.theme = value
    document.documentElement.style.colorScheme = value
  }

  function toggle() {
    theme.value = theme.value === 'dark' ? 'light' : 'dark'
    const root = typeof document === 'undefined' ? null : document.documentElement
    if (root) {
      root.classList.add('theme-transition')
      applyToDocument(theme.value)
      window.setTimeout(() => root.classList.remove('theme-transition'), 350)
    }
    localStorage.setItem(STORAGE_KEY, theme.value)
  }

  applyToDocument(theme.value)

  return { theme, isDark, toggle }
})
