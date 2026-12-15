import { request, type PageResult } from './http'

export interface VisitTrendVO {
  day: string
  count: number
}

export interface DashboardVO {
  articleCount: number
  publishedArticleCount: number
  userCount: number
  commentCount: number
  pendingCommentCount: number
  projectCount: number
  labCount: number
  noteCount: number
  fileCount: number
  totalVisits: number
  todayVisits: number
  readingCount: number
  averageReadSeconds: number
  completionRate: number
  visitTrend: VisitTrendVO[]
  articleRanking: { id: number; title: string; viewCount: number }[]
  contentDistribution: { name: string; value: number }[]
  recentUsers: { id: number; nickname: string; email: string; createTime: string }[]
  recentComments: { id: number; articleTitle: string; nickname: string; content: string; status: number; createTime: string }[]
  recentOperations: { id: number; username: string; operation: string; createTime: string }[]
}

export interface OperationLogVO {
  id: number
  userId: number
  username: string
  operation: string
  method: string
  path: string
  ip: string
  params: string
  createTime: string
}

export function getDashboard() {
  return request<DashboardVO>({ url: '/admin/statistics/overview' })
}

export function pageOperationLogs(params: {
  page?: number
  pageSize?: number
  keyword?: string
  username?: string
}) {
  return request<PageResult<OperationLogVO>>({ url: '/admin/operation-logs', params })
}
