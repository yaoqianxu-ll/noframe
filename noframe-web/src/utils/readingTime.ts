/**
 * 阅读时长：把文章正文粗略折算成「几分钟读完」，给文章详情页与列表卡片共用。
 *
 * 中文按字、英文按词分别计数，先去掉代码块、图片、链接地址这些不占阅读时间的东西，
 * 再按每分钟 400 字 / 220 词折算。纯函数、无依赖、不碰接口。
 */

/** 每分钟大致读完的中文字符数 */
const CJK_PER_MINUTE = 400
/** 每分钟大致读完的英文单词数 */
const WORD_PER_MINUTE = 220
/** 再短的文章也显示 1 分钟，不出现「0 分钟」 */
const MIN_MINUTES = 1

export interface ReadingStats {
  /** 预估阅读时长（分钟，向上取整，至少 1） */
  minutes: number
  /** 中日韩字符数 */
  cjk: number
  /** 英文等按空白切分的词数 */
  words: number
}

/** 去掉不占阅读时间的标记：代码块、行内代码、图片、链接地址、HTML 标签 */
function stripNoise(raw: string): string {
  return raw
    .replace(/```[\s\S]*?```/g, ' ')
    .replace(/`[^`\n]*`/g, ' ')
    .replace(/!\[[^\]]*\]\([^)]*\)/g, ' ')
    .replace(/\[([^\]]*)\]\([^)]*\)/g, '$1')
    .replace(/<[^>]+>/g, ' ')
    .replace(/^[ \t]*[#>]+[ \t]*/gm, ' ')
    .replace(/[*_~]{1,3}/g, ' ')
}

/** 统计字数：中日韩字符单独算，其余按空白切词 */
export function countText(text: string): { cjk: number; words: number } {
  const plain = stripNoise(text || '')
  const cjkMatches = plain.match(/[\u3040-\u30ff\u3400-\u4dbf\u4e00-\u9fff\uac00-\ud7af]/g)
  const cjk = cjkMatches ? cjkMatches.length : 0
  const rest = plain.replace(/[\u3040-\u30ff\u3400-\u4dbf\u4e00-\u9fff\uac00-\ud7af]/g, ' ')
  const words = rest.split(/\s+/).filter((token) => /[0-9A-Za-z]/.test(token)).length
  return { cjk, words }
}

/** 正文 → 阅读统计 */
export function readingStats(text: string): ReadingStats {
  const { cjk, words } = countText(text)
  const minutes = Math.max(MIN_MINUTES, Math.ceil(cjk / CJK_PER_MINUTE + words / WORD_PER_MINUTE))
  return { minutes, cjk, words }
}

/** 只要分钟数时的快捷方法 */
export function readingMinutes(text: string): number {
  return readingStats(text).minutes
}
