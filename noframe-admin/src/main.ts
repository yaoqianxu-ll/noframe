import { createApp } from 'vue'
import { createPinia } from 'pinia'
import { addCollection } from '@iconify/vue'
import { icons as carbonIcons } from '@iconify-json/carbon'
import katex from 'katex'
import 'katex/dist/katex.min.css'
import App from './App.vue'
import router from './router'
import './styles/main.css'

// 本地注册 Carbon 图标集：侧边栏菜单、仪表盘等图标不再依赖 Iconify 在线 API，离线也能显示
addCollection(carbonIcons)

// md-editor-v3 预览优先使用全局 katex，避免运行时从 CDN 拉取（mermaid 由编辑器按需加载）
;(window as unknown as { katex?: unknown }).katex = katex

const app = createApp(App)
app.use(createPinia())
app.use(router)
app.mount('#app')
