/**
 * 每日一句：按本地日期稳定地挑一句话，用于首页问候、手记占位与 404 页的碎碎念。
 *
 * 同一天刷新多少次都是同一句，第二天自然换掉——不需要接口，也不占存储。
 */

export interface Whisper {
  /** 按小时划分的时段，用于挑选问候语 */
  period: 'dawn' | 'morning' | 'noon' | 'afternoon' | 'evening' | 'night'
  /** 该时段的问候语 */
  greeting: string
}

const WHISPERS: readonly string[] = [
  '今天也可以慢一点，实验室不打卡。',
  '写下的每一行，都算是给未来留的线索。',
  '先把想法跑起来，再谈优雅。',
  '灵感不常有，咖啡常有。',
  '改到第 7 版的时候，记得站起来走走。',
  '没有框架，也别忘了先搭个脚手架。',
  '一个能跑的原型，胜过三页设计方案。',
  '博客不必日更，但草稿箱要常开。',
  '报错是系统在跟你说话，别把耳朵关上。',
  '把喜欢的东西记下来，它们会自己长成体系。',
  '今天的进度不是代码行数，是想清楚了什么。',
  '先让它对，再让它快。',
  '半夜的灵感请写进文件，不要写在脑子里。',
  '把复杂留给自己，把简单留给来访的人。',
]

const GREETINGS: Record<Whisper['period'], string> = {
  dawn: '还没睡？',
  morning: '早上好',
  noon: '中午好',
  afternoon: '下午好',
  evening: '晚上好',
  night: '夜深了',
}

/** FNV-1a 32 位哈希：短、稳、无依赖 */
function hash32(text: string): number {
  let h = 0x811c9dc5
  for (let i = 0; i < text.length; i += 1) {
    h ^= text.charCodeAt(i)
    h = Math.imul(h, 0x01000193)
  }
  return h >>> 0
}

/** 本地日期键，形如 2026-12-23 */
export function dayKey(date: Date = new Date()): string {
  const y = date.getFullYear()
  const m = `${date.getMonth() + 1}`.padStart(2, '0')
  const d = `${date.getDate()}`.padStart(2, '0')
  return `${y}-${m}-${d}`
}

/** 按小时判定时段（0-4 凌晨，5-10 上午，11-13 中午，14-17 下午，18-21 晚上，22-23 深夜） */
export function periodOf(date: Date = new Date()): Whisper['period'] {
  const h = date.getHours()
  if (h < 5) return 'dawn'
  if (h < 11) return 'morning'
  if (h < 14) return 'noon'
  if (h < 18) return 'afternoon'
  if (h < 22) return 'evening'
  return 'night'
}

/** 今日一句：同一日期恒定，跨天自动更换 */
export function whisperOfTheDay(date: Date = new Date()): string {
  return WHISPERS[hash32(dayKey(date)) % WHISPERS.length]
}

/** 带时段问候的一句话，例：下午好，先把想法跑起来，再谈优雅。 */
export function greetWithWhisper(date: Date = new Date()): string {
  return `${GREETINGS[periodOf(date)]}，${whisperOfTheDay(date)}`
}
