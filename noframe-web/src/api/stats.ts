import { request } from './http'

export interface StatsTotals {
  articles: number
  notes: number
  projects: number
  labs: number
  words: number
  views: number
}

export interface StatsDay {
  date: string
  count: number
  words: number
}

export interface StatsMonth {
  month: string
  count: number
  words: number
}

export interface StatsNameCount {
  name: string
  count: number
}

export interface StatsContentBrief {
  type: 'ARTICLE' | 'NOTE' | 'PROJECT' | 'LAB'
  id: number
  title: string
  slug: string
  date?: string
  words: number
  views: number
}

export interface StatsReading {
  readCount: number
  averageSeconds: number
  completionRate: number
}

export interface StatsStreak {
  current: number
  longest: number
}

export interface PublicStatsVO {
  year?: number | null
  totals: StatsTotals
  days: StatsDay[]
  months: StatsMonth[]
  tags: StatsNameCount[]
  categories: StatsNameCount[]
  topArticles: StatsContentBrief[]
  reading?: StatsReading | null
  streak: StatsStreak
  years: number[]
  firstContent?: StatsContentBrief | null
  lastContent?: StatsContentBrief | null
  generatedAt: string
}

export function getStatsOverview() {
  return request<PublicStatsVO>({ url: '/stats' })
}

export function getAnnualStats(year: number) {
  return request<PublicStatsVO>({ url: `/stats/annual/${year}` })
}
