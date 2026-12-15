export interface DiffLine {
  type: 'equal' | 'add' | 'remove'
  text: string
  oldLine?: number
  newLine?: number
}

/**
 * 行级文本对比（LCS），用于文章版本 diff。
 */
export function diffLines(oldText: string, newText: string): DiffLine[] {
  const oldLines = (oldText || '').replace(/\r\n/g, '\n').split('\n')
  const newLines = (newText || '').replace(/\r\n/g, '\n').split('\n')
  const n = oldLines.length
  const m = newLines.length

  if (n * m > 4_000_000) {
    return [
      ...oldLines.map((text, i) => ({ type: 'remove' as const, text, oldLine: i + 1 })),
      ...newLines.map((text, i) => ({ type: 'add' as const, text, newLine: i + 1 })),
    ]
  }

  const dp = Array.from({ length: n + 1 }, () => new Uint32Array(m + 1))
  for (let i = n - 1; i >= 0; i -= 1) {
    for (let j = m - 1; j >= 0; j -= 1) {
      dp[i][j] = oldLines[i] === newLines[j]
        ? dp[i + 1][j + 1] + 1
        : Math.max(dp[i + 1][j], dp[i][j + 1])
    }
  }

  const result: DiffLine[] = []
  let i = 0
  let j = 0
  while (i < n && j < m) {
    if (oldLines[i] === newLines[j]) {
      result.push({ type: 'equal', text: oldLines[i], oldLine: i + 1, newLine: j + 1 })
      i += 1
      j += 1
    } else if (dp[i + 1][j] >= dp[i][j + 1]) {
      result.push({ type: 'remove', text: oldLines[i], oldLine: i + 1 })
      i += 1
    } else {
      result.push({ type: 'add', text: newLines[j], newLine: j + 1 })
      j += 1
    }
  }
  while (i < n) {
    result.push({ type: 'remove', text: oldLines[i], oldLine: i + 1 })
    i += 1
  }
  while (j < m) {
    result.push({ type: 'add', text: newLines[j], newLine: j + 1 })
    j += 1
  }
  return result
}
