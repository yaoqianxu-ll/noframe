import { request, type PageResult } from './http'
import type { ArticleVO } from './content'

export interface InteractionVO {
  liked: boolean
  favorited: boolean
  likeCount: number
  favoriteCount: number
  commentCount: number
}

export interface CommentVO {
  id: number
  articleId: number
  userId: number
  nickname: string
  avatar: string
  content: string
  parentId: number
  rootId: number
  createTime: string
  replies: CommentVO[]
}

export function getInteraction(articleId: number) {
  return request<InteractionVO>({ url: `/articles/${articleId}/interaction` })
}

export function likeArticle(articleId: number) {
  return request<void>({ url: `/articles/${articleId}/like`, method: 'POST' })
}

export function unlikeArticle(articleId: number) {
  return request<void>({ url: `/articles/${articleId}/like`, method: 'DELETE' })
}

export function favoriteArticle(articleId: number) {
  return request<void>({ url: `/articles/${articleId}/favorite`, method: 'POST' })
}

export function unfavoriteArticle(articleId: number) {
  return request<void>({ url: `/articles/${articleId}/favorite`, method: 'DELETE' })
}

export function getComments(articleId: number) {
  return request<CommentVO[]>({ url: `/articles/${articleId}/comments` })
}

export function createComment(data: { articleId: number; content: string; parentId?: number | null }) {
  return request<void>({ url: '/comments', method: 'POST', data })
}

export function getMyFavorites(page = 1, pageSize = 10) {
  return request<PageResult<ArticleVO>>({ url: '/users/me/favorites', params: { page, pageSize } })
}

export interface GuestbookVO {
  id: number
  userId: number
  nickname: string
  avatar: string
  content: string
  replyContent?: string | null
  replyTime?: string | null
  createTime: string
}

export function getGuestbookMessages(page = 1, pageSize = 10) {
  return request<PageResult<GuestbookVO>>({ url: '/guestbook', params: { page, pageSize } })
}

export function createGuestbookMessage(data: { content: string }) {
  return request<void>({ url: '/guestbook', method: 'POST', data })
}

export interface QuestionVO {
  id: number
  nickname: string
  avatar?: string | null
  content: string
  answerContent?: string | null
  answerTime?: string | null
  createTime: string
}

export function getQuestions(page = 1, pageSize = 10) {
  return request<PageResult<QuestionVO>>({ url: '/questions', params: { page, pageSize } })
}

export function createQuestion(data: { content: string; nickname?: string }) {
  return request<void>({ url: '/questions', method: 'POST', data })
}
