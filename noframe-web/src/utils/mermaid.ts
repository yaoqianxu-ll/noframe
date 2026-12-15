type MermaidApi = {
  initialize: (config: Record<string, unknown>) => void
  render: (id: string, text: string) => Promise<{ svg: string }>
}

let mermaidApi: MermaidApi | null = null
let currentTheme = ''

async function loadMermaid(theme: 'dark' | 'default'): Promise<MermaidApi> {
  if (!mermaidApi) {
    const mod = await import('mermaid')
    mermaidApi = mod.default as unknown as MermaidApi
  }
  if (currentTheme !== theme) {
    mermaidApi.initialize({
      startOnLoad: false,
      securityLevel: 'strict',
      theme,
      fontFamily: 'Inter, "PingFang SC", sans-serif',
    })
    currentTheme = theme
  }
  return mermaidApi
}

/**
 * 将文章容器内尚未渲染的 Mermaid 代码块渲染为 SVG。
 */
export async function renderMermaidBlocks(root: HTMLElement | null | undefined) {
  if (!root) return
  const blocks = Array.from(root.querySelectorAll<HTMLElement>('.mermaid-block:not([data-rendered])'))
  if (blocks.length === 0) return
  const theme = document.documentElement.dataset.theme === 'light' ? 'default' : 'dark'
  for (const block of blocks) {
    const source = block.querySelector('.mermaid-source')?.textContent || ''
    const target = block.querySelector<HTMLElement>('.mermaid-target')
    if (!target) continue
    if (!source.trim()) {
      target.innerHTML = ''
      block.dataset.rendered = 'true'
      continue
    }
    block.dataset.rendered = 'rendering'
    try {
      const mermaid = await loadMermaid(theme)
      const id = `mermaid-${Date.now()}-${Math.random().toString(36).slice(2, 8)}`
      const { svg } = await mermaid.render(id, source)
      target.innerHTML = svg
      block.dataset.rendered = 'true'
    } catch (error) {
      const message = error instanceof Error ? error.message : '渲染失败'
      const pre = document.createElement('pre')
      pre.className = 'mermaid-error'
      pre.textContent = `Mermaid 渲染失败：${message}\n\n${source}`
      target.replaceChildren(pre)
      block.dataset.rendered = 'true'
    }
  }
}
