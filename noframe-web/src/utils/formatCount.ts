/**
 * 数字计数格式化：把阅读量、点赞数这类大数字变成中文习惯的「1.2 万」「3.4 亿」。
 *
 * 一万以下原样显示（去掉多余小数），往上按万、亿进位并保留一位小数，
 * 末尾的 .0 会被抹掉；进位后刚好凑满下一个单位（如 9999.9 万 → 1 亿）时自动升级。
 * 纯函数、无依赖、不碰 DOM。
 */

const UNITS: Array<{ value: number; label: string }> = [
  { value: 1e8, label: '亿' },
  { value: 1e4, label: '万' },
]

/** 去掉小数末尾的 0，整数部分也不留孤零零的小数点 */
function trimZero(text: string): string {
  return text.includes('.') ? text.replace(/\.?0+$/, '') : text
}

export interface FormatCountOptions {
  /** 万/亿单位下保留的小数位数，默认 1 */
  digits?: number
  /** 小于一万时是否加千分位逗号，默认 false */
  separator?: boolean
}

/**
 * 格式化计数：12345 → 1.2万，10000 → 1万，99999 → 10万。
 *
 * - 非有限数字（NaN、±Infinity）一律按 0 处理；
 * - 负数保留负号，按绝对值进位；
 * - 小于一万的部分四舍五入到整数。
 */
export function formatCount(value: number, options: FormatCountOptions = {}): string {
  const digits = Math.max(0, Math.floor(options.digits ?? 1))
  if (!Number.isFinite(value)) return '0'

  const sign = value < 0 ? '-' : ''
  const abs = Math.abs(value)

  if (abs < UNITS[UNITS.length - 1].value) {
    const rounded = Math.round(abs)
    const text = options.separator ? rounded.toLocaleString('en-US') : String(rounded)
    return `${sign}${text}`
  }

  let index = UNITS.length - 1
  while (index > 0 && abs >= UNITS[index - 1].value) {
    index -= 1
  }

  let unit = UNITS[index]
  const factor = 10 ** digits
  let scaled = Math.round((abs / unit.value) * factor) / factor

  // 进位后越过当前单位上限（如 9999.9 万 → 10000 万）时升到更大的单位
  if (index > 0 && scaled * unit.value >= UNITS[index - 1].value) {
    unit = UNITS[index - 1]
    scaled = Math.round((abs / unit.value) * factor) / factor
  }

  return `${sign}${trimZero(scaled.toFixed(digits))}${unit.label}`
}
