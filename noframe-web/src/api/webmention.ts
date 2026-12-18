import { request } from './http'

export interface WebmentionVO {
  id: number
  /** 提及来源页面地址（外链） */
  sourceUrl: string
  /** 来源作者名 */
  authorName?: string | null
  /** 来源作者主页地址 */
  authorUrl?: string | null
  /** 来源内容摘要 */
  contentExcerpt?: string | null
  /** mention / reply / like / repost */
  mentionType: string
  /** 验证通过时间 */
  verifiedAt?: string | null
  createTime: string
}

export function getArticleWebmentions(articleId: number) {
  return request<WebmentionVO[]>({ url: `/articles/${articleId}/webmentions` })
}
