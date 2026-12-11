import { defineStore } from 'pinia'
import { computed, ref, shallowRef } from 'vue'
import {
  getUnreadNotificationCount,
  recentNotifications,
  type NotificationVO,
} from '@/api/notification'

export type RealtimeStatus = 'idle' | 'connecting' | 'connected' | 'disconnected'

type Listener = (data: unknown) => void

interface Envelope {
  type: string
  data?: unknown
  timestamp?: number
}

/**
 * 全局实时连接：聊天消息 / 已读 / 通知统一走 Netty WebSocket。
 * 断线自动重连，页面隐藏时不会主动断开。
 */
export const useRealtimeStore = defineStore('realtime', () => {
  const status = ref<RealtimeStatus>('idle')
  const notifications = ref<NotificationVO[]>([])
  const unreadCount = ref(0)
  const socket = shallowRef<WebSocket | null>(null)
  const listeners = new Map<string, Set<Listener>>()

  let reconnectTimer: number | undefined
  let heartbeatTimer: number | undefined
  let attempts = 0
  let manualClose = false

  const isConnected = computed(() => status.value === 'connected')

  function on(type: string, listener: Listener) {
    if (!listeners.has(type)) listeners.set(type, new Set())
    listeners.get(type)!.add(listener)
    return () => off(type, listener)
  }

  function off(type: string, listener: Listener) {
    listeners.get(type)?.delete(listener)
  }

  function emit(type: string, data: unknown) {
    listeners.get(type)?.forEach((listener) => {
      try {
        listener(data)
      } catch (error) {
        console.error('[realtime] listener error', error)
      }
    })
  }

  function handleEnvelope(envelope: Envelope) {
    switch (envelope.type) {
      case 'CONNECTED':
        status.value = 'connected'
        void refreshNotifications()
        emit('CONNECTED', envelope.data)
        break
      case 'PONG':
        break
      case 'NOTIFICATION': {
        const notification = envelope.data as NotificationVO
        if (!notification) return
        const exists = notifications.value.some((item) => item.id === notification.id)
        if (!exists) {
          notifications.value = [notification, ...notifications.value].slice(0, 20)
          if (!notification.readStatus) unreadCount.value += 1
        }
        emit('NOTIFICATION', notification)
        break
      }
      case 'CHAT_MESSAGE':
      case 'CHAT_READ':
      case 'ROOM_JOINED':
        emit(envelope.type, envelope.data)
        break
      case 'ERROR':
        emit('ERROR', envelope.data)
        break
      default:
        emit(envelope.type, envelope.data)
    }
  }

  function startHeartbeat() {
    stopHeartbeat()
    heartbeatTimer = window.setInterval(() => {
      send('PING')
    }, 25000)
  }

  function stopHeartbeat() {
    if (heartbeatTimer) {
      window.clearInterval(heartbeatTimer)
      heartbeatTimer = undefined
    }
  }

  function scheduleReconnect() {
    if (manualClose || reconnectTimer) return
    const delay = Math.min(30000, 1000 * 2 ** Math.min(attempts, 5))
    attempts += 1
    reconnectTimer = window.setTimeout(() => {
      reconnectTimer = undefined
      connect()
    }, delay)
  }

  function connect() {
    const token = localStorage.getItem('noframe_token')
    if (!token) return
    if (socket.value && (socket.value.readyState === WebSocket.OPEN || socket.value.readyState === WebSocket.CONNECTING)) {
      return
    }
    manualClose = false
    status.value = 'connecting'
    const protocol = location.protocol === 'https:' ? 'wss' : 'ws'
    const ws = new WebSocket(`${protocol}://${location.host}/ws/chat?token=${encodeURIComponent(token)}`)
    socket.value = ws

    ws.onopen = () => {
      attempts = 0
      status.value = 'connected'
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
    ws.onclose = (event) => {
      stopHeartbeat()
      if (socket.value === ws) socket.value = null
      status.value = 'disconnected'
      if (event.code === 1008 || event.code === 4401) {
        manualClose = true
        localStorage.removeItem('noframe_token')
        localStorage.removeItem('noframe_user')
        if (!location.pathname.startsWith('/login')) {
          location.href = `/login?redirect=${encodeURIComponent(location.pathname + location.search)}`
        }
        return
      }
      scheduleReconnect()
    }
    ws.onerror = () => {
      ws.close()
    }
  }

  function disconnect() {
    manualClose = true
    attempts = 0
    if (reconnectTimer) {
      window.clearTimeout(reconnectTimer)
      reconnectTimer = undefined
    }
    stopHeartbeat()
    socket.value?.close()
    socket.value = null
    status.value = 'idle'
  }

  function send(type: string, data?: unknown): boolean {
    if (!socket.value || socket.value.readyState !== WebSocket.OPEN) return false
    socket.value.send(JSON.stringify({ type, data, timestamp: Date.now() }))
    return true
  }

  async function refreshNotifications() {
    try {
      const [count, recent] = await Promise.all([getUnreadNotificationCount(), recentNotifications()])
      unreadCount.value = count
      notifications.value = recent
    } catch {
      // 未登录或网络异常时保持静默
    }
  }

  function decrementUnread() {
    unreadCount.value = Math.max(0, unreadCount.value - 1)
  }

  function clearUnread() {
    unreadCount.value = 0
    notifications.value = notifications.value.map((item) => ({ ...item, readStatus: 1 }))
  }

  function markNotificationLocal(id: number) {
    const target = notifications.value.find((item) => item.id === id)
    if (target && !target.readStatus) {
      target.readStatus = 1
      decrementUnread()
    }
  }

  return {
    status,
    isConnected,
    notifications,
    unreadCount,
    connect,
    disconnect,
    send,
    on,
    off,
    refreshNotifications,
    decrementUnread,
    clearUnread,
    markNotificationLocal,
  }
})
