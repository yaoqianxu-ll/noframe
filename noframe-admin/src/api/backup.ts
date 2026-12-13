import client, { request } from './http'

export interface BackupVO {
  name: string
  size: number
  createTime: string
  type: 'manual' | 'snapshot' | 'auto' | string
}

export interface BackupDrillVO {
  id: number
  backupName: string
  status: 'SUCCESS' | 'FAILED'
  message: string
  tableCount: number
  totalRows: number
  durationMs: number
  createTime: string
}

export interface BackupOverviewVO {
  items: BackupVO[]
  retentionDays: number
  directory: string
  toolAvailable: boolean
  lastDrill: BackupDrillVO | null
  recentDrills: BackupDrillVO[]
}

export interface RestoreResultVO {
  snapshot: string
}

export interface ExportDatasetVO {
  key: string
  label: string
  description: string
}

export interface ScheduledTaskVO {
  id: number
  name: string
  taskType: string
  dailyTime: string
  cronExpression: string
  retentionDays: number
  status: number
  lastRunTime: string | null
  lastStatus: 'SUCCESS' | 'FAILED' | null
  lastMessage: string | null
  nextRunTime: string | null
  createTime: string
}

export interface ScheduledTaskPayload {
  name: string
  dailyTime: string
  retentionDays: number
  status: number
}

export function getBackupOverview() {
  return request<BackupOverviewVO>({ url: '/admin/backups' })
}

export function createBackup() {
  return request<BackupVO>({ url: '/admin/backups', method: 'POST', timeout: 300000 })
}

export function deleteBackup(name: string) {
  return request<void>({ url: `/admin/backups/${encodeURIComponent(name)}`, method: 'DELETE' })
}

export function restoreBackup(name: string) {
  return request<RestoreResultVO>({
    url: `/admin/backups/${encodeURIComponent(name)}/restore`,
    method: 'POST',
    data: { confirm: name },
    timeout: 600000,
  })
}

export function drillBackup(name: string) {
  return request<BackupDrillVO>({
    url: `/admin/backups/${encodeURIComponent(name)}/drill`,
    method: 'POST',
    timeout: 600000,
  })
}

export function drillLatestBackup() {
  return request<BackupDrillVO>({
    url: '/admin/backups/drill-latest',
    method: 'POST',
    timeout: 600000,
  })
}

export function listExportDatasets() {
  return request<ExportDatasetVO[]>({ url: '/admin/exports' })
}

export function listScheduledTasks() {
  return request<ScheduledTaskVO[]>({ url: '/admin/scheduled-tasks' })
}

export function createScheduledTask(data: ScheduledTaskPayload) {
  return request<ScheduledTaskVO>({ url: '/admin/scheduled-tasks', method: 'POST', data })
}

export function updateScheduledTask(id: number, data: ScheduledTaskPayload) {
  return request<ScheduledTaskVO>({ url: `/admin/scheduled-tasks/${id}`, method: 'PUT', data })
}

export function updateScheduledTaskStatus(id: number, status: number) {
  return request<void>({ url: `/admin/scheduled-tasks/${id}/status`, method: 'PATCH', data: { status } })
}

export function deleteScheduledTask(id: number) {
  return request<void>({ url: `/admin/scheduled-tasks/${id}`, method: 'DELETE' })
}

export function runScheduledTaskNow(id: number) {
  return request<ScheduledTaskVO>({ url: `/admin/scheduled-tasks/${id}/run`, method: 'POST', timeout: 300000 })
}

function parseFilename(disposition: string, fallback: string) {
  const utf8 = disposition.match(/filename\*=UTF-8''([^;]+)/i)
  if (utf8) {
    try {
      return decodeURIComponent(utf8[1].trim())
    } catch {
      return fallback
    }
  }
  const plain = disposition.match(/filename="?([^";]+)"?/i)
  return plain ? plain[1].trim() : fallback
}

async function errorMessage(error: unknown) {
  const data = (error as { response?: { data?: unknown } })?.response?.data
  if (data instanceof Blob) {
    try {
      const parsed = JSON.parse(await data.text())
      if (parsed?.message) return String(parsed.message)
    } catch {
      // 非 JSON 错误体，继续使用兜底文案
    }
  } else if (data && typeof data === 'object' && 'message' in data) {
    return String((data as { message?: string }).message)
  }
  return (error as Error)?.message || '下载失败'
}

async function download(path: string, fallbackName: string, params?: Record<string, unknown>) {
  try {
    const response = await client.get(path, { params, responseType: 'blob', timeout: 120000 })
    const filename = parseFilename(String(response.headers['content-disposition'] || ''), fallbackName)
    const url = URL.createObjectURL(response.data as Blob)
    const link = document.createElement('a')
    link.href = url
    link.download = filename
    document.body.appendChild(link)
    link.click()
    link.remove()
    URL.revokeObjectURL(url)
  } catch (error) {
    throw new Error(await errorMessage(error))
  }
}

export function downloadBackup(name: string) {
  return download(`/admin/backups/${encodeURIComponent(name)}/download`, name)
}

export function downloadExport(dataset: string, format: 'csv' | 'json') {
  return download(`/admin/exports/${encodeURIComponent(dataset)}`, `noframe-${dataset}.${format}`, { format })
}
