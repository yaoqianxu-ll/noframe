/**
 * 相对时间：把时间换算成「刚刚」「5 分钟前」「昨天 14:30」这类中文口语说法。
 *
 * 文章卡片、评论列表、聊天会话里直接显示完整日期太占地方，近的时间用相对说法更顺眼；
 * 超过一周就退回具体日期，免得出现「37 天前」这种还得心算的表达。
 * 支持后端常见的 `yyyy-MM-dd HH:mm:ss` 字符串、时间戳和 Date；
 * 「现在」可以由调用方传入，方便测试和保持同屏时间一致。
 * 纯函数、无依赖、不碰 DOM。
 */

export type TimeInput = string | number | Date | null | undefined

/** 一分钟 / 一小时 / 一天的毫秒数 */
const MINUTE = 60_000
const HOUR = 60 * MINUTE
const DAY = 24 * HOUR

/** 把各种输入统一成 Date，解析不了返回 null */
function toDate(value: TimeInput): Date | null {
  if (value == null || value === '') return null
  if (value instanceof Date) return Number.isNaN(value.getTime()) ? null : value
  if (typeof value === 'number') {
    const fromNumber = new Date(value)
    return Number.isNaN(fromNumber.getTime()) ? null : fromNumber
  }
  const text = value.trim()
  if (!text) return null
  // 纯数字字符串按时间戳处理
  if (/^\d+$/.test(text)) {
    const numeric = new Date(Number(text))
    return Number.isNaN(numeric.getTime()) ? null : numeric
  }
  const date = new Date(text.replace(' ', 'T'))
  return Number.isNaN(date.getTime()) ? null : date
}

/** 两个时间相差的自然日数（按本地日历日算，不受时分秒影响） */
function calendarDayDiff(later: Date, earlier: Date): number {
  const laterUtc = Date.UTC(later.getFullYear(), later.getMonth(), later.getDate())
  const earlierUtc = Date.UTC(earlier.getFullYear(), earlier.getMonth(), earlier.getDate())
  return Math.round((laterUtc - earlierUtc) / DAY)
}

const pad2 = (n: number): string => String(n).padStart(2, '0')

/** 具体日期：同年省略年份，跨年带上年份 */
function absoluteDate(date: Date, now: Date): string {
  const month = date.getMonth() + 1
  const day = date.getDate()
  if (date.getFullYear() === now.getFullYear()) {
    return `${month}月${day}日`
  }
  return `${date.getFullYear()}年${month}月${day}日`
}

/**
 * 相对时间。
 *
 * @param value 目标时间（字符串 / 时间戳 / Date）
 * @param now   参照的「现在」，默认取当前时间
 * @returns 中文相对时间；无法解析时返回空串
 */
export function relativeTime(value: TimeInput, now: number | Date = Date.now()): string {
  const date = toDate(value)
  const current = toDate(now) ?? new Date()
  if (!date) return ''

  const diff = current.getTime() - date.getTime()
  const absDiff = Math.abs(diff)

  // 一分钟内（含前后一点点误差）都算刚刚
  if (absDiff < MINUTE) return '刚刚'

  // 未来的时间：用「后」的说法，超过一天就退回具体日期
  if (diff < 0) {
    if (absDiff < HOUR) return `${Math.floor(absDiff / MINUTE)} 分钟后`
    if (absDiff < DAY) return `${Math.floor(absDiff / HOUR)} 小时后`
    return absoluteDate(date, current)
  }

  if (diff < HOUR) return `${Math.floor(diff / MINUTE)} 分钟前`

  const dayDiff = calendarDayDiff(current, date)
  if (dayDiff === 0) return `${Math.floor(diff / HOUR)} 小时前`
  if (dayDiff === 1) return `昨天 ${pad2(date.getHours())}:${pad2(date.getMinutes())}`
  if (dayDiff < 7) return `${dayDiff} 天前`
  return absoluteDate(date, current)
}
