import { computed, type Ref } from 'vue'
import { Marked, type Tokens, type TokenizerAndRendererExtension } from 'marked'
import hljs from 'highlight.js/lib/common'
import DOMPurify from 'dompurify'
import markedKatex from 'marked-katex-extension'
import type { NoteLinkVO } from '@/api/content'
import { useSiteStore } from '@/stores/site'
import { isRunnableLanguage } from '@/lib/codeRunner'

export interface TocItem {
  id: string
  text: string
  level: number
}

interface MarkdownFeatures {
  katex: boolean
  mermaid: boolean
  codeCopy: boolean
  lineHighlight: boolean
}

const DEFAULT_FEATURES: MarkdownFeatures = {
  katex: true,
  mermaid: true,
  codeCopy: true,
  lineHighlight: true,
}

function features(): MarkdownFeatures {
  try {
    const site = useSiteStore()
    const content = site.config?.content || {}
    return {
      katex: content.markdown_katex_enabled !== 'false',
      mermaid: content.markdown_mermaid_enabled !== 'false',
      codeCopy: content.markdown_code_copy_enabled !== 'false',
      lineHighlight: content.markdown_line_highlight_enabled !== 'false',
    }
  } catch {
    return DEFAULT_FEATURES
  }
}

function escapeHtml(value: string): string {
  return value
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&#39;')
}

/**
 * 将 highlight.js 输出拆分为独立行，补齐跨行 span，保证每行 HTML 合法。
 */
function wrapCodeLines(html: string, lineHighlight: boolean): string {
  if (!lineHighlight) {
    return `<span class="code-line">${html || ' '}</span>`
  }
  const stack: string[] = []
  return html.split('\n').map((line) => {
    const prefix = stack.join('')
    const regex = /<span[^>]*>|<\/span>/g
    let match: RegExpExecArray | null
    while ((match = regex.exec(line)) !== null) {
      if (match[0] === '</span>') {
        stack.pop()
      } else {
        stack.push(match[0])
      }
    }
    const suffix = '</span>'.repeat(stack.length)
    return `<span class="code-line">${prefix}${line || ' '}${suffix}</span>`
  }).join('\n')
}

function createMarked(feature: MarkdownFeatures, runnableCode: boolean, wikiLinks?: Map<string, NoteLinkVO>): Marked {
  const instance = new Marked({
    gfm: true,
    breaks: false,
  })
  if (wikiLinks) {
    instance.use({ extensions: [createWikiLinkExtension(wikiLinks)] })
  }
  instance.use({ extensions: [createLabEmbedExtension()] })
  if (feature.katex) {
    instance.use(markedKatex({
      throwOnError: false,
      nonStandard: true,
      output: 'html',
    }))
  }
  instance.use({
    renderer: {
      code({ text, lang }) {
        const rawLang = (lang || '').trim().split(/\s+/)[0]?.toLowerCase() || ''
        if (rawLang === 'mermaid' && feature.mermaid) {
          return `<div class="mermaid-block"><pre class="mermaid-source">${escapeHtml(text)}</pre><div class="mermaid-target"></div></div>`
        }
        const language = rawLang && hljs.getLanguage(rawLang) ? rawLang : 'plaintext'
        const highlighted = hljs.highlight(text, { language, ignoreIllegals: true }).value
        const lines = wrapCodeLines(highlighted, feature.lineHighlight)
        // 运行按钮：仅在开启 runnableCode 且为 js / javascript / html 时渲染，
        // 原始源码经 encodeURIComponent 存入 data-code，点击时解码执行（转义安全）。
        const runButton = runnableCode && isRunnableLanguage(rawLang)
          ? `<button type="button" class="code-run" data-lang="${escapeHtml(rawLang)}" data-code="${escapeHtml(encodeURIComponent(text))}">运行</button>`
          : ''
        const copyButton = feature.codeCopy
          ? '<button type="button" class="code-copy">复制</button>'
          : ''
        const tools = runButton || copyButton
          ? `<span class="code-block-tools">${runButton}${copyButton}</span>`
          : ''
        const toolbar = tools
          ? `<div class="code-block-head"><span class="code-lang">${language}</span>${tools}</div>`
          : ''
        const lineClass = feature.lineHighlight ? ' line-numbers' : ''
        return `<div class="code-block">${toolbar}<pre class="${lineClass.trim()}"><code class="hljs language-${language}">${lines}</code></pre></div>`
      },
      image({ href, title, text }) {
        const src = escapeHtml(href || '')
        const alt = escapeHtml(text || '')
        const titleAttr = title ? ` title="${escapeHtml(title)}"` : ''
        return `<img src="${src}" alt="${alt}"${titleAttr} loading="lazy" decoding="async" />`
      },
    },
  })
  return instance
}

interface WikiLinkToken extends Tokens.Generic {
  target: string
  heading: string
  alias: string
}

/**
 * wiki 链接渲染：[[目标]]、[[目标#小节]]、[[目标|显示文本]]。
 * 目标已发布时渲染为站内链接，否则渲染为不可点击的弱化文本。
 */
function createWikiLinkExtension(links: Map<string, NoteLinkVO>): TokenizerAndRendererExtension {
  return {
    name: 'wikiLink',
    level: 'inline',
    start(src: string) {
      const index = src.indexOf('[[')
      return index < 0 ? undefined : index
    },
    tokenizer(src: string) {
      const match = /^\[\[([^\[\]\n]+?)]]/.exec(src)
      if (!match) {
        return undefined
      }
      const inner = match[1]
      let body = inner
      let alias = ''
      const aliasIndex = inner.indexOf('|')
      if (aliasIndex >= 0) {
        body = inner.slice(0, aliasIndex)
        alias = inner.slice(aliasIndex + 1).trim()
      }
      let heading = ''
      const headingIndex = body.indexOf('#')
      if (headingIndex >= 0) {
        heading = body.slice(headingIndex + 1).trim()
        body = body.slice(0, headingIndex)
      }
      const target = body.trim()
      if (!target) {
        return undefined
      }
      const token: WikiLinkToken = {
        type: 'wikiLink',
        raw: match[0],
        target,
        heading,
        alias,
      }
      return token
    },
    renderer(token: Tokens.Generic) {
      const wiki = token as WikiLinkToken
      const mapped = links.get(wiki.target.trim().toLowerCase())
      const label = escapeHtml(wiki.alias || mapped?.targetTitle || wiki.target)
      if (mapped?.accessible && mapped.targetSlug) {
        const slug = encodeURIComponent(mapped.targetSlug)
        const hash = wiki.heading ? `#${encodeURIComponent(slugifyHeading(wiki.heading))}` : ''
        return `<a class="wiki-link" href="/notes/${slug}${hash}">${label}</a>`
      }
      const unresolvedTitle = mapped?.resolved ? '链接目标暂未公开' : '链接目标不存在'
      return `<span class="wiki-link is-unresolved" title="${unresolvedTitle}">${label}</span>`
    },
  }
}

function slugifyHeading(text: string): string {
  return text
    .toLowerCase()
    .replace(/<[^>]+>/g, '')
    .replace(/[^\w一-龥\s-]/g, '')
    .trim()
    .replace(/\s+/g, '-')
}

interface LabEmbedToken extends Tokens.Generic {
  slug: string
}

/**
 * 交互实验嵌入：@lab(slug)
 * 渲染为占位槽，页面挂载后由 useLabEmbeds 替换为 sandbox iframe 组件。
 */
function createLabEmbedExtension(): TokenizerAndRendererExtension {
  return {
    name: 'labEmbed',
    level: 'inline',
    start(src: string) {
      const index = src.indexOf('@lab(')
      return index < 0 ? undefined : index
    },
    tokenizer(src: string) {
      const match = /^@lab\(([a-z0-9][a-z0-9-]{0,199})\)/.exec(src)
      if (!match) {
        return undefined
      }
      const token: LabEmbedToken = {
        type: 'labEmbed',
        raw: match[0],
        slug: match[1],
      }
      return token
    },
    renderer(token: Tokens.Generic) {
      const lab = token as LabEmbedToken
      const slug = escapeHtml(lab.slug)
      return `<div class="lab-embed-slot" data-lab-slug="${slug}">`
        + `<a class="lab-embed-fallback" href="/lab/${encodeURIComponent(lab.slug)}">打开交互实验：${slug} →</a>`
        + '</div>'
    },
  }
}

const PURIFY_CONFIG = {
  ADD_TAGS: [
    'annotation', 'semantics', 'math', 'mrow', 'mi', 'mo', 'mn', 'ms', 'mtext', 'mspace', 'mstyle',
    'msup', 'msub', 'msubsup', 'mfrac', 'msqrt', 'mroot', 'mtable', 'mtr', 'mtd', 'merror', 'mpadded',
    'mphantom', 'menclose', 'mglyph', 'munder', 'mover', 'munderover', 'svg', 'path', 'line', 'g', 'rect',
  ],
  ADD_ATTR: [
    'loading', 'decoding', 'srcset', 'sizes',
    'id', 'target', 'rel', 'encoding', 'xmlns', 'mathvariant', 'stretchy', 'fence', 'separator',
    'lspace', 'rspace', 'displaystyle', 'scriptlevel', 'accent', 'accentunder', 'columnalign',
    'columnspacing', 'rowspacing', 'columnlines', 'rowlines', 'frame', 'framespacing', 'equalrows',
    'equalcolumns', 'linethickness', 'mathcolor', 'mathbackground', 'mathsize', 'movablelimits',
    'symmetric', 'largeop', 'minsize', 'maxsize', 'viewBox', 'd', 'fill', 'stroke', 'stroke-width',
  ],
}

/**
 * Markdown 渲染 + 目录提取 + XSS 净化。
 * 支持 KaTeX、Mermaid、代码块复制与行高亮，功能开关来自管理端「内容增强」配置。
 */
export function useMarkdown(
  source: Ref<string | undefined>,
  options: { wikiLinks?: Ref<NoteLinkVO[] | undefined>; runnableCode?: boolean } = {},
) {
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
    const feature = features()
    let wikiLinks: Map<string, NoteLinkVO> | undefined
    if (options.wikiLinks) {
      wikiLinks = new Map()
      for (const link of options.wikiLinks.value || []) {
        wikiLinks.set(link.rawTarget.trim().toLowerCase(), link)
      }
    }
    const raw = createMarked(feature, !!options.runnableCode, wikiLinks).parse(text, { async: false }) as string
    // 为标题生成锚点 id
    const withAnchors = raw.replace(/<h([23])>(.*?)<\/h\1>/g, (_m, level, inner) => {
      const plain = String(inner).replace(/<[^>]+>/g, '')
      const id = slugifyHeading(plain)
      return `<h${level} id="${id}">${inner}</h${level}>`
    })
    // 文章中的外部链接一律新窗口打开，避免读者离开当前阅读页（站内 wiki 链接除外）
    const withLinks = withAnchors.replace(/<a\s(?!class="wiki-link")/gi, '<a target="_blank" rel="noopener noreferrer" ')
    return DOMPurify.sanitize(withLinks, PURIFY_CONFIG)
  })

  return { html, toc }
}
