import { request, type PageResult } from './http'

export interface UserVO {
  id: number
  email: string
  nickname: string
  avatar: string
  bio: string
  status: number
  roles: string[]
  lastLoginTime?: string
  createTime?: string
}

export interface LoginVO {
  token: string
  tokenName: string
  user: UserVO
}

export interface LoginLogVO {
  id: number
  email: string
  ip: string
  userAgent: string
  deviceType?: string
  osName?: string
  osVersion?: string
  browserName?: string
  loginType: string
  success: number
  message: string
  createTime: string
}

export function loginByPassword(data: { email: string; password: string }) {
  return request<LoginVO>({ url: '/auth/login/password', method: 'POST', data })
}

export function adminLogin(data: { username: string; password: string }) {
  return request<LoginVO>({ url: '/auth/admin/login', method: 'POST', data })
}

export function getMe() {
  return request<UserVO>({ url: '/auth/me' })
}

export function logoutApi() {
  return request<void>({ url: '/auth/logout', method: 'POST' })
}

export function pageUsers(params: {
  page?: number
  pageSize?: number
  keyword?: string
  status?: number | null
}) {
  return request<PageResult<UserVO>>({ url: '/admin/users', params })
}

export function updateUserStatus(id: number, status: number) {
  return request<void>({ url: `/admin/users/${id}/status`, method: 'PATCH', data: { status } })
}

export function updateUserRole(id: number, roleCode: string) {
  return request<void>({ url: `/admin/users/${id}/role`, method: 'PUT', data: { roleCode } })
}

export function pageLoginLogs(params: {
  page?: number
  pageSize?: number
  email?: string
  success?: number | null
}) {
  return request<PageResult<LoginLogVO>>({ url: '/admin/login-logs', params })
}
