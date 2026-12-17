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
  /** 所属专栏 ID */
  seriesId?: number | null
  /** 专栏内排序（升序） */
  seriesSort?: number
  seriesTitle?: string | null
  seriesSlug?: string | null
  tags: TagVO[]
  authorId?: number
  authorNickname?: string
  authorAvatar?: string
  authorUsername?: string
  location?: string
  collaboratorCount?: number
  status: number
  isTop: number
  isRecommend: number
  viewCount: number
  likeCount: number
  favoriteCount: number
  commentCount: number
  readCount?: number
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

export interface ArticleCollaboratorVO {
  userId: number
  username: string
  nickname: string
  avatar: string
  role: 'OWNER' | 'EDITOR'
  createTime?: string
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

export interface LabDemoVO {
  id: number
  slug: string
  title: string
  summary: string
  runtime: LabRuntime
  demo: LabDemoConfig | null
  updateTime?: string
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

export interface NoteLinkVO {
  rawTarget: string
  heading: string
  alias: string
  context: string
  targetId?: number | null
  targetSlug?: string | null
  targetTitle?: string | null
  resolved: boolean
  accessible: boolean
}

export interface NoteBacklinkVO {
  sourceId: number
  sourceSlug: string
  sourceTitle: string
  sourceSummary: string
  alias: string
  heading: string
  context: string
  publishTime?: string
}

export interface NoteLinksVO {
  outgoing: NoteLinkVO[]
  backlinks: NoteBacklinkVO[]
  unresolved: NoteLinkVO[]
}

export interface NoteGraphNode {
  id: number
  slug: string
  title: string
  summary: string
  categoryId?: number | null
  categoryName?: string | null
  tags: TagVO[]
  degree: number
  viewCount: number
  publishTime?: string
}

export interface NoteGraphEdge {
  source: number
  target: number
  weight: number
}

export interface NoteGraphVO {
  nodes: NoteGraphNode[]
  edges: NoteGraphEdge[]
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
  wikiLinks?: NoteLinkVO[]
}

export function pageArticles(params: {
  page?: number
  pageSize?: number
  categoryId?: number
  tagId?: number
  keyword?: string
  recommend?: boolean
}) {
  return request<PageResult<ArticleVO>>({ url: '/articles', params })
}

export function searchArticles(keyword: string, page = 1, pageSize = 10) {
  return request<PageResult<ArticleVO>>({ url: '/articles/search', params: { keyword, page, pageSize } })
}

export type SearchContentType = 'ALL' | 'ARTICLE' | 'NOTE' | 'PROJECT'

export interface SearchResultVO {
  type: 'ARTICLE' | 'NOTE' | 'PROJECT'
  id: number
  title: string
  summary: string
  slug: string
  cover: string
  categoryName: string
  tags: string[]
  authorName: string
  publishTime?: string
  viewCount: number
  highlightTitle?: string
  highlightSummary?: string
  highlightContent?: string
}

export function searchSite(
  keyword: string,
  type: SearchContentType = 'ALL',
  page = 1,
  pageSize = 10,
) {
  return request<PageResult<SearchResultVO>>({
    url: '/search',
    params: { keyword, type: type === 'ALL' ? undefined : type, page, pageSize },
  })
}

export function getArticleBySlug(slug: string) {
  return request<ArticleVO>({ url: `/articles/slug/${slug}` })
}

export function getArticleCollaborators(id: number) {
  return request<ArticleCollaboratorVO[]>({ url: `/articles/${id}/collaborators` })
}

export function getRelatedArticles(id: number, limit = 4) {
  return request<ArticleVO[]>({ url: `/articles/${id}/related`, params: { limit } })
}

export interface AdjacentArticlesVO {
  /** 上一篇（更早发布） */
  prev: ArticleVO | null
  /** 下一篇（更晚发布） */
  next: ArticleVO | null
}

export function getAdjacentArticles(id: number) {
  return request<AdjacentArticlesVO>({ url: `/articles/${id}/adjacent` })
}

export function getHotArticles(limit = 10) {
  return request<ArticleVO[]>({ url: '/articles/hot', params: { limit } })
}

export function reportArticleReading(
  id: number,
  data: { sessionId: string; durationSeconds: number; progress: number },
) {
  return request<void>({ url: `/articles/${id}/reading`, method: 'POST', data })
}

export function listCategories(type?: string) {
  return request<CategoryVO[]>({ url: '/categories', params: { type } })
}

export function listTags() {
  return request<TagVO[]>({ url: '/tags' })
}

export function pageProjects(params: { page?: number; pageSize?: number; featured?: boolean } = {}) {
  return request<PageResult<ProjectVO>>({ url: '/projects', params })
}

export function getFeaturedProjects() {
  return request<ProjectVO[]>({ url: '/projects/featured' })
}

export function getProjectBySlug(slug: string) {
  return request<ProjectVO>({ url: `/projects/slug/${slug}` })
}

export function pageLabs(params: { page?: number; pageSize?: number; category?: string } = {}) {
  return request<PageResult<LabVO>>({ url: '/labs', params })
}

export function getLabBySlug(slug: string) {
  return request<LabVO>({ url: `/labs/slug/${slug}` })
}

export function getLabDemo(slug: string) {
  return request<LabDemoVO>({ url: `/labs/slug/${slug}/demo` })
}

export function pageNotes(params: { page?: number; pageSize?: number; categoryId?: number; keyword?: string } = {}) {
  return request<PageResult<NoteVO>>({ url: '/notes', params })
}

export function getNoteBySlug(slug: string) {
  return request<NoteVO>({ url: `/notes/slug/${slug}` })
}

export function getNoteLinks(slug: string) {
  return request<NoteLinksVO>({ url: `/notes/slug/${slug}/links` })
}

export function getNoteGraph(params: { categoryId?: number; tagId?: number } = {}) {
  return request<NoteGraphVO>({ url: '/notes/graph', params })
}
