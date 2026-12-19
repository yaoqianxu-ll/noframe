import { Marked, type Token, type TokenizerAndRendererExtension, type Tokens } from 'marked'
import DOMPurify from 'dompurify'
import { escapeHtml, matchMentionAt, mentionDisplayText } from './mentionText'

/**
 * 评论 Markdown 渲染工具。
 *
 * 与文章正文的 useMarkdown 不同，评论场景追求「轻量 + 安全」：
 * - 只做基础 Markdown（加粗、斜体、行内 code、代码块、引用、列表、链接、删除线、换行）；
 * - 不引入 KaTeX / Mermaid / highlight.js 等重资源；
 * - 严格禁止原始 HTML 直出：用户写下的 <script>、<img onerror> 等一律转义为纯文本，
 *   再用 DOMPurify 以白名单二次净化，双重兜底防止 XSS；
 * - 换行使用 breaks:true，让评论里的一次回车即可换行；
 * - 正文中的 @提及（与后端 CommentMentionParser 同语义）渲染为 `span.comment-mention` 高亮，
 *   代码块 / 行内 code 内不参与替换。
 */
const marked = new Marked({
  gfm: true,
  breaks: true,
})

/** 提及片段在渲染内容里的高亮 class（白名单里唯一放行的 class） */
const MENTION_CLASS = 'comment-mention'

interface MentionToken extends Tokens.Generic {
  type: 'commentMention'
  raw: string
  name: string
}

/** 取已解析 token 最后一个字符，用于还原 @ 的前置边界 */
function previousTokenChar(tokens: Token[] | undefined): string | null {
  const last = tokens?.[tokens.length - 1] as { raw?: unknown } | undefined
  const raw = typeof last?.raw === 'string' ? last.raw : ''
  if (!raw) return null
  const chars = Array.from(raw)
  return chars[chars.length - 1] ?? null
}

const mentionExtension: TokenizerAndRendererExtension = {
  name: 'commentMention',
  level: 'inline',
  // 让 marked 在 '@' 处切分普通文本，逐字交给 tokenizer 处理（code / URL 等规则会先消费掉自己的内容）
  start(src: string) {
    const index = src.indexOf('@')
    return index < 0 ? undefined : index
  },
  tokenizer(src: string, tokens: Token[]) {
    if (src[0] !== '@') return undefined
    const match = matchMentionAt(src, 0, previousTokenChar(tokens))
    if (!match || !match.name) return undefined
    const token: MentionToken = {
      type: 'commentMention',
      raw: match.raw,
      name: match.name,
    }
    return token
  },
  renderer(token: Tokens.Generic) {
    return `<span class="${MENTION_CLASS}">${escapeHtml(mentionDisplayText((token as MentionToken).name))}</span>`
  },
}

marked.use({
  extensions: [mentionExtension],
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
    // 提及高亮用 span（原始 HTML 已被转义，这里是镜像渲染器产物）
    'span',
  ],
  ALLOWED_ATTR: ['href', 'title', 'target', 'rel', 'class'],
}

/**
 * 只保留 `class="comment-mention"`：任何其它 class 值一律剥离，
 * 避免放行任意 class 造成样式注入（DOMPurify 的 hook 是全局的，这里用局部 DOM 后处理更安全）。
 */
function restrictMentionClass(html: string): string {
  if (typeof document === 'undefined' || !/class\s*=/i.test(html)) return html
  const template = document.createElement('template')
  template.innerHTML = html
  template.content.querySelectorAll('[class]').forEach((node) => {
    if (node.getAttribute('class') !== MENTION_CLASS) {
      node.removeAttribute('class')
    }
  })
  return template.innerHTML
}

/**
 * 将评论文本渲染为经过净化的 HTML 字符串。
 */
export function renderCommentMarkdown(source: string): string {
  if (!source) {
    return ''
  }
  const raw = marked.parse(source, { async: false }) as string
  const sanitized = DOMPurify.sanitize(raw, PURIFY_CONFIG)
  return restrictMentionClass(sanitized)
}
