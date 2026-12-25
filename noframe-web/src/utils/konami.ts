/**
 * 键盘彩蛋：Konami 序列匹配器。
 *
 * 只做纯逻辑，不碰 DOM——调用方自己把 keydown 的 key 喂进 push()，
 * 返回 true 就说明序列刚刚凑齐，可以放彩蛋了（比如让标题抖一下）。
 * 输错一个键会从头重新匹配，不会因为手滑就彻底失效。
 */

/** ↑ ↑ ↓ ↓ ← → ← → B A */
export const KONAMI_SEQUENCE: readonly string[] = [
  'ArrowUp',
  'ArrowUp',
  'ArrowDown',
  'ArrowDown',
  'ArrowLeft',
  'ArrowRight',
  'ArrowLeft',
  'ArrowRight',
  'b',
  'a',
]

export interface SequenceMatcher {
  /** 喂入一个按键，凑满序列时返回 true */
  push(key: string): boolean
  /** 当前已经连续匹配到第几个键 */
  matched(): number
  /** 清空进度 */
  reset(): void
}

/** 归一化按键：字母不区分大小写，忽略首尾空白 */
function normalizeKey(key: string): string {
  return key.trim().length === 1 ? key.trim().toLowerCase() : key.trim()
}

/** 创建一个序列匹配器，默认匹配 Konami 序列 */
export function createSequenceMatcher(
  sequence: readonly string[] = KONAMI_SEQUENCE,
): SequenceMatcher {
  const target = sequence.map(normalizeKey)
  let index = 0

  return {
    push(key: string): boolean {
      const pressed = normalizeKey(key)
      if (pressed === target[index]) {
        index += 1
        if (index === target.length) {
          index = 0
          return true
        }
        return false
      }
      // 没对上就重头来，但如果这个键正好是序列的开头，就当第一步
      index = pressed === target[0] ? 1 : 0
      return false
    },
    matched(): number {
      return index
    },
    reset(): void {
      index = 0
    },
  }
}
