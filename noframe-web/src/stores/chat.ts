import { defineStore } from 'pinia'
import { computed, ref } from 'vue'
import {
  acceptChatInvite,
  createChatRoom,
  getChatRoom,
  inviteToRoom,
  listChatRooms,
  markChatRead,
  openPrivateChat,
  pageChatMessages,
  sendChatMessage,
  shareArticleToChat,
  shareCardToChat,
  type ChatMemberVO,
  type ChatMessageVO,
  type ChatReadEvent,
  type ChatRoomVO,
} from '@/api/chat'
import { useAuthStore } from '@/stores/auth'
import { useRealtimeStore } from '@/stores/realtime'

function previewOf(message: ChatMessageVO) {
  if (message.msgType === 'IMAGE') return '[图片]'
  if (message.msgType === 'VOICE') return '[语音]'
  if (message.msgType === 'VIDEO') return '[视频]'
  if (message.msgType === 'LOCATION') return `[位置] ${message.content || ''}`.trim()
  if (message.msgType === 'ARTICLE') return `[文章] ${message.articleTitle || ''}`.trim()
  if (message.msgType === 'PROFILE_CARD') return '[名片] ' + (message.cardNickname || message.content || '')
  return message.content || ''
}

export const useChatStore = defineStore('chat', () => {
  const auth = useAuthStore()
  const realtime = useRealtimeStore()

  const rooms = ref<ChatRoomVO[]>([])
  const roomsLoading = ref(false)
  const activeRoomId = ref<number | null>(null)
  const messagesByRoom = ref<Record<number, ChatMessageVO[]>>({})
  const membersByRoom = ref<Record<number, ChatMemberVO[]>>({})
  const loadingMessages = ref(false)
  const hasMoreByRoom = ref<Record<number, boolean>>({})
  const initialized = ref(false)

  let offMessage: (() => void) | undefined
  let offRead: (() => void) | undefined
  let offJoined: (() => void) | undefined
  let offRoomUpdated: (() => void) | undefined
  let offConnected: (() => void) | undefined
  let lastSentRead: Record<number, number> = {}
  let optimisticSeq = 0

  const activeRoom = computed(() => rooms.value.find((room) => room.id === activeRoomId.value) || null)
  const activeMessages = computed(() => {
    if (!activeRoomId.value) return []
    return messagesByRoom.value[activeRoomId.value] || []
  })
  const activeMembers = computed(() => {
    if (!activeRoomId.value) return []
    return membersByRoom.value[activeRoomId.value] || activeRoom.value?.members || []
  })
  const unreadTotal = computed(() => rooms.value.reduce((sum, room) => sum + (room.unreadCount || 0), 0))

  function roomPreview(room: ChatRoomVO) {
    return room.lastMessagePreview || '还没有消息'
  }

  function sortRooms() {
    rooms.value = [...rooms.value].sort((a, b) => {
      const at = a.lastMessageTime ? new Date(a.lastMessageTime.replace(' ', 'T')).getTime() : 0
      const bt = b.lastMessageTime ? new Date(b.lastMessageTime.replace(' ', 'T')).getTime() : 0
      return bt - at
    })
  }

  function upsertRoom(room: ChatRoomVO) {
    // 当前正在查看的房间不应再显示未读红点（服务端详情里的 unreadCount 可能仍是旧值）
    const normalized = room.id === activeRoomId.value ? { ...room, unreadCount: 0 } : room
    const index = rooms.value.findIndex((item) => item.id === normalized.id)
    if (index >= 0) {
      rooms.value[index] = { ...rooms.value[index], ...normalized }
    } else {
      rooms.value = [normalized, ...rooms.value]
    }
    sortRooms()
  }

  function setMembers(roomId: number, members: ChatMemberVO[]) {
    membersByRoom.value = { ...membersByRoom.value, [roomId]: members }
    const room = rooms.value.find((item) => item.id === roomId)
    if (room) room.members = members
  }

  function updateReadCursor(event: ChatReadEvent) {
    const members = membersByRoom.value[event.roomId]
    if (members) {
      membersByRoom.value = {
        ...membersByRoom.value,
        [event.roomId]: members.map((member) =>
          member.userId === event.userId
            ? { ...member, lastReadMessageId: Math.max(member.lastReadMessageId || 0, event.lastReadMessageId) }
            : member,
        ),
      }
    }
    const room = rooms.value.find((item) => item.id === event.roomId)
    if (room?.members) {
      room.members = room.members.map((member) =>
        member.userId === event.userId
          ? { ...member, lastReadMessageId: Math.max(member.lastReadMessageId || 0, event.lastReadMessageId) }
          : member,
      )
    }
  }

  function applyIncomingMessage(message: ChatMessageVO) {
    const list = messagesByRoom.value[message.roomId] || []
    const existingIndex = list.findIndex(
      (item) => item.id === message.id || (message.clientMsgId && item.clientMsgId === message.clientMsgId),
    )
    if (existingIndex >= 0) {
      // 用服务端消息替换本地乐观消息，保持原位置，避免消息在列表里跳动
      const next = [...list]
      next[existingIndex] = message
      messagesByRoom.value = { ...messagesByRoom.value, [message.roomId]: next }
    } else {
      // 实时消息按到达顺序追加；乐观消息 id 为负数，不能参与按 id 排序，
      // 否则新消息会被排到历史消息前面，导致视图停在旧消息上。
      messagesByRoom.value = {
        ...messagesByRoom.value,
        [message.roomId]: [...list, message],
      }
    }
    const room = rooms.value.find((item) => item.id === message.roomId)
    if (room) {
      room.lastMessageId = message.id
      room.lastMessagePreview = previewOf(message)
      room.lastMessageTime = message.createTime
      // 正在浏览该房间时不再累计未读，避免红点一直挂在当前会话上
      if (message.senderId !== auth.user?.id && message.roomId !== activeRoomId.value) {
        room.unreadCount = (room.unreadCount || 0) + 1
      }
      sortRooms()
    } else if (message.senderId !== auth.user?.id) {
      void loadRooms()
    }
  }

  async function loadRooms() {
    if (!auth.isLoggedIn) return
    roomsLoading.value = true
    try {
      const data = await listChatRooms()
      rooms.value = data.map((room) =>
        room.id === activeRoomId.value ? { ...room, unreadCount: 0 } : room,
      )
    } finally {
      roomsLoading.value = false
    }
  }

  async function loadMessages(roomId: number, beforeId?: number) {
    if (loadingMessages.value) return
    loadingMessages.value = true
    try {
      const page = await pageChatMessages(roomId, { beforeId, pageSize: 30 })
      const existing = messagesByRoom.value[roomId] || []
      const merged = [...page, ...existing.filter((item) => !page.some((next) => next.id === item.id))]
        .sort((a, b) => {
          // 本地乐观消息 id 为负数，应始终排在真实消息之后
          if (a.id < 0 && b.id >= 0) return 1
          if (a.id >= 0 && b.id < 0) return -1
          return a.id - b.id
        })
      messagesByRoom.value = { ...messagesByRoom.value, [roomId]: merged }
      hasMoreByRoom.value = { ...hasMoreByRoom.value, [roomId]: page.length >= 30 }
    } finally {
      loadingMessages.value = false
    }
  }

  async function openRoom(roomId: number) {
    activeRoomId.value = roomId
    const room = rooms.value.find((item) => item.id === roomId)
    if (room) room.unreadCount = 0
    const detail = await getChatRoom(roomId)
    upsertRoom(detail)
    if (detail.members) setMembers(roomId, detail.members)
    if (!messagesByRoom.value[roomId]) {
      await loadMessages(roomId)
    }
    const list = messagesByRoom.value[roomId] || []
    if (list.length) await markRead(list[list.length - 1].id)
  }

  async function loadOlder() {
    if (!activeRoomId.value) return
    const list = messagesByRoom.value[activeRoomId.value] || []
    if (!list.length) return
    await loadMessages(activeRoomId.value, list[0].id)
  }

  async function markRead(messageId: number) {
    const roomId = activeRoomId.value
    if (!roomId || !messageId) return
    if ((lastSentRead[roomId] || 0) >= messageId) return
    lastSentRead = { ...lastSentRead, [roomId]: messageId }
    const room = rooms.value.find((item) => item.id === roomId)
    if (room) room.unreadCount = 0
    if (!realtime.send('CHAT_READ', { roomId, messageId })) {
      try {
        await markChatRead(roomId, messageId)
      } catch {
        // 网络恢复后重试
      }
    }
  }

  function buildClientId() {
    if (typeof crypto !== 'undefined' && 'randomUUID' in crypto) return crypto.randomUUID()
    return `${Date.now()}-${Math.random().toString(16).slice(2)}`
  }

  function buildOptimisticMessage(roomId: number, payload: {
    msgType: ChatMessageVO['msgType']
    content: string
    articleId?: number
    extra?: string
  }, clientMsgId: string): ChatMessageVO {
    const user = auth.user
    const now = new Date()
    const pad = (value: number) => String(value).padStart(2, '0')
    const createTime = `${now.getFullYear()}-${pad(now.getMonth() + 1)}-${pad(now.getDate())} ${pad(now.getHours())}:${pad(now.getMinutes())}:${pad(now.getSeconds())}`
    optimisticSeq += 1
    return {
      id: -optimisticSeq,
      roomId,
      senderId: user?.id || 0,
      senderNickname: user?.nickname || user?.username || '我',
      senderAvatar: user?.avatar || '',
      msgType: payload.msgType,
      content: payload.content,
      articleId: payload.articleId,
      clientMsgId,
      extra: payload.extra,
      createTime,
    }
  }

  function removeMessage(roomId: number, clientMsgId: string) {
    const list = messagesByRoom.value[roomId]
    if (!list) return
    const next = list.filter((item) => item.clientMsgId !== clientMsgId)
    messagesByRoom.value = { ...messagesByRoom.value, [roomId]: next }
  }

  async function sendMessage(payload: {
    msgType: ChatMessageVO['msgType']
    content: string
    articleId?: number
    extra?: string
  }): Promise<{ mode: 'ws' | 'rest'; clientMsgId: string; roomId: number }> {
    const roomId = activeRoomId.value
    if (!roomId) throw new Error('请先选择聊天室')
    const clientMsgId = buildClientId()
    // 先本地乐观展示，网络/消息队列延迟时也能立刻看到自己的消息
    applyIncomingMessage(buildOptimisticMessage(roomId, payload, clientMsgId))
    const sent = realtime.send('CHAT_SEND', {
      roomId,
      msgType: payload.msgType,
      content: payload.content,
      articleId: payload.articleId,
      extra: payload.extra,
      clientMsgId,
    })
    if (sent) return { mode: 'ws', clientMsgId, roomId }
    try {
      const message = await sendChatMessage(roomId, { ...payload, clientMsgId })
      applyIncomingMessage(message)
      return { mode: 'rest', clientMsgId, roomId }
    } catch (error) {
      removeMessage(roomId, clientMsgId)
      throw error
    }
  }

  async function shareArticle(articleId: number, target: { roomId?: number; userId?: number }) {
    const message = await shareArticleToChat({ articleId, ...target })
    if (target.roomId) {
      if (target.roomId !== activeRoomId.value) {
        await openRoom(target.roomId)
      }
      applyIncomingMessage(message)
    }
    return message
  }

  async function shareCard(cardUserId: number, target: { roomId?: number; userId?: number }) {
    const message = await shareCardToChat({ cardUserId, ...target })
    if (target.roomId) {
      if (target.roomId !== activeRoomId.value) {
        await openRoom(target.roomId)
      }
      applyIncomingMessage(message)
    }
    return message
  }

  async function createGroup(name: string, memberIds: number[]) {
    const room = await createChatRoom({ name, memberIds })
    upsertRoom(room)
    await openRoom(room.id)
    return room
  }

  async function startPrivate(userId: number) {
    const room = await openPrivateChat(userId)
    upsertRoom(room)
    await openRoom(room.id)
    return room
  }

  async function invite(roomId: number, userIds: number[]) {
    await inviteToRoom(roomId, userIds)
  }

  async function acceptInvite(notificationId: number) {
    const room = await acceptChatInvite(notificationId)
    upsertRoom(room)
    await openRoom(room.id)
    return room
  }

  function readCount(message: ChatMessageVO) {
    return activeMembers.value.filter(
      (member) => member.userId !== message.senderId && (member.lastReadMessageId || 0) >= message.id,
    ).length
  }

  function readMembers(message: ChatMessageVO) {
    return activeMembers.value.filter(
      (member) => member.userId !== message.senderId && (member.lastReadMessageId || 0) >= message.id,
    )
  }

  function init() {
    if (initialized.value || !auth.isLoggedIn) return
    initialized.value = true
    offMessage = realtime.on('CHAT_MESSAGE', (data) => applyIncomingMessage(data as ChatMessageVO))
    offRead = realtime.on('CHAT_READ', (data) => updateReadCursor(data as ChatReadEvent))
    offJoined = realtime.on('ROOM_JOINED', () => {
      void loadRooms()
    })
    offConnected = realtime.on('CONNECTED', async () => {
      await loadRooms()
      if (activeRoomId.value) {
        await loadMessages(activeRoomId.value)
        const detail = await getChatRoom(activeRoomId.value)
        upsertRoom(detail)
        if (detail.members) setMembers(activeRoomId.value, detail.members)
      }
    })
    offRoomUpdated = realtime.on('ROOM_UPDATED', async (data) => {
      const roomId = (data as { roomId?: number } | null)?.roomId
      await loadRooms()
      if (roomId && roomId === activeRoomId.value) {
        const detail = await getChatRoom(roomId)
        upsertRoom(detail)
        if (detail.members) setMembers(roomId, detail.members)
      }
    })
    void loadRooms()
  }

  function reset() {
    offMessage?.()
    offRead?.()
    offJoined?.()
    offRoomUpdated?.()
    offConnected?.()
    offMessage = undefined
    offRead = undefined
    offJoined = undefined
    offRoomUpdated = undefined
    offConnected = undefined
    initialized.value = false
    rooms.value = []
    activeRoomId.value = null
    messagesByRoom.value = {}
    membersByRoom.value = {}
    lastSentRead = {}
  }

  return {
    rooms,
    roomsLoading,
    activeRoomId,
    activeRoom,
    activeMessages,
    activeMembers,
    loadingMessages,
    hasMoreByRoom,
    unreadTotal,
    roomPreview,
    loadRooms,
    loadMessages,
    openRoom,
    loadOlder,
    markRead,
    sendMessage,
    removeMessage,
    shareArticle,
    shareCard,
    createGroup,
    startPrivate,
    invite,
    acceptInvite,
    readCount,
    readMembers,
    init,
    reset,
  }
})
