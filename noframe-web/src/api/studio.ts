import axios from 'axios'
import { request } from './http'
import type { ArticleVO, CategoryVO, TagVO } from './content'
import { useSiteStore } from '@/stores/site'
import { compressImageToWebp, optionsFromConfig } from '@/utils/imageCompress'

export interface StudioArticleVO extends ArticleVO {
  reviewStatus: number
  reviewRemark: string
  collaboratorCount: number
  myRole?: 'OWNER' | 'EDITOR'
  authorUsername?: string
}

export interface ArticleCollaboratorVO {
  userId: number
  nickname: string
  username: string
  avatar: string
  role: 'OWNER' | 'EDITOR'
  createTime: string
}

export interface ArticleInviteVO {
  code: string
  expiresTime: string
  maxUses: number
  usedCount: number
}

export interface StudioArticlePayload {
  title: string
  subtitle?: string
  slug?: string
  cover?: string
  summary?: string
  content?: string
  categoryId?: number | null
  tagIds?: number[]
  status?: number
  isTop?: number
  isRecommend?: number
  seoTitle?: string
  seoDescription?: string
  seoKeywords?: string
  scheduledPublishTime?: string | null
}

export interface ArticleVersionVO {
  id: number
  articleId: number
  versionNo: number
  title: string
  subtitle: string
  slug: string
  cover: string
  summary: string
  content?: string | null
  categoryId?: number | null
  tagIds: number[]
  isTop: number
  isRecommend: number
  seoTitle: string
  seoDescription: string
  seoKeywords: string
  status: number
  reviewStatus: number
  editorId?: number | null
  editorName?: string
  changeSummary: string
  createTime: string
}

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

export function pageStudioArticles(params: {
  page?: number
  pageSize?: number
  status?: number | null
  reviewStatus?: number | null
  keyword?: string
}) {
  return request<import('./http').PageResult<StudioArticleVO>>({
    url: '/studio/articles',
    params,
  })
}

export function getStudioStats() {
  return request<{ total: number; pending: number; published: number; collab: number }>({
    url: '/studio/articles/stats',
  })
}

export function getStudioArticle(id: number) {
  return request<StudioArticleVO>({ url: `/studio/articles/${id}` })
}

export function createStudioArticle(data: StudioArticlePayload) {
  return request<StudioArticleVO>({ url: '/studio/articles', method: 'POST', data })
}

export function updateStudioArticle(id: number, data: StudioArticlePayload) {
  return request<StudioArticleVO>({ url: `/studio/articles/${id}`, method: 'PUT', data })
}

export function deleteStudioArticle(id: number) {
  return request<void>({ url: `/studio/articles/${id}`, method: 'DELETE' })
}

export function generateArticleInvite(id: number) {
  return request<ArticleInviteVO>({ url: `/studio/articles/${id}/invite-code`, method: 'POST' })
}

export function getArticleInvite(id: number) {
  return request<ArticleInviteVO | null>({ url: `/studio/articles/${id}/invite-code` })
}

export function joinArticleCollaboration(code: string) {
  return request<StudioArticleVO>({ url: '/studio/articles/join', method: 'POST', data: { code } })
}

export function listArticleCollaborators(id: number) {
  return request<ArticleCollaboratorVO[]>({ url: `/studio/articles/${id}/collaborators` })
}

export function removeArticleCollaborator(id: number, userId: number) {
  return request<void>({ url: `/studio/articles/${id}/collaborators/${userId}`, method: 'DELETE' })
}

export function listStudioArticleVersions(id: number) {
  return request<ArticleVersionVO[]>({ url: `/studio/articles/${id}/versions` })
}

export function getStudioArticleVersion(id: number, versionId: number) {
  return request<ArticleVersionVO>({ url: `/studio/articles/${id}/versions/${versionId}` })
}

export function rollbackStudioArticleVersion(id: number, versionId: number) {
  return request<StudioArticleVO>({ url: `/studio/articles/${id}/versions/${versionId}/rollback`, method: 'POST' })
}

export function listStudioCategories() {
  return request<CategoryVO[]>({ url: '/categories', params: { type: 'ARTICLE' } })
}

export function listStudioTags() {
  return request<TagVO[]>({ url: '/tags' })
}

export function createUploadPolicy(data: {
  fileName: string
  fileType: string
  fileSize: number
  category: string
  business?: string
}) {
  return request<UploadPolicyVO>({ url: '/files/upload-policy', method: 'POST', data })
}

export function completeUpload(ticket: string) {
  return request<FileVO>({ url: '/files/complete', method: 'POST', data: { ticket } })
}

export async function uploadFile(file: File, category = 'article', business = ''): Promise<FileVO> {
  let target = file
  try {
    const site = useSiteStore()
    if (!site.loaded) await site.ensureLoaded().catch(() => undefined)
    target = await compressImageToWebp(file, optionsFromConfig(site.config.content))
  } catch {
    target = file
  }
  const policy = await createUploadPolicy({
    fileName: target.name,
    fileType: target.type || 'application/octet-stream',
    fileSize: target.size,
    category,
    business,
  })
  const form = new FormData()
  if (policy.provider === 'oss') {
    Object.entries(policy.fields).forEach(([key, value]) => form.append(key, value))
    form.append('file', target)
  } else {
    form.append('ticket', policy.ticket)
    form.append('file', target)
  }
  if (policy.provider === 'local') {
    const token = localStorage.getItem('noframe_token')
    await axios.post(policy.uploadUrl, form, {
      headers: token ? { Authorization: `Bearer ${token}` } : undefined,
    })
  } else {
    try {
      await axios.post(policy.uploadUrl, form)
    } catch {
      // OSS 已配置 CORS 时走上面的 axios；若浏览器因 CORS/网络层拦截，
      // 用 no-cors 重试把文件真正送到 OSS，再通过 complete 由后端确认。
      await fetch(policy.uploadUrl, { method: 'POST', body: form, mode: 'no-cors' })
    }
  }
  return completeUpload(policy.ticket)
}

export type { ArticleVO, CategoryVO, TagVO }
