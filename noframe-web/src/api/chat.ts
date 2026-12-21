import { request } from './http'

export type ChatRoomType = 'GROUP' | 'PRIVATE'
export type ChatMemberRole = 'OWNER' | 'ADMIN' | 'MEMBER'
export type ChatMsgType = 'TEXT' | 'IMAGE' | 'ARTICLE' | 'VOICE' | 'VIDEO' | 'LOCATION' | 'SYSTEM' | 'PROFILE_CARD'

export interface ChatVoiceExtra {
  duration?: number
  size?: number
}

export interface ChatVideoExtra {
  duration?: number
  cover?: string
  width?: number
  height?: number
  size?: number
}

export interface ChatLocationExtra {
  lat: number
  lng: number
  name?: string
  address?: string
}

export interface ChatMemberVO {
  userId: number
  nickname: string
  username: string
  avatar: string
  role: ChatMemberRole
  online: boolean
  lastOnlineTime?: string
  lastReadMessageId: number
  joinTime: string
  readTime?: string
}

export interface ChatRoomVO {
  id: number
  name: string
  displayName: string
  avatar: string
  displayAvatar: string
  type: ChatRoomType
  ownerId?: number
  notice: string
  memberCount: number
  onlineCount: number
  lastMessageId?: number
  lastMessagePreview: string
  lastMessageTime?: string
  unreadCount: number
  members?: ChatMemberVO[]
  createTime: string
}

export interface ChatMessageVO {
  id: number
  roomId: number
  senderId: number
  senderNickname: string
  senderAvatar: string
  msgType: ChatMsgType
  content: string
  articleId?: number
  articleTitle?: string
  articleSummary?: string
  articleCover?: string
  articleSlug?: string
  // 名片消息（PROFILE_CARD）附带的名片摘要字段
  cardUserId?: number
  cardNickname?: string
  cardUsername?: string
  cardAvatar?: string
  cardBio?: string
  clientMsgId?: string
  extra?: string
  createTime: string
}

export interface ChatReadEvent {
  roomId: number
  userId: number
  nickname: string
  lastReadMessageId: number
}

export function listChatRooms() {
  return request<ChatRoomVO[]>({ url: '/chat/rooms' })
}

export function createChatRoom(data: { name: string; memberIds: number[]; avatar?: string }) {
  return request<ChatRoomVO>({ url: '/chat/rooms', method: 'POST', data })
}

export function getChatRoom(id: number) {
  return request<ChatRoomVO>({ url: `/chat/rooms/${id}` })
}

export function pageChatMessages(roomId: number, params: { beforeId?: number; pageSize?: number }) {
  return request<ChatMessageVO[]>({ url: `/chat/rooms/${roomId}/messages`, params })
}

export function sendChatMessage(roomId: number, data: {
  msgType: ChatMsgType
  content: string
  articleId?: number
  clientMsgId?: string
  extra?: string
}) {
  return request<ChatMessageVO>({ url: `/chat/rooms/${roomId}/messages`, method: 'POST', data })
}

export function markChatRead(roomId: number, messageId: number) {
  return request<void>({ url: `/chat/rooms/${roomId}/read`, method: 'POST', data: { messageId } })
}

export function listMessageReaders(roomId: number, messageId: number) {
  return request<ChatMemberVO[]>({ url: `/chat/rooms/${roomId}/messages/${messageId}/readers` })
}

export function inviteToRoom(roomId: number, userIds: number[]) {
  return request<void>({ url: `/chat/rooms/${roomId}/invite`, method: 'POST', data: { userIds } })
}

export function acceptChatInvite(notificationId: number) {
  return request<ChatRoomVO>({ url: `/chat/invites/${notificationId}/accept`, method: 'POST' })
}

export function rejectChatInvite(notificationId: number) {
  return request<void>({ url: `/chat/invites/${notificationId}/reject`, method: 'POST' })
}

export function openPrivateChat(userId: number) {
  return request<ChatRoomVO>({ url: '/chat/private', method: 'POST', data: { userId } })
}

export function shareArticleToChat(data: { articleId: number; roomId?: number; userId?: number }) {
  return request<ChatMessageVO>({ url: '/chat/share-article', method: 'POST', data })
}

export function shareCardToChat(data: { cardUserId: number; roomId?: number; userId?: number }) {
  return request<ChatMessageVO>({ url: '/chat/share-card', method: 'POST', data })
}

export function getOnlineUsers(userIds: number[]) {
  return request<number[]>({ url: '/chat/online', params: { userIds: userIds.join(',') } })
}

/* ------------------------- 好友 ------------------------- */

export interface FriendVO {
  userId: number
  nickname: string
  username: string
  avatar: string
  bio: string
  online: boolean
  lastOnlineTime?: string
  createTime: string
}

export interface FriendRequestVO {
  id: number
  userId: number
  nickname: string
  username: string
  avatar: string
  direction: 'IN' | 'OUT'
  status: number
  createTime: string
}

export interface UserSearchVO {
  userId: number
  nickname: string
  username: string
  avatar: string
  relationStatus: 'NONE' | 'PENDING_OUT' | 'PENDING_IN' | 'FRIEND' | 'SELF'
}

export function listFriends() {
  return request<FriendVO[]>({ url: '/friends' })
}

export function listFriendRequests() {
  return request<FriendRequestVO[]>({ url: '/friends/requests' })
}

export function searchUsers(keyword: string) {
  return request<UserSearchVO[]>({ url: '/friends/search', params: { keyword } })
}

export function sendFriendRequest(keyword: string) {
  return request<FriendRequestVO>({ url: '/friends/requests', method: 'POST', data: { keyword } })
}

export function acceptFriendRequest(id: number) {
  return request<void>({ url: `/friends/requests/${id}/accept`, method: 'POST' })
}

export function rejectFriendRequest(id: number) {
  return request<void>({ url: `/friends/requests/${id}/reject`, method: 'POST' })
}

export function removeFriend(userId: number) {
  return request<void>({ url: `/friends/${userId}`, method: 'DELETE' })
}
