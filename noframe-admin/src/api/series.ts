import { request } from './http'

export interface AdminSeriesVO {
  id: number
  title: string
  slug: string
  description: string
  cover: string
  sort: number
  /** 1 展示，0 隐藏 */
  status: number
  articleCount: number
  createTime: string
}

export interface AdminSeriesPayload {
  title: string
  slug?: string
  description?: string
  cover?: string
  sort?: number
  status?: number
}

/** 专栏列表（后台，包含隐藏专栏） */
export function listAdminSeries() {
  return request<AdminSeriesVO[]>({ url: '/admin/series' })
}

export function createSeries(data: AdminSeriesPayload) {
  return request<AdminSeriesVO>({ url: '/admin/series', method: 'POST', data })
}

export function updateSeries(id: number, data: AdminSeriesPayload) {
  return request<AdminSeriesVO>({ url: `/admin/series/${id}`, method: 'PUT', data })
}

export function deleteSeries(id: number) {
  return request<void>({ url: `/admin/series/${id}`, method: 'DELETE' })
}
