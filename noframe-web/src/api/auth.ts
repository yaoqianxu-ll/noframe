import { request, type PageResult } from './http'

export interface UserVO {
  id: number
  email: string
  nickname: string
  avatar: string
  pendingAvatar?: string
  avatarReviewStatus?: number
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
  loginType: string
  success: number
  message: string
  createTime: string
}

export function sendEmailCode(email: string, scene: 'REGISTER' | 'LOGIN' | 'RESET' | 'CHANGE') {
  return request<void>({ url: '/auth/email/send-code', method: 'POST', data: { email, scene } })
}

export function register(data: { email: string; code: string; password: string; nickname?: string }) {
  return request<LoginVO>({ url: '/auth/register', method: 'POST', data })
}

export function loginByPassword(data: { email: string; password: string }) {
  return request<LoginVO>({ url: '/auth/login/password', method: 'POST', data })
}

export function loginByCode(data: { email: string; code: string }) {
  return request<LoginVO>({ url: '/auth/login/code', method: 'POST', data })
}

export function getMe() {
  return request<UserVO>({ url: '/auth/me' })
}

export function updateProfile(data: { nickname?: string; avatar?: string; bio?: string }) {
  return request<UserVO>({ url: '/auth/profile', method: 'PUT', data })
}

export function changeEmail(data: { newEmail: string; code: string }) {
  return request<UserVO>({ url: '/auth/email/change', method: 'POST', data })
}

export function changePassword(data: { oldPassword: string; newPassword: string }) {
  return request<void>({ url: '/auth/password/change', method: 'POST', data })
}

export function resetPassword(data: { email: string; code: string; newPassword: string }) {
  return request<void>({ url: '/auth/password/reset', method: 'POST', data })
}

export function logoutApi() {
  return request<void>({ url: '/auth/logout', method: 'POST' })
}

export function logoutAllApi() {
  return request<void>({ url: '/auth/logout-all', method: 'POST' })
}

export function myLoginLogs(params: { page?: number; pageSize?: number } = {}) {
  return request<PageResult<LoginLogVO>>({ url: '/auth/login-logs', params })
}
