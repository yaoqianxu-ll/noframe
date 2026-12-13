import { request, type PageResult } from './http'
import type { ArticleVO } from './content'

export interface UserProfileVO {
  id: number
  username: string
  nickname: string
  avatar: string
  bio: string
  online: boolean
  lastOnlineTime?: string
  createTime: string
  articleCount: number
  location?: string
}

export function getUserProfile(id: number) {
  return request<UserProfileVO>({ url: `/users/${id}` })
}

export function getUserArticles(id: number, params: { page?: number; pageSize?: number } = {}) {
  return request<PageResult<ArticleVO>>({ url: `/users/${id}/articles`, params })
}

export function getMyPublishedArticles(params: { page?: number; pageSize?: number } = {}) {
  return request<PageResult<ArticleVO>>({ url: '/users/me/articles', params })
}
