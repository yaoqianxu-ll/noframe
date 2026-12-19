import { request, type PageResult } from './http'

/** 灵感类型：文字 / 链接 / 图片 */
export type InspirationType = 'TEXT' | 'LINK' | 'IMAGE'

/** 灵感来源：站点内 / PWA 分享 / Telegram */
export type InspirationSource = 'WEB' | 'SHARE' | 'TELEGRAM'

/** 灵感状态：0 收件箱 / 1 已整理 / 2 已归档 */
export type InspirationStatus = 0 | 1 | 2

export interface InspirationVO {
  id: number
  type: InspirationType
  content: string
  url?: string | null
  imageUrl?: string | null
  source: InspirationSource
  status: InspirationStatus
  /** AI 生成并保存的写作提纲（未生成时为空） */
  outline?: string | null
  /** AI 拟定的文章标题（未生成时为空） */
  outlineTitle?: string | null
  articleId?: number | null
  createTime: string
  updateTime: string
}

export interface InspirationOutlineVO {
  title: string
  outline: string
}

export interface InspirationPageParams {
  page?: number
  pageSize?: number
  status?: InspirationStatus | null
  type?: InspirationType | null
  keyword?: string
}

export interface InspirationCreatePayload {
  content: string
  type: InspirationType
  url?: string
  imageUrl?: string
  source?: 'WEB' | 'SHARE'
}

export interface InspirationUpdatePayload {
  content: string
  type: InspirationType
  url?: string
  imageUrl?: string
  status?: InspirationStatus
}

/** 灵感箱 → 写作页的交接数据，存放在 sessionStorage */
export interface InspirationDraft {
  inspirationId: number
  title: string
  outline: string
  content: string
  url: string
}

export const INSPIRATION_DRAFT_KEY = 'noframe_inspiration_draft'

/** 打开全站快捷灵感捕获弹窗的全局事件（头部图标触发，弹窗组件监听） */
export const INSPIRATION_CAPTURE_EVENT = 'noframe:open-inspiration-capture'

export const INSPIRATION_TYPE_LABELS: Record<InspirationType, string> = {
  TEXT: '文字',
  LINK: '链接',
  IMAGE: '图片',
}

export const INSPIRATION_SOURCE_LABELS: Record<InspirationSource, string> = {
  WEB: '网页',
  SHARE: '分享',
  TELEGRAM: 'Telegram',
}

/** 灵感内容上限，与后端 @Size(max = 2000) 保持一致 */
export const INSPIRATION_CONTENT_LIMIT = 2000

export function inspirationTypeLabel(type?: string | null): string {
  if (!type) return '文字'
  return INSPIRATION_TYPE_LABELS[type as InspirationType] || '文字'
}

export function inspirationSourceLabel(source?: string | null): string {
  if (!source) return '网页'
  return INSPIRATION_SOURCE_LABELS[source as InspirationSource] || source
}

/**
 * 根据已填写的内容推导灵感类型：有图片即图片；只有链接（内容很少）即链接；其余为文字。
 */
export function detectInspirationType(content: string, url: string, imageUrl: string): InspirationType {
  if (imageUrl.trim()) return 'IMAGE'
  const text = content.trim()
  if (url.trim() && (text.length === 0 || text.length <= 120)) return 'LINK'
  return 'TEXT'
}

/**
 * 灵感内容不能为空（后端 @NotBlank），只有链接 / 图片时用地址兜底。
 */
export function resolveInspirationContent(content: string, url: string, imageUrl: string): string {
  const text = content.trim()
  if (text) return text.slice(0, INSPIRATION_CONTENT_LIMIT)
  const fallback = url.trim() || imageUrl.trim()
  return fallback.slice(0, INSPIRATION_CONTENT_LIMIT)
}

export function listInspirations(params: InspirationPageParams = {}) {
  const query: Record<string, string | number> = {
    page: params.page ?? 1,
    pageSize: params.pageSize ?? 20,
  }
  if (params.status !== null && params.status !== undefined) query.status = params.status
  if (params.type) query.type = params.type
  if (params.keyword && params.keyword.trim()) query.keyword = params.keyword.trim()
  return request<PageResult<InspirationVO>>({ url: '/inspirations', params: query })
}

export function getInspiration(id: number) {
  return request<InspirationVO>({ url: `/inspirations/${id}` })
}

export function createInspiration(data: InspirationCreatePayload) {
  return request<InspirationVO>({ url: '/inspirations', method: 'POST', data })
}

export function updateInspiration(id: number, data: InspirationUpdatePayload) {
  return request<InspirationVO>({ url: `/inspirations/${id}`, method: 'PUT', data })
}

export function deleteInspiration(id: number) {
  return request<void>({ url: `/inspirations/${id}`, method: 'DELETE' })
}

/** AI 扩写提纲，耗时 10-30 秒，需要单独放宽超时 */
export function generateInspirationOutline(id: number) {
  return request<InspirationOutlineVO>({
    url: `/inspirations/${id}/outline`,
    method: 'POST',
    timeout: 90000,
  })
}

export function convertInspiration(id: number, articleId?: number) {
  return request<InspirationVO>({
    url: `/inspirations/${id}/convert`,
    method: 'POST',
    data: articleId ? { articleId } : {},
  })
}

/** 写入交接草稿，写作页挂载时读取 */
export function saveInspirationDraft(draft: InspirationDraft) {
  try {
    sessionStorage.setItem(INSPIRATION_DRAFT_KEY, JSON.stringify(draft))
  } catch {
    // 隐私模式下 sessionStorage 不可用，忽略即可
  }
}

export function readInspirationDraft(): InspirationDraft | null {
  try {
    const raw = sessionStorage.getItem(INSPIRATION_DRAFT_KEY)
    if (!raw) return null
    const parsed = JSON.parse(raw) as Partial<InspirationDraft>
    return {
      inspirationId: Number(parsed.inspirationId) || 0,
      title: parsed.title ? String(parsed.title) : '',
      outline: parsed.outline ? String(parsed.outline) : '',
      content: parsed.content ? String(parsed.content) : '',
      url: parsed.url ? String(parsed.url) : '',
    }
  } catch {
    return null
  }
}

export function clearInspirationDraft() {
  try {
    sessionStorage.removeItem(INSPIRATION_DRAFT_KEY)
  } catch {
    // 忽略存储异常
  }
}
