/**
 * 摘要提取：从 Markdown 正文里抽出适合列表卡片、SEO description 的纯文本摘要。
 *
 * 渲染后的正文太长，卡片和 <meta name="description"> 只需要开头一两句。
 * 这里先去掉代码块、图片、链接地址这些不占信息量的标记（链接保留文字），
 * 再按句读在自然位置收尾，尽量不把一句话砍成半截。
 * 纯函数、无依赖、不碰 DOM。
 */

/** 句读：优先在这些字符之后收尾 */
const SENTENCE_END = /[。！？!?；;\n]/
/** 英文句号单独处理：后面紧跟空白或结尾才算句末，避免切开 1.5 这种小数 */
const DOT_END = '.'
/** 截断时至少要保留的长度比例，避免为了找句读只留开头几个字 */
const FLOOR_RATIO = 0.5

export interface ExcerptOptions {
  /** 最大长度，按可见字符计，默认 120 */
  maxLength?: number
  /** 截断后追加的后缀，默认「…」 */
  suffix?: string
}

/** 把文本按可见字符（grapheme）切开，旧环境退化为按码点切分 */
function toChars(text: string): string[] {
  if (typeof Intl !== 'undefined' && typeof Intl.Segmenter === 'function') {
    const segmenter = new Intl.Segmenter(undefined, { granularity: 'grapheme' })
    return Array.from(segmenter.segment(text), (item) => item.segment)
  }
  return Array.from(text)
}

function isSentenceEnd(chars: string[], index: number): boolean {
  const ch = chars[index]
  if (SENTENCE_END.test(ch)) return true
  if (ch === DOT_END) {
    const next = chars[index + 1]
    return next === undefined || /\s/.test(next) || /["'”’）)]/.test(next)
  }
  return false
}

/** 去掉 Markdown / HTML 标记，只留可读的文字 */
export function markdownToPlain(raw: string): string {
  return (raw || '')
    .replace(/```[\s\S]*?```/g, ' ')
    .replace(/~~~[\s\S]*?~~~/g, ' ')
    .replace(/\$\$[\s\S]*?\$\$/g, ' ')
    .replace(/`[^`\n]*`/g, ' ')
    .replace(/!\[[^\]]*\]\([^)]*\)/g, ' ')
    .replace(/\[([^\]]*)\]\([^)]*\)/g, '$1')
    .replace(/<[^>]+>/g, ' ')
    .replace(/^\s{0,3}(#{1,6}|>|[-*+]|\d+\.)\s+/gm, ' ')
    .replace(/^\s*\|?[\s:|-]+\|[\s:|-]*$/gm, ' ')
    .replace(/^\s*[-*_]{3,}\s*$/gm, ' ')
    .replace(/[*_~]{1,3}/g, '')
    .replace(/\s+/g, ' ')
    .trim()
}

/** 正文 → 纯文本摘要 */
export function makeExcerpt(raw: string, options: ExcerptOptions = {}): string {
  const maxLength = Math.max(1, options.maxLength ?? 120)
  const suffix = options.suffix ?? '…'
  const plain = markdownToPlain(raw)
  const chars = toChars(plain)
  if (chars.length <= maxLength) return plain

  const floor = Math.floor(maxLength * FLOOR_RATIO)
  let end = maxLength
  let found = false

  // 1) 优先回退到最近的句末标点，连同标点一起保留
  for (let i = maxLength - 1; i >= floor; i--) {
    if (isSentenceEnd(chars, i)) {
      end = i + 1
      found = true
      break
    }
  }
  // 2) 没有合适的句末就回退到最近的空白（英文按词收尾）
  if (!found) {
    for (let i = maxLength - 1; i >= floor; i--) {
      if (/\s/.test(chars[i])) {
        end = i
        break
      }
    }
  }

  const text = chars
    .slice(0, end)
    .join('')
    .replace(/[\s,，、:：;；]+$/, '')
    .trimEnd()
  return text + suffix
}
