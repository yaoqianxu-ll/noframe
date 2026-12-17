import { request } from './http'

export interface AlbumVO {
  id: number
  title: string
  slug: string
  description: string
  cover: string
  sort: number
  status: number
  photoCount: number
  createTime: string
}

export interface PhotoVO {
  id: number
  url: string
  caption: string
  sort: number
}

export interface AlbumDetailVO {
  id: number
  title: string
  slug: string
  description: string
  cover: string
  sort: number
  photoCount: number
  createTime: string
  photos: PhotoVO[]
}

/**
 * 前台相册列表（仅展示）。
 */
export function getAlbums() {
  return request<AlbumVO[]>({ url: '/gallery' })
}

/**
 * 相册详情（含照片）。
 */
export function getAlbumDetail(slug: string) {
  return request<AlbumDetailVO>({ url: `/gallery/${slug}` })
}
