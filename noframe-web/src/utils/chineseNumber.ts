/**
 * 中文数字：把整数写成「一万二千三百四十五」这样的中文读法。
 *
 * 站内偶尔需要中文数字——「第三篇」「十二分钟阅读」、实验室里的趣味工具等，
 * 自己拼字符串容易在零和多级单位上出错，这里统一处理：
 * - 10–19 开头的「十」不写「一」（十、十一、十万），但 110 仍读「一百一十」；
 * - 跨级缺位补一个「零」（10005 → 一万零五，100000001 → 一亿零一）；
 * - 支持负数（前缀「负」）和最多约 9000 万亿以内的安全整数；
 * - 小数四舍五入到整数，非有限数字返回空串。
 * 纯函数、无依赖、不碰 DOM。
 */

const DIGITS = ['零', '一', '二', '三', '四', '五', '六', '七', '八', '九']
const SMALL_UNITS = ['', '十', '百', '千']
/** 每四位一节的大单位：个、万、亿、万亿 */
const BIG_UNITS = ['', '万', '亿', '万亿']

/** 把 1–9999 的一节转成中文；isTop 表示这是整个数字最高的一节 */
function sectionToChinese(section: number, isTop: boolean): string {
  let result = ''
  let pendingZero = false
  let started = false

  for (let pos = 3; pos >= 0; pos -= 1) {
    const digit = Math.floor(section / 10 ** pos) % 10
    if (digit === 0) {
      if (started) pendingZero = true
      continue
    }
    if (pendingZero) {
      result += '零'
      pendingZero = false
    }
    // 最高一节以 10–19 开头时省略「一」：十、十一、十万
    if (pos === 1 && digit === 1 && !started && isTop) {
      result += SMALL_UNITS[1]
    } else {
      result += DIGITS[digit] + SMALL_UNITS[pos]
    }
    started = true
  }

  return result
}

/**
 * 整数转中文读法。
 *
 * @param value 目标数字，小数会四舍五入
 * @returns 中文数字字符串；非有限数字或超出安全整数范围时返回空串
 */
export function toChineseNumber(value: number): string {
  if (!Number.isFinite(value)) return ''
  const rounded = Math.round(value)
  if (!Number.isSafeInteger(rounded)) return ''

  if (rounded === 0) return '零'
  const sign = rounded < 0 ? '负' : ''
  const abs = Math.abs(rounded)

  // 按四位一节拆开，低位在前
  const sections: number[] = []
  let rest = abs
  while (rest > 0) {
    sections.push(rest % 10000)
    rest = Math.floor(rest / 10000)
  }
  if (sections.length > BIG_UNITS.length) return ''

  let result = ''
  let zeroBetween = false

  for (let i = sections.length - 1; i >= 0; i -= 1) {
    const section = sections[i]
    if (section === 0) {
      if (result) zeroBetween = true
      continue
    }
    // 中间隔着整节的零，或本节不足四位（如 一万零五）时补「零」
    if (result && (zeroBetween || section < 1000)) {
      result += '零'
    }
    result += sectionToChinese(section, i === sections.length - 1) + BIG_UNITS[i]
    zeroBetween = false
  }

  return sign + result
}
