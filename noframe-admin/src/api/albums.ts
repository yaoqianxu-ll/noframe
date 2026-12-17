import { request } from './http'

export interface AdminAlbumVO {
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

export interface AlbumForm {
  title: string
  slug: string
  description: string
  cover: string
  sort: number
  status: number
}

export interface PhotoForm {
  url: string
  caption: string
  sort?: number | null
}

export function listAlbums() {
  return request<AdminAlbumVO[]>({ url: '/admin/albums' })
}

export function getAlbumDetail(id: number) {
  return request<AlbumDetailVO>({ url: `/admin/albums/${id}` })
}

export function createAlbum(data: AlbumForm) {
  return request<number>({ url: '/admin/albums', method: 'POST', data })
}

export function updateAlbum(id: number, data: AlbumForm) {
  return request<void>({ url: `/admin/albums/${id}`, method: 'PUT', data })
}

export function deleteAlbum(id: number) {
  return request<void>({ url: `/admin/albums/${id}`, method: 'DELETE' })
}

export function addAlbumPhoto(albumId: number, data: PhotoForm) {
  return request<number>({ url: `/admin/albums/${albumId}/photos`, method: 'POST', data })
}

export function updateAlbumPhoto(albumId: number, photoId: number, data: PhotoForm) {
  return request<void>({ url: `/admin/albums/${albumId}/photos/${photoId}`, method: 'PUT', data })
}

export function deleteAlbumPhoto(albumId: number, photoId: number) {
  return request<void>({ url: `/admin/albums/${albumId}/photos/${photoId}`, method: 'DELETE' })
}
