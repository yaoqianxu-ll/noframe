import { createApp, nextTick, onBeforeUnmount, onMounted, type App, type Ref, watch } from 'vue'
import LabEmbed from '@/components/lab/LabEmbed.vue'

/**
 * 把 Markdown 中的 @lab(slug) 占位槽挂载成交互实验组件。
 * 文章 / 笔记正文由 v-html 渲染，Vue 不会自动处理其中的组件，因此在这里手动挂载。
 */
export function useLabEmbeds(
  root: Ref<HTMLElement | null | undefined>,
  html: Ref<string | undefined>,
) {
  let apps: App[] = []
  let retryTimer: number | undefined

  function cleanup() {
    for (const app of apps) {
      app.unmount()
    }
    apps = []
  }

  async function mount(attempt = 0) {
    cleanup()
    await nextTick()
    const container = root.value
    if (!container || !container.querySelector('.lab-embed-slot')) {
      if (attempt < 10) {
        window.clearTimeout(retryTimer)
        retryTimer = window.setTimeout(() => void mount(attempt + 1), 100)
      }
      return
    }
    const slots = Array.from(container.querySelectorAll<HTMLElement>('.lab-embed-slot'))
    for (const slot of slots) {
      const slug = slot.dataset.labSlug
      if (!slug) {
        continue
      }
      slot.innerHTML = ''
      const app = createApp(LabEmbed, { slug })
      app.mount(slot)
      apps.push(app)
    }
  }

  watch(html, () => void mount(), { flush: 'post' })
  onMounted(() => void mount())
  onBeforeUnmount(() => {
    window.clearTimeout(retryTimer)
    cleanup()
  })

  return { mount }
}
