import { nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { getPresenceSummary, heartbeatPresence, type PresenceSummaryVO } from '@/api/presence'
import { useSiteStore } from '@/stores/site'

const VISITOR_KEY = 'noframe_visitor_id'
const HEARTBEAT_INTERVAL = 40_000
const SUMMARY_INTERVAL = 30_000
const MAX_PATH = 200

function genVisitorId(): string {
  try {
    if (typeof crypto !== 'undefined' && typeof crypto.randomUUID === 'function') {
      return crypto.randomUUID()
    }
  } catch {
    /* 忽略，走降级方案 */
  }
  return `${Date.now().toString(36)}-${Math.random().toString(36).slice(2, 12)}`
}

function getVisitorId(): string {
  try {
    const existing = localStorage.getItem(VISITOR_KEY)
    if (existing) return existing
    const id = genVisitorId()
    localStorage.setItem(VISITOR_KEY, id)
    return id
  } catch {
    // localStorage 不可用时退化为内存态
    return genVisitorId()
  }
}

/**
 * 此刻在线：心跳上报当前访客所在页面，并周期性拉取在线摘要。
 */
export function usePresence() {
  const route = useRoute()
  const site = useSiteStore()
  const summary = ref<PresenceSummaryVO | null>(null)

  const visitorId = getVisitorId()
  let heartbeatTimer: ReturnType<typeof setInterval> | undefined
  let summaryTimer: ReturnType<typeof setInterval> | undefined

  /** 去掉 document.title 末尾的「 · 站点名」等后缀，得到干净的页面标题 */
  function cleanTitle(raw: string): string {
    let title = (raw || '').trim()
    const siteName = (site.siteName || '').trim()
    if (siteName && title.endsWith(` · ${siteName}`)) {
      title = title.slice(0, title.length - siteName.length - 3)
    } else {
      title = title.replace(/\s*·\s*[^·]*$/, '')
    }
    return title.trim()
  }

  async function sendHeartbeat() {
    if (typeof document !== 'undefined' && document.hidden) {
      return
    }
    try {
      await heartbeatPresence({
        visitorId,
        path: route.fullPath.slice(0, MAX_PATH),
        title: cleanTitle(document.title),
      })
    } catch {
      /* 心跳失败静默处理 */
    }
  }

  async function refreshSummary() {
    try {
      const data = await getPresenceSummary()
      if (data) {
        summary.value = data
      }
    } catch {
      /* 拉取失败静默处理，保留上一次数据 */
    }
  }

  // 路由变化后等待 DOM / title 更新再补一次心跳
  watch(
    () => route.fullPath,
    async () => {
      await nextTick()
      void sendHeartbeat()
    },
  )

  onMounted(async () => {
    await nextTick()
    void sendHeartbeat()
    void refreshSummary()
    heartbeatTimer = setInterval(() => void sendHeartbeat(), HEARTBEAT_INTERVAL)
    summaryTimer = setInterval(() => void refreshSummary(), SUMMARY_INTERVAL)

    if (typeof document !== 'undefined') {
      document.addEventListener('visibilitychange', handleVisibility)
    }
  })

  function handleVisibility() {
    if (!document.hidden) {
      void sendHeartbeat()
      void refreshSummary()
    }
  }

  onBeforeUnmount(() => {
    if (heartbeatTimer) clearInterval(heartbeatTimer)
    if (summaryTimer) clearInterval(summaryTimer)
    if (typeof document !== 'undefined') {
      document.removeEventListener('visibilitychange', handleVisibility)
    }
  })

  return { summary }
}
