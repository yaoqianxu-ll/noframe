import { computed, type Ref } from 'vue'
import { marked } from 'marked'
import hljs from 'highlight.js/lib/common'
import DOMPurify from 'dompurify'

export interface TocItem {
  id: string
  text: string
  level: number
}

marked.setOptions({
  gfm: true,
  breaks: false,
})

const renderer = new marked.Renderer()
renderer.code = ({ text, lang }) => {
  const language = lang && hljs.getLanguage(lang) ? lang : 'plaintext'
  const highlighted = hljs.highlight(text, { language }).value
  return `<pre><code class="hljs language-${language}">${highlighted}</code></pre>`
}

marked.use({ renderer })

function slugifyHeading(text: string): string {
  return text
    .toLowerCase()
    .replace(/<[^>]+>/g, '')
    .replace(/[^\w一-龥\s-]/g, '')
    .trim()
    .replace(/\s+/g, '-')
}

/**
 * Markdown 渲染 + 目录提取 + XSS 净化。
 */
export function useMarkdown(source: Ref<string | undefined>) {
  const toc = computed<TocItem[]>(() => {
    const text = source.value || ''
    const items: TocItem[] = []
    const regex = /^(#{2,3})\s+(.+)$/gm
    let match: RegExpExecArray | null
    while ((match = regex.exec(text)) !== null) {
      const heading = match[2].trim()
      items.push({
        id: slugifyHeading(heading),
        text: heading.replace(/[*_`]/g, ''),
        level: match[1].length,
      })
    }
    return items
  })

  const html = computed(() => {
    const text = source.value || ''
    const raw = marked.parse(text, { async: false }) as string
    // 为标题生成锚点 id
    const withAnchors = raw.replace(/<h([23])>(.*?)<\/h\1>/g, (_m, level, inner) => {
      const plain = String(inner).replace(/<[^>]+>/g, '')
      const id = slugifyHeading(plain)
      return `<h${level} id="${id}">${inner}</h${level}>`
    })
    // 文章中的链接一律新窗口打开，避免读者离开当前阅读页
    const withLinks = withAnchors.replace(/<a\s/gi, '<a target="_blank" rel="noopener noreferrer" ')
    return DOMPurify.sanitize(withLinks, {
      ADD_ATTR: ['id', 'target', 'rel'],
    })
  })

  return { html, toc }
}
