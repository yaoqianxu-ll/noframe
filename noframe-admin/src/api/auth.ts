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
  totpEnabled?: boolean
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

export interface TwoFactorStatusVO {
  enabled: boolean
  recoveryCodesRemaining: number
}

export interface TwoFactorSetupVO {
  secret: string
  otpauthUri: string
  issuer: string
  account: string
}

export interface TwoFactorEnableVO {
  recoveryCodes: string[]
}

export interface TwoFactorRecoverySendVO {
  maskedEmail: string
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

export function adminLogin2fa(data: { challengeToken: string; code: string }) {
  return request<LoginVO>({ url: '/auth/admin/login/2fa', method: 'POST', data })
}

export function getTwoFactorStatus() {
  return request<TwoFactorStatusVO>({ url: '/admin/2fa/status' })
}

export function setupTwoFactor() {
  return request<TwoFactorSetupVO>({ url: '/admin/2fa/setup', method: 'POST' })
}

export function enableTwoFactor(code: string) {
  return request<TwoFactorEnableVO>({ url: '/admin/2fa/enable', method: 'POST', data: { code } })
}

export function disableTwoFactor(data: { password: string; code: string }) {
  return request<void>({ url: '/admin/2fa/disable', method: 'POST', data })
}

export function regenerateRecoveryCodes(data: { password: string; code: string }) {
  return request<TwoFactorEnableVO>({ url: '/admin/2fa/recovery-codes', method: 'POST', data })
}

export function sendTwoFactorRecoveryCode(challengeToken: string) {
  return request<TwoFactorRecoverySendVO>({
    url: '/auth/admin/2fa/recover/send-code',
    method: 'POST',
    data: { challengeToken },
  })
}

export function recoverTwoFactor(data: { challengeToken: string; code: string }) {
  return request<LoginVO>({ url: '/auth/admin/2fa/recover', method: 'POST', data })
}

export function getMe() {
  return request<UserVO>({ url: '/auth/me' })
}

export function updateProfile(data: { nickname?: string; bio?: string }) {
  return request<UserVO>({ url: '/auth/profile', method: 'PUT', data })
}

export function sendEmailCode(email: string, scene: 'CHANGE') {
  return request<void>({ url: '/auth/email/send-code', method: 'POST', data: { email, scene } })
}

export function changeEmail(data: { newEmail: string; code: string }) {
  return request<UserVO>({ url: '/auth/email/change', method: 'POST', data })
}

export function changePassword(data: { oldPassword: string; newPassword: string }) {
  return request<void>({ url: '/auth/password/change', method: 'POST', data })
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
