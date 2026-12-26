/**
 * 标签配色：把任意字符串（标签名、作者名）稳定地映射成一种颜色。
 *
 * 同一个名字永远得到同一个色相，刷新、换设备都不会变——适合给标签胶囊、
 * 头像占位底色用。纯函数、无依赖、不碰 DOM。
 */

export interface ToneColor {
  /** 色相 0–359 */
  hue: number
  /** 可直接写进 style 的 hsl 背景色（浅色模式） */
  background: string
  /** 浅色模式下可读的文字色 */
  foreground: string
  /** 深色模式下的背景色 */
  darkBackground: string
  /** 深色模式下的文字色 */
  darkForeground: string
}

/** FNV-1a 32 位哈希：短、稳、无依赖 */
function hashString(input: string): number {
  let hash = 0x811c9dc5
  for (let i = 0; i < input.length; i += 1) {
    hash ^= input.charCodeAt(i)
    hash = Math.imul(hash, 0x01000193)
  }
  return hash >>> 0
}

/** 按名字取一个稳定色相，可选偏移量用来避开相邻颜色 */
export function hueFromString(input: string, offset = 0): number {
  const seed = hashString(input.trim().toLowerCase())
  return (seed + offset) % 360
}

/**
 * 按名字生成一组标签配色。
 *
 * 饱和度与亮度固定，只让色相变化：浅底 + 深字，保证浅色和深色模式下都有足够对比度。
 */
export function toneFromString(input: string): ToneColor {
  const hue = hueFromString(input)
  return {
    hue,
    background: `hsl(${hue} 70% 93%)`,
    foreground: `hsl(${hue} 55% 30%)`,
    darkBackground: `hsl(${hue} 35% 22%)`,
    darkForeground: `hsl(${hue} 70% 82%)`,
  }
}
