import client, { request } from './http'

/** 导入目标：文章草稿 / 笔记（笔记仅管理员可用） */
export type ContentTransferTarget = 'ARTICLE' | 'NOTE'

/** 后端 ImportResultVO：Obsidian 导入统计 */
export interface ImportResultVO {
  /** 解析到的 Markdown 总数 */
  total: number
  /** 成功创建的数量 */
  imported: number
  /** 被跳过的数量 */
  skipped: number
  /** 导入失败的数量 */
  failed: number
  /** 未导入的附件数量 */
  skippedAttachments: number
  /** 处理明细 / 原因摘要 */
  messages: string[]
}

/** 导出结果：ZIP Blob 与建议文件名 */
export interface ContentExportResult {
  blob: Blob
  fileName: string
}

function pad(value: number): string {
  return value < 10 ? `0${value}` : String(value)
}

/** fallback 文件名：noframe-export-yyyyMMdd-HHmm.zip */
function fallbackFileName(): string {
  const now = new Date()
  const stamp =
    `${now.getFullYear()}${pad(now.getMonth() + 1)}${pad(now.getDate())}` +
    `-${pad(now.getHours())}${pad(now.getMinutes())}`
  return `noframe-export-${stamp}.zip`
}

/**
 * 从 Content-Disposition 解析文件名，优先 RFC 5987 的 filename*，再退回普通 filename。
 * 解析不到返回 null，由调用方使用 fallback。
 */
function parseFileName(disposition?: string | null): string | null {
  if (!disposition) return null
  const utf8 = /filename\*=(?:UTF-8'')?([^;]+)/i.exec(disposition)
  if (utf8) {
    try {
      return decodeURIComponent(utf8[1].trim().replace(/^"|"$/g, ''))
    } catch {
      // 解码失败时继续尝试普通 filename
    }
  }
  const plain = /filename="?([^";]+)"?/i.exec(disposition)
  if (plain) {
    const name = plain[1].trim()
    if (name) return name
  }
  return null
}

/** 后端以 blob 形式返回的 JSON 错误体，尽力取出 message */
async function readBlobMessage(blob: Blob): Promise<string> {
  try {
    const text = await blob.text()
    const data = JSON.parse(text) as { message?: string }
    return data.message || '导出失败'
  } catch {
    return '导出失败'
  }
}

/**
 * 导出当前用户（管理员为全站）全部文章与笔记为 ZIP。
 * 使用默认 axios client 发 blob 请求；用 validateStatus 兜住错误响应，
 * 以便在 responseType 为 blob 时仍能把 JSON 错误体解析出 message。
 */
export async function exportContent(): Promise<ContentExportResult> {
  const response = await client.request<Blob>({
    url: '/studio/content/export',
    method: 'GET',
    responseType: 'blob',
    timeout: 120000,
    // 交由调用方统一判定状态码，避免拦截器把 blob 错误体转成通用文案
    validateStatus: () => true,
  })

  const contentType = String(response.headers?.['content-type'] || response.data?.type || '')
  const isJson = contentType.includes('application/json')
  const isErrorStatus = response.status < 200 || response.status >= 300

  if (isErrorStatus || isJson) {
    throw new Error(await readBlobMessage(response.data))
  }

  const disposition = response.headers?.['content-disposition'] as string | undefined
  return {
    blob: response.data,
    fileName: parseFileName(disposition) || fallbackFileName(),
  }
}

/** 用 URL.createObjectURL 触发浏览器下载并回收对象 URL */
export function saveContentExport(blob: Blob, fileName: string): void {
  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = fileName
  link.rel = 'noopener'
  document.body.appendChild(link)
  link.click()
  document.body.removeChild(link)
  URL.revokeObjectURL(url)
}

/**
 * 上传 Obsidian 仓库 ZIP 并创建草稿。
 * 不手动设置 Content-Type：让 axios 依据 FormData 自动补全 multipart boundary。
 */
export function importObsidian(file: File, target: ContentTransferTarget): Promise<ImportResultVO> {
  const formData = new FormData()
  formData.append('file', file)
  formData.append('target', target)
  return request<ImportResultVO>({
    url: '/studio/content/import/obsidian',
    method: 'POST',
    data: formData,
    timeout: 120000,
  })
}
