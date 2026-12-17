import { defineStore } from 'pinia'
import { ref, shallowRef } from 'vue'
import {
  getAdminNotificationUnreadCount,
  markAdminNotificationRead,
  markAllAdminNotificationsRead,
  recentAdminNotifications,
  type AdminNotificationVO,
} from '@/api/adminNotifications'

interface Envelope {
  type: string
  data?: unknown
  timestamp?: number
}

const TOKEN_KEY = 'noframe_admin_token'
const TOAST_DURATION = 3000
const MAX_ITEMS = 20

/**
 * 管理端审核通知：通过 Netty WebSocket 实时接收 ADMIN_NOTIFICATION 帧，
 * 同步维护右上角未读数和右侧 toast（3 秒后自动消失）。
 */
export const useAdminNotificationStore = defineStore('admin-notification', () => {
  const items = ref<AdminNotificationVO[]>([])
  const unreadCount = ref(0)
  const toasts = ref<AdminNotificationVO[]>([])
  const connected = ref(false)
  const socket = shallowRef<WebSocket | null>(null)

  let reconnectTimer: number | undefined
  let heartbeatTimer: number | undefined
  let attempts = 0
  let manualClose = false
  const toastTimers = new Map<number, number>()

  function currentToken() {
    return localStorage.getItem(TOKEN_KEY) || ''
  }

  function send(type: string, data?: unknown) {
    if (socket.value && socket.value.readyState === WebSocket.OPEN) {
      socket.value.send(JSON.stringify({ type, data }))
    }
  }

  function startHeartbeat() {
    stopHeartbeat()
    heartbeatTimer = window.setInterval(() => send('PING'), 25000)
  }

  function stopHeartbeat() {
    if (heartbeatTimer) {
      window.clearInterval(heartbeatTimer)
      heartbeatTimer = undefined
    }
  }

  async function refresh() {
    if (!currentToken()) return
    const [listResult, countResult] = await Promise.allSettled([
      recentAdminNotifications(),
      getAdminNotificationUnreadCount(),
    ])
    if (listResult.status === 'fulfilled') {
      items.value = listResult.value
    }
    if (countResult.status === 'fulfilled') {
      unreadCount.value = Number(countResult.value) || 0
    }
  }

  function dismissToast(id: number) {
    const timer = toastTimers.get(id)
    if (timer) {
      window.clearTimeout(timer)
      toastTimers.delete(id)
    }
    toasts.value = toasts.value.filter((toast) => toast.id !== id)
  }

  function pushToast(notification: AdminNotificationVO) {
    if (toasts.value.some((toast) => toast.id === notification.id)) return
    toasts.value = [...toasts.value, notification]
    const timer = window.setTimeout(() => dismissToast(notification.id), TOAST_DURATION)
    toastTimers.set(notification.id, timer)
  }

  function handleIncoming(notification: AdminNotificationVO) {
    if (!notification || typeof notification.id !== 'number') return
    if (!items.value.some((item) => item.id === notification.id)) {
      items.value = [notification, ...items.value].slice(0, MAX_ITEMS)
      if (!notification.readStatus) {
        unreadCount.value += 1
      }
    }
    pushToast(notification)
  }

  function handleEnvelope(envelope: Envelope) {
    if (envelope.type === 'CONNECTED') {
      connected.value = true
      void refresh()
      return
    }
    if (envelope.type === 'ADMIN_NOTIFICATION') {
      handleIncoming(envelope.data as AdminNotificationVO)
    }
  }

  function scheduleReconnect() {
    if (manualClose || reconnectTimer) return
    if (!currentToken()) return
    const delay = Math.min(30000, 1000 * 2 ** Math.min(attempts, 5))
    attempts += 1
    reconnectTimer = window.setTimeout(() => {
      reconnectTimer = undefined
      connect()
    }, delay)
  }

  function connect() {
    const token = currentToken()
    if (!token) return
    if (
      socket.value &&
      (socket.value.readyState === WebSocket.OPEN || socket.value.readyState === WebSocket.CONNECTING)
    ) {
      return
    }
    manualClose = false
    const protocol = location.protocol === 'https:' ? 'wss' : 'ws'
    const ws = new WebSocket(`${protocol}://${location.host}/ws/chat?token=${encodeURIComponent(token)}`)
    socket.value = ws

    ws.onopen = () => {
      attempts = 0
      startHeartbeat()
    }
    ws.onmessage = (event) => {
      try {
        const envelope = JSON.parse(String(event.data)) as Envelope
        handleEnvelope(envelope)
      } catch {
        // 忽略非 JSON 帧
      }
    }
    ws.onclose = () => {
      stopHeartbeat()
      connected.value = false
      if (socket.value === ws) socket.value = null
      scheduleReconnect()
    }
    ws.onerror = () => {
      ws.close()
    }
  }

  async function start() {
    if (!currentToken()) return
    await refresh()
    connect()
  }

  function disconnect() {
    manualClose = true
    stopHeartbeat()
    if (reconnectTimer) {
      window.clearTimeout(reconnectTimer)
      reconnectTimer = undefined
    }
    if (socket.value) {
      const ws = socket.value
      socket.value = null
      ws.close()
    }
    connected.value = false
  }

  function reset() {
    disconnect()
    items.value = []
    unreadCount.value = 0
    toasts.value = []
    toastTimers.forEach((timer) => window.clearTimeout(timer))
    toastTimers.clear()
  }

  async function markRead(notification: AdminNotificationVO) {
    if (notification.readStatus) return
    notification.readStatus = 1
    unreadCount.value = Math.max(0, unreadCount.value - 1)
    try {
      await markAdminNotificationRead(notification.id)
    } catch {
      // 已读状态同步失败时，下次刷新会自动对齐
    }
  }

  async function markAllRead() {
    if (unreadCount.value === 0 && items.value.every((item) => item.readStatus)) return
    items.value.forEach((item) => {
      item.readStatus = 1
    })
    unreadCount.value = 0
    try {
      await markAllAdminNotificationsRead()
    } catch {
      // 同上
    }
  }

  function openNotification(notification: AdminNotificationVO) {
    dismissToast(notification.id)
    void markRead(notification)
  }

  return {
    items,
    unreadCount,
    toasts,
    connected,
    start,
    disconnect,
    reset,
    refresh,
    markRead,
    markAllRead,
    openNotification,
    dismissToast,
  }
})
