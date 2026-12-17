import { request } from './http'

export interface SeriesVO {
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

export interface SeriesArticleVO {
  id: number
  title: string
  slug: string
  summary: string
  cover: string
  publishTime?: string
  viewCount: number
  seriesSort: number
}

export interface SeriesDetailVO {
  series: SeriesVO
  articles: SeriesArticleVO[]
}

/** 专栏列表 */
export function getSeriesList() {
  return request<SeriesVO[]>({ url: '/series' })
}

/** 专栏详情（含文章列表） */
export function getSeriesDetail(slug: string) {
  return request<SeriesDetailVO>({ url: `/series/${slug}` })
}
