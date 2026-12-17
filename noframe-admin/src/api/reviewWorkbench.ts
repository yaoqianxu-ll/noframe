import { pageReviewArticles } from './reviews'
import { pageAvatarReviews } from './avatar'
import { pageComments } from './comments'
import { pageGuestbook } from './guestbook'
import { pageFriendLinks } from './friendlinks'

export interface ReviewCounts {
  article: number
  avatar: number
  comment: number
  guestbook: number
  friendlink: number
}

/**
 * 并行拉取各类待审内容总数。
 * 单个接口失败按 0 处理，不影响其他类型的统计。
 */
export async function getReviewCounts(): Promise<ReviewCounts> {
  const [article, avatar, comment, guestbook, friendlink] = await Promise.allSettled([
    pageReviewArticles({ page: 1, pageSize: 1, reviewStatus: 1 }),
    pageAvatarReviews({ page: 1, pageSize: 1 }),
    pageComments({ page: 1, pageSize: 1, status: 0 }),
    pageGuestbook({ page: 1, pageSize: 1, status: 0 }),
    pageFriendLinks({ page: 1, pageSize: 1, status: 0 }),
  ])

  return {
    article: article.status === 'fulfilled' ? article.value.total : 0,
    avatar: avatar.status === 'fulfilled' ? avatar.value.total : 0,
    comment: comment.status === 'fulfilled' ? comment.value.total : 0,
    guestbook: guestbook.status === 'fulfilled' ? guestbook.value.total : 0,
    friendlink: friendlink.status === 'fulfilled' ? friendlink.value.total : 0,
  }
}
