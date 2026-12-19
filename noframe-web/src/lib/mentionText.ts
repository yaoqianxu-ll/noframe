/**
 * 评论 @ 提及解析工具（与后端 `CommentMentionParser` 保持同一语义）。
 *
 * <p>规则：
 * - 普通提及 `@昵称`：昵称字符集为 Unicode 字母（含中文）、数字、下划线、连字符，长度 1-32；
 *   前置边界要求 @ 前不能是昵称字符（邮箱 `a@b.com` 不算提及），后置边界要求昵称后不能紧跟昵称字符
 *   （超过 32 字符的长串整体忽略）；
 * - 带引号提及 `@"带 空格昵称"`：双引号内 1-64 个非双引号、非换行字符，用于昵称含空格或特殊符号的场景；
 *   首尾空白会被去掉，去空白后为空则忽略（但整段仍被消费，不再向内匹配）。
 *
 * <p>该文件同时服务三处：输入框实时高亮镜像层、Markdown 渲染高亮、以及前置边界计算。
 */

/** 昵称可用字符：Unicode 字母 / 数字 / 下划线 / 连字符 */
const NAME_CHAR_RE = /^[\p{L}\p{N}_-]$/u
/** 普通 `@昵称` 最大长度（按码点计） */
const PLAIN_MAX = 32
/** 带引号 `@"昵称"` 最大长度（按 UTF-16 码元计，与后端 Java 正则一致） */
const QUOTED_MAX = 64

export interface MentionMatch {
  /** 匹配起点（@ 字符下标） */
  start: number
  /** 匹配终点（不含） */
  end: number
  /** 原文片段：`@昵称` 或 `@"带 空格昵称"` */
  raw: string
  /** 解析出的昵称（带引号写法已 trim，可能为空字符串表示空白昵称，应忽略） */
  name: string
  /** 是否为带引号写法 */
  quoted: boolean
}

export interface MentionSegment {
  /** 原文片段（所有片段拼回去等于原文本） */
  text: string
  /** 是否为可高亮的提及片段 */
  mention: boolean
  /** 提及片段解析出的昵称，仅 mention 为 true 时存在 */
  name?: string
}

export function escapeRegExp(value: string): string {
  return value.replace(/[.*+?^${}()|[\]\\]/g, '\\$&')
}

export function escapeHtml(value: string): string {
  return value
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&#39;')
}

function isNameChar(ch: string): boolean {
  return ch.length > 0 && NAME_CHAR_RE.test(ch)
}

/** 取 index 之前的最后一个完整码点（正确处理代理对） */
function charBefore(text: string, index: number): string | null {
  if (index <= 0) return null
  const chars = Array.from(text.slice(Math.max(0, index - 2), index))
  return chars.length ? chars[chars.length - 1] : null
}

function matchQuotedAt(text: string, at: number): MentionMatch | null {
  if (text[at + 1] !== '"') return null
  const contentStart = at + 2
  let cursor = contentStart
  while (cursor < text.length) {
    const ch = text[cursor]
    if (ch === '"' || ch === '\r' || ch === '\n') break
    cursor++
    if (cursor - contentStart > QUOTED_MAX) return null
  }
  if (text[cursor] !== '"') return null
  const content = text.slice(contentStart, cursor)
  if (!content) return null
  return {
    start: at,
    end: cursor + 1,
    raw: text.slice(at, cursor + 1),
    name: content.trim(),
    quoted: true,
  }
}

function matchPlainAt(text: string, at: number): MentionMatch | null {
  let cursor = at + 1
  let count = 0
  while (cursor < text.length && count < PLAIN_MAX) {
    const codePoint = text.codePointAt(cursor)
    if (codePoint === undefined) break
    const ch = String.fromCodePoint(codePoint)
    if (!isNameChar(ch)) break
    cursor += ch.length
    count++
  }
  if (count === 0) return null
  // 后置边界：昵称后不能紧跟昵称字符（超长串整体忽略）
  if (cursor < text.length) {
    const codePoint = text.codePointAt(cursor)
    if (codePoint !== undefined && isNameChar(String.fromCodePoint(codePoint))) {
      return null
    }
  }
  return {
    start: at,
    end: cursor,
    raw: text.slice(at, cursor),
    name: text.slice(at + 1, cursor),
    quoted: false,
  }
}

/**
 * 从 `text[index]`（必须是 `@`）处尝试匹配一个提及。
 *
 * @param prevChar 前置字符；不传时从 text 中自行读取，传 null 表示无前置字符（文本开头）
 */
export function matchMentionAt(
  text: string,
  index: number,
  prevChar?: string | null,
): MentionMatch | null {
  if (text[index] !== '@') return null
  const prev = prevChar === undefined ? charBefore(text, index) : prevChar
  if (prev && isNameChar(prev)) return null
  const quoted = matchQuotedAt(text, index)
  if (quoted) return quoted
  return matchPlainAt(text, index)
}

/** 找出文本中所有提及（按出现顺序，含空昵称的占位匹配也会消费但不返回） */
export function findMentionMatches(text: string): MentionMatch[] {
  const matches: MentionMatch[] = []
  if (!text) return matches
  let index = text.indexOf('@')
  while (index !== -1) {
    const match = matchMentionAt(text, index)
    if (match) {
      if (match.name) matches.push(match)
      // 已命中的片段整体消费，避免把带引号昵称内部的 @ 再当作新提及
      index = text.indexOf('@', match.end)
      continue
    }
    index = text.indexOf('@', index + 1)
  }
  return matches
}

/** 提取评论中出现的 @昵称（按出现顺序去重，与后端 `CommentMentionParser.extractMentions` 一致） */
export function extractMentions(text: string): string[] {
  const seen = new Set<string>()
  const names: string[] = []
  for (const match of findMentionMatches(text)) {
    if (seen.has(match.name)) continue
    seen.add(match.name)
    names.push(match.name)
  }
  return names
}

/** 把文本切分为「普通文本 / 提及」片段，保留原文顺序，拼回等于原文 */
export function splitMentionSegments(text: string): MentionSegment[] {
  const source = text ?? ''
  const segments: MentionSegment[] = []
  let cursor = 0
  for (const match of findMentionMatches(source)) {
    if (match.start > cursor) {
      segments.push({ text: source.slice(cursor, match.start), mention: false })
    }
    segments.push({ text: match.raw, mention: true, name: match.name })
    cursor = match.end
  }
  if (cursor < source.length) {
    segments.push({ text: source.slice(cursor), mention: false })
  }
  return segments
}

/**
 * 生成输入框背景镜像层的 HTML：文本本身透明（由上层 textarea 显示真实文字），
 * 提及片段包裹 `span.mention-token` 画出高亮背景。
 *
 * <p>末尾补一个零宽空格，保证以换行 / 空格结尾时镜像层仍保留最后一行的高度。
 */
export function buildMentionMirrorHtml(text: string): string {
  let html = ''
  for (const segment of splitMentionSegments(text)) {
    html += segment.mention
      ? `<span class="mention-token">${escapeHtml(segment.text)}</span>`
      : escapeHtml(segment.text)
  }
  return `${html}\u200b`
}

/** 提及在渲染内容里的展示文案：统一显示为 `@昵称`（带引号写法去掉引号，保留可读性） */
export function mentionDisplayText(name: string): string {
  return `@${name}`
}
