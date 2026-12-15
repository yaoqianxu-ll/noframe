import { request, type PageResult } from './http'

export interface UserVO {
  id: number
  username?: string
  email: string
  nickname: string
  avatar: string
  pendingAvatar?: string
  avatarReviewStatus?: number
  bio: string
  status: number
  roles: string[]
  passwordSet?: boolean
  lastLoginTime?: string
  createTime?: string
}

export interface LoginVO {
  token: string
  tokenName: string
  user: UserVO
  require2fa?: boolean
  challengeToken?: string
  challengeExpiresIn?: number
}

export interface OAuthProviderVO {
  provider: 'GITHUB' | 'GITEE' | 'GOOGLE' | 'QQ'
  name: string
}

export interface OAuthAuthorizeVO {
  provider: string
  authorizeUrl: string
}

export interface OAuthExchangeVO {
  session: LoginVO
  redirect: string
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

export interface LoginDeviceVO {
  id: number
  deviceType: string
  osName: string
  osVersion: string
  browserName: string
  ip: string
  loginType: string
  loginTime: string
  logoutTime?: string
  expiresInSeconds: number
  current: boolean
  online: boolean
}

export function getMyDevices() {
  return request<LoginDeviceVO[]>({ url: '/auth/devices' })
}

export function sendEmailCode(email: string, scene: 'REGISTER' | 'LOGIN' | 'RESET' | 'CHANGE' | 'USERNAME' | 'PASSWORD') {
  return request<void>({ url: '/auth/email/send-code', method: 'POST', data: { email, scene } })
}

export function register(data: { email: string; username: string; code: string; password: string; nickname?: string }) {
  return request<LoginVO>({ url: '/auth/register', method: 'POST', data })
}

export function loginByPassword(data: { account: string; password: string }) {
  return request<LoginVO>({ url: '/auth/login/password', method: 'POST', data })
}

export function loginByCode(data: { email: string; code: string }) {
  return request<LoginVO>({ url: '/auth/login/code', method: 'POST', data })
}

export function getOAuthProviders() {
  return request<OAuthProviderVO[]>({ url: '/auth/oauth/providers' })
}

export function getOAuthAuthorizeUrl(provider: string, redirect?: string) {
  return request<OAuthAuthorizeVO>({
    url: `/auth/oauth/${provider.toLowerCase()}/authorize`,
    params: { redirect },
  })
}

export function exchangeOAuthCode(code: string) {
  return request<OAuthExchangeVO>({
    url: '/auth/oauth/exchange',
    method: 'POST',
    data: { code },
  })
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

export function changeUsername(data: { username: string; code: string }) {
  return request<UserVO>({ url: '/auth/username/change', method: 'POST', data })
}

export function changePassword(data: { oldPassword: string; newPassword: string }) {
  return request<void>({ url: '/auth/password/change', method: 'POST', data })
}

export function setPassword(data: { code: string; newPassword: string }) {
  return request<UserVO>({ url: '/auth/password/set', method: 'POST', data })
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
