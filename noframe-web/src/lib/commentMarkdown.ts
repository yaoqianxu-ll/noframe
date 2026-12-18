import { Marked } from 'marked'
import DOMPurify from 'dompurify'

/**
 * 评论 Markdown 渲染工具。
 *
 * 与文章正文的 useMarkdown 不同，评论场景追求「轻量 + 安全」：
 * - 只做基础 Markdown（加粗、斜体、行内 code、代码块、引用、列表、链接、删除线、换行）；
 * - 不引入 KaTeX / Mermaid / highlight.js 等重资源；
 * - 严格禁止原始 HTML 直出：用户写下的 <script>、<img onerror> 等一律转义为纯文本，
 *   再用 DOMPurify 以白名单二次净化，双重兜底防止 XSS；
 * - 换行使用 breaks:true，让评论里的一次回车即可换行。
 */
function escapeHtml(value: string): string {
  return value
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&#39;')
}

const marked = new Marked({
  gfm: true,
  breaks: true,
})

marked.use({
  renderer: {
    // 原始 HTML 一律转义为文本，杜绝 <script>/<img onerror> 之类注入
    html({ text }) {
      return escapeHtml(text)
    },
    // 链接一律新窗口打开，且带上 rel 防钓鱼（tabnabbing）
    link({ href, title, tokens }) {
      const text = this.parser.parseInline(tokens)
      const safeHref = escapeHtml(href || '')
      const safeTitle = title ? ` title="${escapeHtml(title)}"` : ''
      return `<a href="${safeHref}"${safeTitle} target="_blank" rel="noopener noreferrer nofollow">${text}</a>`
    },
  },
})

const PURIFY_CONFIG = {
  ALLOWED_TAGS: [
    'p', 'br', 'strong', 'b', 'em', 'i', 'del', 's',
    'code', 'pre', 'blockquote', 'a',
    'ul', 'ol', 'li', 'hr',
    'h1', 'h2', 'h3', 'h4', 'h5', 'h6',
  ],
  ALLOWED_ATTR: ['href', 'title', 'target', 'rel'],
}

/**
 * 将评论文本渲染为经过净化的 HTML 字符串。
 */
export function renderCommentMarkdown(source: string): string {
  if (!source) {
    return ''
  }
  const raw = marked.parse(source, { async: false }) as string
  return DOMPurify.sanitize(raw, PURIFY_CONFIG)
}
