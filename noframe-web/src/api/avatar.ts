import axios from 'axios'
import { request } from './http'
import type { UserVO } from './auth'
import { useSiteStore } from '@/stores/site'
import { compressImageToWebp, optionsFromConfig } from '@/utils/imageCompress'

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
  let target = file
  try {
    const site = useSiteStore()
    if (!site.loaded) await site.ensureLoaded().catch(() => undefined)
    target = await compressImageToWebp(file, optionsFromConfig(site.config.content))
  } catch {
    target = file
  }
  const policy = await request<AvatarUploadPolicy>({
    url: '/users/me/avatar/upload-policy',
    method: 'POST',
    data: {
      fileName: target.name,
      fileType: target.type || 'image/jpeg',
      fileSize: target.size,
    },
  })

  const form = new FormData()
  if (policy.provider === 'oss') {
    Object.entries(policy.fields).forEach(([key, value]) => form.append(key, value))
    form.append('file', target)
    try {
      await axios.post(policy.uploadUrl, form)
    } catch {
      await fetch(policy.uploadUrl, { method: 'POST', body: form, mode: 'no-cors' })
    }
  } else {
    form.append('ticket', policy.ticket)
    form.append('file', target)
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
