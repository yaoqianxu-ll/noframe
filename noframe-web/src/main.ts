import { createApp } from 'vue'
import { createPinia } from 'pinia'
import App from './App.vue'
import router from './router'
import { revealDirective } from './directives/reveal'
import './styles/main.css'
import 'highlight.js/styles/github-dark.css'

const app = createApp(App)
app.directive('reveal', revealDirective)
app.use(createPinia())
app.use(router)
app.mount('#app')
