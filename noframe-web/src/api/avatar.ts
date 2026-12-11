import axios from 'axios'
import { request } from './http'
import type { UserVO } from './auth'

export interface AvatarUploadPolicy {
  provider: 'oss' | 'local'
  uploadUrl: string
  method: string
  fields: Record<string, string>
  objectKey: string
  publicUrl: string
  ticket: string
  expiresAt: number
}

export async function uploadAvatar(file: File): Promise<UserVO> {
  const policy = await request<AvatarUploadPolicy>({
    url: '/users/me/avatar/upload-policy',
    method: 'POST',
    data: {
      fileName: file.name,
      fileType: file.type || 'image/jpeg',
      fileSize: file.size,
    },
  })

  const form = new FormData()
  if (policy.provider === 'oss') {
    Object.entries(policy.fields).forEach(([key, value]) => form.append(key, value))
    form.append('file', file)
    try {
      await axios.post(policy.uploadUrl, form)
    } catch {
      await fetch(policy.uploadUrl, { method: 'POST', body: form, mode: 'no-cors' })
    }
  } else {
    form.append('ticket', policy.ticket)
    form.append('file', file)
    const token = localStorage.getItem('noframe_token')
    await axios.post(policy.uploadUrl, form, {
      headers: token ? { Authorization: `Bearer ${token}` } : undefined,
    })
  }

  return request<UserVO>({
    url: '/users/me/avatar/complete',
    method: 'POST',
    data: { ticket: policy.ticket },
  })
}
