/**
 * 文本截断：按「显示宽度」裁剪中英混排的标题、摘要与卡片说明。
 *
 * 中文一个字占两格、英文一个字母占一格，直接按字符数截会把中文标题砍得参差不齐。
 * 这里按等宽显示宽度计算，并用 grapheme 切分，不会把 emoji 的代理对或组合字符劈成两半。
 * 纯函数、无依赖、不碰 DOM。
 */

/** 把文本按可见字符（grapheme）切开，旧环境退化为按码点切分 */
function toGraphemes(text: string): string[] {
  if (typeof Intl !== 'undefined' && typeof Intl.Segmenter === 'function') {
    const segmenter = new Intl.Segmenter(undefined, { granularity: 'grapheme' })
    return Array.from(segmenter.segment(text), (item) => item.segment)
  }
  return Array.from(text)
}

/** 判断一个码点是否属于全角/宽字符（CJK、假名、谚文、全角标点、emoji） */
function isWideCodePoint(codePoint: number): boolean {
  return (
    (codePoint >= 0x1100 && codePoint <= 0x115f) ||
    (codePoint >= 0x2e80 && codePoint <= 0xa4cf) ||
    (codePoint >= 0xac00 && codePoint <= 0xd7a3) ||
    (codePoint >= 0xf900 && codePoint <= 0xfaff) ||
    (codePoint >= 0xfe30 && codePoint <= 0xfe6f) ||
    (codePoint >= 0xff00 && codePoint <= 0xff60) ||
    (codePoint >= 0xffe0 && codePoint <= 0xffe6) ||
    (codePoint >= 0x1f300 && codePoint <= 0x1faff) ||
    (codePoint >= 0x20000 && codePoint <= 0x3fffd)
  )
}

/** 单个可见字符的显示宽度：宽字符算 2，其余算 1 */
function graphemeWidth(grapheme: string): number {
  const codePoint = grapheme.codePointAt(0) ?? 0
  // 组合用变体选择符 / 零宽连接符不单独占位
  if (codePoint === 0xfe0f || codePoint === 0x200d) return 0
  return isWideCodePoint(codePoint) ? 2 : 1
}

/** 字符串的等宽显示宽度：半角 1 格，全角 2 格 */
export function displayWidth(text: string): number {
  let width = 0
  for (const grapheme of toGraphemes(text || '')) {
    width += graphemeWidth(grapheme)
  }
  return width
}

export interface ClipResult {
  /** 裁剪后的文本（未截断时与原文一致） */
  text: string
  /** 是否发生了截断 */
  clipped: boolean
}

/**
 * 按显示宽度裁剪文本，超出部分用省略号替代。
 *
 * - maxWidth 为 0 或负数时返回空串；
 * - 原文放得下就原样返回，不追加省略号；
 * - 截断后会去掉末尾空白，也不再把宽字符切成「半格」；
 * - 英文单词尽量不拦腰截断：落点若在单词中间，会退回到上一个空白处；
 * - 省略号本身都放不下时不追加省略号，只保留能放下的部分。
 */
export function clipByWidth(text: string, maxWidth: number, ellipsis = '…'): ClipResult {
  const source = text || ''
  const limit = Math.floor(maxWidth)
  if (limit <= 0) {
    return { text: '', clipped: source.length > 0 }
  }
  if (displayWidth(source) <= limit) {
    return { text: source, clipped: false }
  }

  const suffix = displayWidth(ellipsis) <= limit ? ellipsis : ''
  let budget = limit - displayWidth(suffix)
  const graphemes = toGraphemes(source)
  let cut = 0
  for (const grapheme of graphemes) {
    const next = graphemeWidth(grapheme)
    if (next > budget) break
    budget -= next
    cut += 1
  }

  // 落点刚好在英文单词中间（前一个是字母数字、下一个也是字母数字）时，退回到上一个空白
  if (cut > 0 && cut < graphemes.length) {
    const last = graphemes[cut - 1]
    const next = graphemes[cut]
    const isWordChar = (ch: string) => /[0-9A-Za-z]/.test(ch)
    if (isWordChar(last) && isWordChar(next)) {
      const head = graphemes.slice(0, cut).join('')
      const spaceIndex = head.lastIndexOf(' ')
      if (spaceIndex > 0) {
        cut = toGraphemes(head.slice(0, spaceIndex)).length
      }
    }
  }

  const kept = graphemes.slice(0, cut).join('')
  return { text: `${kept.replace(/\s+$/, '')}${suffix}`, clipped: true }
}

/** 只要裁剪后的字符串时的快捷方法 */
export function clipText(text: string, maxWidth: number, ellipsis = '…'): string {
  return clipByWidth(text, maxWidth, ellipsis).text
}
