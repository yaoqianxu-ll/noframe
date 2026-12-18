/**
 * 「听文章」朗读相关的纯函数（不依赖 Vue）：
 * - 从正文容器提取可读文本（剔除代码块、按钮、图表源码、嵌入实验等非正文节点）
 * - 把文本切成适合 SpeechSynthesis 逐段朗读的小段，避免 Chrome 长文本播到一半停住
 * - 语速档位、中文音色筛选、浏览器支持判断
 */

export interface SpeechSegment {
  /** 该段的朗读文本 */
  text: string
  /** 该段在全文（各段文本顺序拼接）中的起始字符偏移 */
  start: number
  /** 该段结束时的累计字符数（不含：即下一段的 start） */
  end: number
}

/** 单段上限：太长容易触发 Chrome 的「播到一半停住」，太短则断句生硬 */
export const MAX_SEGMENT_LENGTH = 180

/** 语速档位：按钮循环切换 */
export const SPEECH_RATES = [0.8, 1, 1.25, 1.5] as const

/** 正文里不属于「要朗读的内容」的节点 */
const NON_CONTENT_SELECTOR = [
  '.code-block', // 代码块整体（含 .code-block-head / 复制·运行按钮 / 源码）
  '.code-block-head',
  '.code-block-tools',
  '.code-run-panel', // 代码运行结果面板
  '.lab-embed-slot', // 交互实验 iframe 槽位
  '.mermaid-block', // Mermaid 源码 + 渲染结果
  '.mermaid-source',
  '.katex-mathml', // 公式的 MathML 副本，避免同一个公式被读两遍
  'button',
  'svg',
  'math',
  'script',
  'style',
  'noscript',
  'template',
  'iframe',
  'canvas',
  'video',
  'audio',
  'img',
  'input',
  'select',
  'textarea',
].join(', ')

/** 离屏宿主：让 innerText 能拿到「渲染后」的换行结构，又不影响页面布局与观察者 */
const OFFSCREEN_STYLE = [
  'position:fixed',
  'top:0',
  'left:-9999px',
  'width:720px',
  'opacity:0',
  'pointer-events:none',
  'z-index:-1',
].join(';')

/** 兜底用：按块级元素补换行的文本收集（jsdom 等没有 innerText 的环境） */
const BLOCK_TAGS = new Set([
  'ADDRESS', 'ARTICLE', 'ASIDE', 'BLOCKQUOTE', 'BR', 'DD', 'DETAILS', 'DIV', 'DL', 'DT',
  'FIELDSET', 'FIGCAPTION', 'FIGURE', 'FOOTER', 'FORM', 'H1', 'H2', 'H3', 'H4', 'H5', 'H6',
  'HEADER', 'HR', 'LI', 'MAIN', 'NAV', 'OL', 'P', 'PRE', 'SECTION', 'TABLE', 'TBODY', 'TD',
  'TFOOT', 'TH', 'THEAD', 'TR', 'UL',
])

function collectBlockText(node: Node): string {
  if (node.nodeType === 3 /* TEXT_NODE */) return node.textContent ?? ''
  if (node.nodeType !== 1 /* ELEMENT_NODE */) return ''
  const el = node as HTMLElement
  let out = ''
  for (const child of Array.from(el.childNodes)) out += collectBlockText(child)
  return BLOCK_TAGS.has(el.tagName) ? `\n${out}\n` : out
}

/**
 * 从正文容器提取可读文本。
 * 克隆 DOM → 移除按钮/代码块/图表等非正文节点 → 离屏挂载后用 innerText 取带换行结构的文本。
 */
export function extractReadableText(root: HTMLElement | null | undefined): string {
  if (!root) return ''
  const clone = root.cloneNode(true) as HTMLElement
  clone.querySelectorAll(NON_CONTENT_SELECTOR).forEach((node) => node.remove())

  let raw = ''
  const host = document.createElement('div')
  try {
    host.setAttribute('aria-hidden', 'true')
    host.style.cssText = OFFSCREEN_STYLE
    host.appendChild(clone)
    document.body.appendChild(host)
    raw = clone.innerText ?? ''
  } catch {
    raw = ''
  } finally {
    host.remove()
  }
  // 没有 innerText（离屏失败 / 非浏览器环境）时退回文本收集
  if (!raw.trim()) raw = collectBlockText(clone)
  return normalizeSpeechText(raw)
}

/** 清理多余空白：统一换行、压缩行内空白、丢弃空行 */
export function normalizeSpeechText(raw: string): string {
  return raw
    .replace(/\r\n?/g, '\n')
    .replace(/\u00a0/g, ' ')
    .split('\n')
    .map((line) => line.replace(/[ \t\f\v\u200b]+/g, ' ').trim())
    .filter((line) => line.length > 0)
    .join('\n')
}

const SENTENCE_TERMINATORS = '。！？；!?;…'
const CLOSING_MARKS = '”’」』）)】》"\''
const SECONDARY_BREAKS = '，,、：:'

/** 按句末标点切句（英文句点仅在后面是空白/结尾时算句末，避免切开 3.14、v1.2） */
function splitSentences(paragraph: string): string[] {
  const sentences: string[] = []
  let buffer = ''
  let index = 0
  while (index < paragraph.length) {
    const char = paragraph[index]
    buffer += char
    index += 1
    const isTerminator =
      SENTENCE_TERMINATORS.includes(char) ||
      (char === '.' && (index >= paragraph.length || /\s/.test(paragraph[index])))
    if (!isTerminator) continue
    // 连续的句末标点（……、！？）以及紧跟的收尾引号/括号都并入本句
    while (index < paragraph.length) {
      const next = paragraph[index]
      if (!SENTENCE_TERMINATORS.includes(next) && !CLOSING_MARKS.includes(next)) break
      buffer += next
      index += 1
    }
    sentences.push(buffer)
    buffer = ''
  }
  if (buffer.trim()) sentences.push(buffer)
  return sentences
}

/** 超长句按逗号/顿号/冒号做二级切分 */
function splitAtSecondary(sentence: string): string[] {
  const pieces: string[] = []
  let buffer = ''
  for (const char of sentence) {
    buffer += char
    if (SECONDARY_BREAKS.includes(char)) {
      pieces.push(buffer)
      buffer = ''
    }
  }
  if (buffer) pieces.push(buffer)
  return pieces
}

/** 仍是超长（没有任何逗号）时硬切，注意别把代理对切开 */
function hardSplit(text: string, max: number): string[] {
  const chunks: string[] = []
  let index = 0
  while (index < text.length) {
    let end = Math.min(index + max, text.length)
    if (end < text.length) {
      const code = text.charCodeAt(end - 1)
      if (code >= 0xd800 && code <= 0xdbff) end -= 1
      if (end <= index) end = Math.min(index + max + 1, text.length)
    }
    chunks.push(text.slice(index, end))
    index = end
  }
  return chunks
}

/** 把一句话压成不超过 max 的若干块 */
function chunkSentence(sentence: string, max: number): string[] {
  if (sentence.length <= max) return [sentence]
  const chunks: string[] = []
  let current = ''
  for (const piece of splitAtSecondary(sentence)) {
    if (piece.length > max) {
      if (current) {
        chunks.push(current)
        current = ''
      }
      chunks.push(...hardSplit(piece, max))
      continue
    }
    if (current && current.length + piece.length > max) {
      chunks.push(current)
      current = piece
    } else {
      current += piece
    }
  }
  if (current) chunks.push(current)
  return chunks
}

/**
 * 把正文切成朗读段：换行 → 句末标点 → 逗号 → 硬切，逐级收敛到每段 ≤ maxLength。
 * 返回的 start/end 是「各段文本顺序拼接」后的累计字符偏移，用于计算朗读进度。
 */
export function splitIntoSegments(raw: string, maxLength = MAX_SEGMENT_LENGTH): SpeechSegment[] {
  const segments: SpeechSegment[] = []
  let cursor = 0
  for (const line of normalizeSpeechText(raw).split('\n')) {
    for (const sentence of splitSentences(line)) {
      for (const chunk of chunkSentence(sentence, maxLength)) {
        const text = chunk.trim()
        if (!text) continue
        segments.push({ text, start: cursor, end: cursor + text.length })
        cursor += text.length
      }
    }
  }
  return segments
}

/** 浏览器是否支持语音朗读 */
export function isSpeechSupported(): boolean {
  if (typeof window === 'undefined') return false
  try {
    const synth = window.speechSynthesis
    return !!synth
      && typeof synth.speak === 'function'
      && typeof window.SpeechSynthesisUtterance === 'function'
  } catch {
    return false
  }
}

/**
 * 挑出可用的音色：优先中文（zh-CN / zh-TW / zh-HK …），
 * 一个中文音色都没有时退回全部音色；zh-CN 排最前。
 */
export function collectSpeechVoices(voices: SpeechSynthesisVoice[]): SpeechSynthesisVoice[] {
  const seen = new Set<string>()
  const unique = voices.filter((voice) => {
    const key = voice.voiceURI || `${voice.name}|${voice.lang}`
    if (seen.has(key)) return false
    seen.add(key)
    return true
  })
  const chinese = unique.filter((voice) => /^zh([-_]|$)/i.test(voice.lang || ''))
  const list = chinese.length ? chinese : unique
  const score = (voice: SpeechSynthesisVoice) => {
    if (/^zh[-_]cn/i.test(voice.lang || '')) return 0
    if (/^zh/i.test(voice.lang || '')) return 1
    return 2
  }
  return [...list].sort((a, b) => score(a) - score(b) || (a.name || '').localeCompare(b.name || ''))
}
