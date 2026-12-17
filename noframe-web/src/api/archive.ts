import { request } from './http'

export interface ArchiveTagVO {
  id: number
  name: string
  slug: string
}

export interface ArchiveItemVO {
  id: number
  title: string
  slug: string
  publishTime: string
  categoryName: string
  categoryId?: number
  tags: ArchiveTagVO[]
}

export interface ArchiveMonthVO {
  month: number
  count: number
  articles: ArchiveItemVO[]
}

export interface ArchiveYearVO {
  year: number
  count: number
  months: ArchiveMonthVO[]
}

/**
 * 文章归档（按年、月分组）。
 */
export function getArticleArchive() {
  return request<ArchiveYearVO[]>({ url: '/articles/archive' })
}
