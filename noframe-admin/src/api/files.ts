import axios from 'axios'
import { request, type PageResult } from './http'

export interface UploadPolicyVO {
  provider: 'oss' | 'local'
  uploadUrl: string
  method: string
  fields: Record<string, string>
  objectKey: string
  publicUrl: string
  ticket: string
  expiresAt: number
}

export interface FileVO {
  id: number
  fileName: string
  fileType: string
  fileSize: number
  objectKey: string
  url: string
  category: string
  uploadUserId?: number
  business: string
  createTime: string
}

export function createUploadPolicy(data: {
  fileName: string
  fileType: string
  fileSize: number
  category: string
  business?: string
}) {
  return request<UploadPolicyVO>({ url: '/admin/files/upload-policy', method: 'POST', data })
}

export function completeUpload(ticket: string) {
  return request<FileVO>({ url: '/admin/files/complete', method: 'POST', data: { ticket } })
}

export function pageFiles(params: {
  page?: number
  pageSize?: number
  category?: string
  business?: string
  keyword?: string
}) {
  return request<PageResult<FileVO>>({ url: '/admin/files', params })
}

export function deleteFile(id: number) {
  return request<void>({ url: `/admin/files/${id}`, method: 'DELETE' })
}

/**
 * 完整上传流程：申请凭证 -> 直传（OSS 或本地）-> 保存文件记录。
 */
export async function uploadFile(file: File, category = 'attachments', business = ''): Promise<FileVO> {
  const policy = await createUploadPolicy({
    fileName: file.name,
    fileType: file.type || 'application/octet-stream',
    fileSize: file.size,
    category,
    business,
  })
  const form = new FormData()
  if (policy.provider === 'oss') {
    Object.entries(policy.fields).forEach(([key, value]) => form.append(key, value))
    form.append('file', file)
  } else {
    form.append('ticket', policy.ticket)
    form.append('file', file)
  }
  await axios.post(policy.uploadUrl, form)
  return completeUpload(policy.ticket)
}
