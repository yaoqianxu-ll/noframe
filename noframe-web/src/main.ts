import { createApp } from 'vue'
import { createPinia } from 'pinia'
import katex from 'katex'
import 'katex/dist/katex.min.css'
import App from './App.vue'
import router from './router'
import { revealDirective } from './directives/reveal'
import './styles/main.css'
import 'highlight.js/styles/github-dark.css'

// md-editor-v3 预览优先使用全局 katex，避免运行时从 CDN 拉取（mermaid 由编辑器按需加载）
;(window as unknown as { katex?: unknown }).katex = katex

const app = createApp(App)
app.directive('reveal', revealDirective)
app.use(createPinia())
app.use(router)
app.mount('#app')

// 注册 Service Worker，用于 PWA Web Push
if ('serviceWorker' in navigator) {
  window.addEventListener('load', () => {
    navigator.serviceWorker.register('/sw.js', { updateViaCache: 'none' })
      // 每次打开都主动检查一次 SW 更新，发版后不需要用户强刷
      .then((registration) => registration.update().catch(() => undefined))
      .catch(() => undefined)
  })
}
