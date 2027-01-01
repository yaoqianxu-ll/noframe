/**
 * 模糊匹配：按顺序挑出文本里和查询词对得上的字符，返回得分与命中下标。
 *
 * 命令面板目前只做连续子串匹配，输入「文归」搜不到「文章归档」。
 * 这里用子序列匹配，连续命中、落在词边界上、靠前的匹配都会加分，
 * 返回的 indices 可直接拿来给命中的字符高亮。
 * 不区分大小写，查询词里的空白会被忽略。
 * 纯函数、无依赖、不碰 DOM。
 */

export interface FuzzyResult {
  /** 匹配得分，越高越匹配；空查询为 0 */
  score: number
  /** 命中的字符在原文中的下标，按升序排列 */
  indices: number[]
}

const CHAR_SCORE = 10
const CONSECUTIVE_BONUS = 15
const BOUNDARY_BONUS = 12
const FIRST_CHAR_BONUS = 8

/** 词分隔符：空格、横线、下划线、斜杠、点、冒号 */
function isSeparator(ch: string): boolean {
  return /[\s\-_/.:]/.test(ch)
}

/** 是否是词边界：文本开头、前一个字符是分隔符、或从 a 到 B 的小驼峰处 */
function isBoundary(text: string, index: number): boolean {
  if (index === 0) return true
  const prev = text[index - 1]
  const current = text[index]
  if (isSeparator(prev)) return true
  return /[a-z]/.test(prev) && /[A-Z]/.test(current)
}

/**
 * 模糊匹配查询词与文本。
 *
 * @param query 查询词
 * @param text  待匹配的文本
 * @returns 匹配成功返回得分与命中下标；不匹配返回 null；
 *          查询词为空（或只有空白）时返回 `{ score: 0, indices: [] }`
 */
export function fuzzyMatch(query: string, text: string): FuzzyResult | null {
  const needles = Array.from(query).filter((ch) => !/\s/.test(ch)).map((ch) => ch.toLowerCase())
  if (needles.length === 0) return { score: 0, indices: [] }
  if (!text) return null

  const indices: number[] = []
  let score = 0
  let searchFrom = 0

  for (let n = 0; n < needles.length; n += 1) {
    let found = -1
    for (let i = searchFrom; i < text.length; i += 1) {
      if (text[i].toLowerCase() === needles[n]) {
        found = i
        break
      }
    }
    if (found === -1) return null

    const prev = indices[indices.length - 1]
    if (n > 0 && found === prev + 1) {
      score += CONSECUTIVE_BONUS
    }
    if (isBoundary(text, found)) {
      score += BOUNDARY_BONUS
    }
    score += CHAR_SCORE

    indices.push(found)
    searchFrom = found + 1
  }

  // 开头离得越远越不相关；命中第一个字符时额外加分
  const first = indices[0]
  if (first === 0) {
    score += FIRST_CHAR_BONUS
  } else {
    score -= Math.min(first, 10)
  }

  return { score, indices }
}
