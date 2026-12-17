import { request, type PageResult } from './http'

export interface TagVO {
  id: number
  name: string
  slug: string
}

export interface CategoryVO {
  id: number
  name: string
  slug: string
  description: string
  type: 'ARTICLE' | 'NOTE'
  sort: number
  status: number
}

export interface ArticleVO {
  id: number
  title: string
  subtitle: string
  slug: string
  cover: string
  summary: string
  content?: string
  categoryId?: number
  categoryName?: string
  categorySlug?: string
  tags: TagVO[]
  authorId?: number
  authorNickname?: string
  status: number
  reviewStatus?: number
  reviewRemark?: string
  collaboratorCount?: number
  myRole?: 'OWNER' | 'EDITOR'
  isTop: number
  isRecommend: number
  viewCount: number
  likeCount: number
  favoriteCount: number
  commentCount: number
  readCount?: number
  totalReadSeconds?: number
  completeReadCount?: number
  avgReadSeconds?: number
  completionRate?: number
  seoTitle: string
  seoDescription: string
  seoKeywords: string
  publishTime?: string
  scheduledPublishTime?: string | null
  createTime: string
  updateTime: string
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

export interface ProjectVO {
  id: number
  title: string
  slug: string
  summary: string
  cover: string
  content?: string
  techStack: string[]
  tags: TagVO[]
  githubUrl: string
  demoUrl: string
  status: number
  isFeatured: number
  sort: number
  viewCount: number
  createTime: string
  updateTime: string
}

export type LabRuntime = 'EXTERNAL' | 'HTML' | 'WASM'

export interface LabDemoParam {
  key: string
  label: string
  type: 'range' | 'number' | 'text' | 'select' | 'checkbox' | 'color'
  defaultValue?: unknown
  min?: number | null
  max?: number | null
  step?: number | null
  options?: string[] | null
}

export interface LabDemoConfig {
  execution?: 'worker' | 'main'
  html?: string
  css?: string
  js?: string
  wasmUrl?: string
  dependencies?: string[]
  params?: LabDemoParam[]
  height?: number
  timeoutMs?: number
}

export interface LabVO {
  id: number
  title: string
  slug: string
  summary: string
  cover: string
  content?: string
  category: string
  techStack: string[]
  demoUrl: string
  runtime: LabRuntime
  demo?: LabDemoConfig | null
  status: number
  sort: number
  viewCount: number
  createTime: string
  updateTime: string
}

export interface NoteVO {
  id: number
  title: string
  slug: string
  summary: string
  content?: string
  categoryId?: number
  categoryName?: string
  categorySlug?: string
  tags: TagVO[]
  status: number
  viewCount: number
  seoTitle: string
  seoDescription: string
  seoKeywords: string
  publishTime?: string
  createTime: string
  updateTime: string
}

/* ---------------- 分类 ---------------- */
export function listCategories(type?: string) {
  return request<CategoryVO[]>({ url: '/admin/categories', params: { type } })
}
export function createCategory(data: Partial<CategoryVO>) {
  return request<CategoryVO>({ url: '/admin/categories', method: 'POST', data })
}
export function updateCategory(id: number, data: Partial<CategoryVO>) {
  return request<CategoryVO>({ url: `/admin/categories/${id}`, method: 'PUT', data })
}
export function deleteCategory(id: number) {
  return request<void>({ url: `/admin/categories/${id}`, method: 'DELETE' })
}

/* ---------------- 标签 ---------------- */
export function listTags() {
  return request<TagVO[]>({ url: '/admin/tags' })
}
export function createTag(data: { name: string; slug?: string }) {
  return request<TagVO>({ url: '/admin/tags', method: 'POST', data })
}
export function updateTag(id: number, data: { name: string; slug?: string }) {
  return request<TagVO>({ url: `/admin/tags/${id}`, method: 'PUT', data })
}
export function deleteTag(id: number) {
  return request<void>({ url: `/admin/tags/${id}`, method: 'DELETE' })
}

/* ---------------- 文章 ---------------- */
export interface ArticlePayload {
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

export function pageArticles(params: {
  page?: number
  pageSize?: number
  status?: number | null
  categoryId?: number | null
  keyword?: string
}) {
  return request<PageResult<ArticleVO>>({ url: '/admin/articles', params })
}
export function getArticle(id: number) {
  return request<ArticleVO>({ url: `/admin/articles/${id}` })
}
export function createArticle(data: ArticlePayload) {
  return request<ArticleVO>({ url: '/admin/articles', method: 'POST', data })
}
export function updateArticle(id: number, data: ArticlePayload) {
  return request<ArticleVO>({ url: `/admin/articles/${id}`, method: 'PUT', data })
}
export function deleteArticle(id: number) {
  return request<void>({ url: `/admin/articles/${id}`, method: 'DELETE' })
}
export function updateArticleStatus(id: number, status: number, scheduledPublishTime?: string | null) {
  return request<void>({ url: `/admin/articles/${id}/status`, method: 'PATCH', data: { status, scheduledPublishTime } })
}

export function listArticleVersions(id: number) {
  return request<ArticleVersionVO[]>({ url: `/admin/articles/${id}/versions` })
}

export function getArticleVersion(id: number, versionId: number) {
  return request<ArticleVersionVO>({ url: `/admin/articles/${id}/versions/${versionId}` })
}

export function rollbackArticleVersion(id: number, versionId: number) {
  return request<ArticleVO>({ url: `/admin/articles/${id}/versions/${versionId}/rollback`, method: 'POST' })
}

/* ---------------- 作品 ---------------- */
export interface ProjectPayload {
  title: string
  slug?: string
  summary?: string
  cover?: string
  content?: string
  techStack?: string[]
  githubUrl?: string
  demoUrl?: string
  status?: number
  isFeatured?: number
  sort?: number
  tagIds?: number[]
}

export function pageProjects(params: { page?: number; pageSize?: number; status?: number | null; keyword?: string }) {
  return request<PageResult<ProjectVO>>({ url: '/admin/projects', params })
}
export function getProject(id: number) {
  return request<ProjectVO>({ url: `/admin/projects/${id}` })
}
export function createProject(data: ProjectPayload) {
  return request<ProjectVO>({ url: '/admin/projects', method: 'POST', data })
}
export function updateProject(id: number, data: ProjectPayload) {
  return request<ProjectVO>({ url: `/admin/projects/${id}`, method: 'PUT', data })
}
export function deleteProject(id: number) {
  return request<void>({ url: `/admin/projects/${id}`, method: 'DELETE' })
}
export function updateProjectStatus(id: number, status: number) {
  return request<void>({ url: `/admin/projects/${id}/status`, method: 'PATCH', data: { status } })
}

/* ---------------- 实验室 ---------------- */
export interface LabPayload {
  title: string
  slug?: string
  summary?: string
  cover?: string
  content?: string
  category?: string
  techStack?: string[]
  demoUrl?: string
  runtime?: LabRuntime
  demo?: LabDemoConfig | null
  status?: number
  sort?: number
}

export function pageLabs(params: { page?: number; pageSize?: number; status?: number | null; keyword?: string }) {
  return request<PageResult<LabVO>>({ url: '/admin/labs', params })
}
export function getLab(id: number) {
  return request<LabVO>({ url: `/admin/labs/${id}` })
}
export function createLab(data: LabPayload) {
  return request<LabVO>({ url: '/admin/labs', method: 'POST', data })
}
export function updateLab(id: number, data: LabPayload) {
  return request<LabVO>({ url: `/admin/labs/${id}`, method: 'PUT', data })
}
export function deleteLab(id: number) {
  return request<void>({ url: `/admin/labs/${id}`, method: 'DELETE' })
}
export function updateLabStatus(id: number, status: number) {
  return request<void>({ url: `/admin/labs/${id}/status`, method: 'PATCH', data: { status } })
}

/* ---------------- 笔记 ---------------- */
export interface NotePayload {
  title: string
  slug?: string
  summary?: string
  content?: string
  categoryId?: number | null
  tagIds?: number[]
  status?: number
  seoTitle?: string
  seoDescription?: string
  seoKeywords?: string
}

export function pageNotes(params: {
  page?: number
  pageSize?: number
  status?: number | null
  categoryId?: number | null
  keyword?: string
}) {
  return request<PageResult<NoteVO>>({ url: '/admin/notes', params })
}
export function getNote(id: number) {
  return request<NoteVO>({ url: `/admin/notes/${id}` })
}
export function createNote(data: NotePayload) {
  return request<NoteVO>({ url: '/admin/notes', method: 'POST', data })
}
export function updateNote(id: number, data: NotePayload) {
  return request<NoteVO>({ url: `/admin/notes/${id}`, method: 'PUT', data })
}
export function deleteNote(id: number) {
  return request<void>({ url: `/admin/notes/${id}`, method: 'DELETE' })
}
export function updateNoteStatus(id: number, status: number) {
  return request<void>({ url: `/admin/notes/${id}/status`, method: 'PATCH', data: { status } })
}
export function rebuildNoteLinks() {
  return request<number>({ url: '/admin/notes/links/rebuild', method: 'POST' })
}
