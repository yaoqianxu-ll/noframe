<template>
  <div class="chat-page">
    <div class="chat-shell">
      <aside class="sidebar" :class="{ 'mobile-hide': mobileRoomOpen }">
        <header class="sidebar-head">
          <div>
            <p class="eyebrow">MESSAGES / 消息</p>
            <h1>Chat<span class="text-acid">.</span></h1>
          </div>
          <button class="new-group" aria-label="创建聊天室" @click="createOpen = true">
            <Plus :size="17" />
          </button>
        </header>

        <div class="sidebar-tabs">
          <button :class="{ active: tab === 'rooms' }" @click="tab = 'rooms'">
            聊天室
            <span v-if="chat.unreadTotal">{{ chat.unreadTotal }}</span>
          </button>
          <button :class="{ active: tab === 'friends' }" @click="switchFriends">
            好友
            <span v-if="incomingRequests.length">{{ incomingRequests.length }}</span>
          </button>
        </div>

        <div v-if="tab === 'rooms'" class="sidebar-body">
          <input v-model="roomKeyword" class="search" placeholder="搜索聊天室…" />
          <div v-if="chat.roomsLoading" class="sidebar-empty">加载中…</div>
          <div v-else-if="filteredRooms.length === 0" class="sidebar-empty">
            还没有聊天室。创建群聊需要至少 2 位好友。
          </div>
          <button
            v-for="room in filteredRooms"
            :key="room.id"
            type="button"
            class="room-item"
            :class="{ active: room.id === chat.activeRoomId }"
            :disabled="openingRoomId !== null"
            @click="openRoom(room.id)"
          >
            <ChatAvatar
              :src="room.displayAvatar"
              :name="room.displayName"
              :size="44"
              :group="room.type === 'GROUP'"
            />
            <div class="room-main">
              <div class="room-title">
                <strong>{{ room.displayName }}</strong>
                <time>{{ shortTime(room.lastMessageTime) }}</time>
              </div>
              <div class="room-sub">
                <span>{{ chat.roomPreview(room) }}</span>
                <span v-if="room.unreadCount" class="unread">{{ room.unreadCount > 99 ? '99+' : room.unreadCount }}</span>
              </div>
            </div>
          </button>
        </div>

        <div v-else class="sidebar-body friends-panel">
          <form class="add-friend" @submit.prevent="searchFriend">
            <input v-model="friendKeyword" class="search" placeholder="输入用户名 / 邮箱添加好友" />
            <button type="submit" :disabled="friendSearching">{{ friendSearching ? '…' : '查找' }}</button>
          </form>
          <p v-if="friendError" class="friend-error">{{ friendError }}</p>

          <div v-if="searchResults.length" class="search-results">
            <div v-for="user in searchResults" :key="user.userId" class="search-user">
              <ChatAvatar :src="user.avatar" :name="user.nickname" :size="34" />
              <div>
                <strong>{{ user.nickname }}</strong>
                <span>@{{ user.username }}</span>
              </div>
              <button
                v-if="user.relationStatus === 'NONE'"
                class="mini-btn"
                :disabled="friendBusy === `add-${user.userId}`"
                @click="addFriend(user)"
              >
                {{ friendBusy === `add-${user.userId}` ? '…' : '加好友' }}
              </button>
              <span v-else class="relation">{{ relationLabel(user.relationStatus) }}</span>
            </div>
          </div>

          <div v-if="incomingRequests.length" class="request-block">
            <p class="block-label">好友请求</p>
            <div v-for="request in incomingRequests" :key="request.id" class="request-item">
              <ChatAvatar :src="request.avatar" :name="request.nickname" :size="34" />
              <div>
                <strong>{{ request.nickname }}</strong>
                <span>@{{ request.username }}</span>
              </div>
              <button class="mini-btn" :disabled="friendBusy === `accept-${request.id}`" @click="acceptFriend(request)">
                {{ friendBusy === `accept-${request.id}` ? '…' : '接受' }}
              </button>
              <button class="mini-btn ghost" :disabled="friendBusy === `reject-${request.id}`" @click="rejectFriend(request)">
                {{ friendBusy === `reject-${request.id}` ? '…' : '拒绝' }}
              </button>
            </div>
          </div>

          <p class="block-label">我的好友（{{ friends.length }}）</p>
          <div v-if="friends.length === 0" class="sidebar-empty">还没有好友。搜索用户名发送好友请求。</div>
          <div v-for="friend in friends" :key="friend.userId" class="friend-item">
            <ChatAvatar :src="friend.avatar" :name="friend.nickname" :size="38" :online="friend.online" />
            <div>
              <strong>{{ friend.nickname }}</strong>
              <span>{{ friend.online ? '在线' : '@' + friend.username }}</span>
            </div>
            <button
              class="mini-btn ghost"
              :disabled="friendBusy === `private-${friend.userId}`"
              @click="startPrivate(friend.userId)"
            >
              {{ friendBusy === `private-${friend.userId}` ? '…' : '发消息' }}
            </button>
          </div>
        </div>

        <footer class="sidebar-foot">
          <span class="conn" :class="realtime.status">{{ realtime.status === 'connected' ? 'NETTY ONLINE' : realtime.status === 'connecting' ? 'CONNECTING' : 'OFFLINE' }}</span>
          <span class="user-mini">{{ auth.displayName }}</span>
        </footer>
      </aside>

      <section class="conversation">
        <template v-if="chat.activeRoom">
          <header class="conv-head">
            <button class="mobile-back" aria-label="返回" @click="mobileRoomOpen = false">
              <ArrowLeft :size="18" />
            </button>
            <button class="conv-identity" type="button" @click="toggleInfo">
              <ChatAvatar
                :src="chat.activeRoom.displayAvatar"
                :name="chat.activeRoom.displayName"
                :size="40"
                :group="chat.activeRoom.type === 'GROUP'"
              />
              <div>
                <strong>{{ chat.activeRoom.displayName }}</strong>
                <span>{{ roomSubtitle }}</span>
              </div>
            </button>
            <div class="conv-actions">
              <span class="net-dot" :class="realtime.status" :title="realtime.status" />
              <button aria-label="聊天室信息" @click="toggleInfo">
                <MoreVertical :size="18" />
              </button>
            </div>
          </header>

          <div ref="messageList" class="messages" @scroll="onScroll">
            <div ref="messageInner" class="messages-inner">
              <button v-if="chat.hasMoreByRoom[chat.activeRoom.id]" class="load-more" @click="chat.loadOlder()">
                {{ chat.loadingMessages ? '加载中…' : '加载更早的消息' }}
              </button>
              <template v-for="(message, index) in chat.activeMessages" :key="message.id">
                <div v-if="showTimeSep(index)" class="time-sep">
                  <span>{{ timeLabel(message.createTime) }}</span>
                </div>
                <div v-if="message.msgType === 'SYSTEM'" class="system-msg">
                  <span>{{ message.content }}</span>
                </div>
                <div v-else class="message-row" :class="{ own: isOwn(message), 'has-meta': showSenderMeta(message) }">
                  <button class="msg-avatar" type="button" :title="isOwn(message) ? '我' : message.senderNickname" @click="openMemberByUser(message)">
                    <ChatAvatar :src="message.senderAvatar" :name="message.senderNickname" :size="34" />
                  </button>
                  <div class="msg-body">
                    <div v-if="showSenderMeta(message)" class="msg-meta">
                      <strong>{{ message.senderNickname }}</strong>
                    </div>
                    <div v-if="message.msgType === 'IMAGE'" class="bubble image-bubble">
                      <button
                        v-if="safeImageUrl(message.content) && !brokenImageIds.has(message.id)"
                        type="button"
                        class="image-trigger"
                        title="点击放大查看"
                        @click="openImagePreview(message)"
                      >
                        <img :src="message.content" alt="聊天图片" loading="lazy" @error="markImageBroken(message.id)" />
                      </button>
                      <p v-else class="invalid-image">
                        {{ safeImageUrl(message.content) ? '图片加载失败' : '图片地址无效' }}
                      </p>
                    </div>
                    <RouterLink
                      v-else-if="message.msgType === 'ARTICLE'"
                      :to="`/journal/${message.articleSlug}`"
                      class="article-card"
                    >
                      <img v-if="message.articleCover" :src="message.articleCover" alt="" loading="lazy" decoding="async" />
                      <div>
                        <span class="article-label">SHARED ARTICLE</span>
                        <strong>{{ message.articleTitle || '文章' }}</strong>
                        <p>{{ message.articleSummary || '' }}</p>
                      </div>
                      <ArrowUpRight :size="16" class="article-arrow" />
                    </RouterLink>
                    <div v-else-if="message.msgType === 'PROFILE_CARD'" class="profile-card-wrap">
                      <RouterLink :to="`/card/${message.cardUserId}`" class="profile-card">
                        <ChatAvatar
                          :src="message.cardAvatar"
                          :name="message.cardNickname || message.content"
                          :size="46"
                        />
                        <div class="profile-card-main">
                          <span class="profile-card-label">NOFRAME · PERSONAL RECORD</span>
                          <strong>{{ message.cardNickname || message.content }}</strong>
                          <span class="profile-card-handle">@{{ message.cardUsername }}</span>
                          <p v-if="message.cardBio" class="profile-card-bio">{{ message.cardBio }}</p>
                        </div>
                        <ArrowUpRight :size="16" class="profile-card-arrow" />
                      </RouterLink>
                      <button
                        type="button"
                        class="profile-card-forward"
                        title="转发名片"
                        :disabled="!message.cardUserId"
                        @click="openCardForward(message)"
                      >
                        <Share2 :size="12" />
                        <span>转发</span>
                      </button>
                    </div>
                    <div v-else-if="message.msgType === 'VOICE'" class="bubble voice-bubble">
                      <VoiceMessageBubble
                        :src="safeMediaUrl(message.content)"
                        :duration="extraNumber(message, 'duration')"
                      />
                    </div>
                    <div v-else-if="message.msgType === 'VIDEO'" class="bubble video-bubble">
                      <video
                        v-if="safeMediaUrl(message.content)"
                        :src="message.content"
                        :poster="videoPoster(message)"
                        controls
                        playsinline
                        preload="metadata"
                      />
                      <p v-else class="invalid-image">视频地址无效</p>
                    </div>
                    <button
                      v-else-if="message.msgType === 'LOCATION'"
                      type="button"
                      class="bubble location-bubble"
                      title="查看位置"
                      @click="openLocationView(message)"
                    >
                      <span class="location-pin"><MapPin :size="16" /></span>
                      <span class="location-info">
                        <strong>{{ locationInfo(message).name || '位置' }}</strong>
                        <small>{{ locationInfo(message).address || '点击查看地图' }}</small>
                      </span>
                      <ArrowUpRight :size="14" class="location-arrow" />
                    </button>
                    <div v-else class="bubble">
                      <p>{{ message.content }}</p>
                    </div>
                    <div v-if="isOwn(message)" class="own-meta">
                      <button
                        v-if="chat.readCount(message) > 0"
                        type="button"
                        @click="openReceipt(message)"
                      >
                        <CheckCheck :size="12" /> 已读 {{ chat.readCount(message) }}
                      </button>
                      <span v-else>已发送</span>
                    </div>
                  </div>
                </div>
              </template>
            </div>
          </div>

          <footer class="composer">
            <div v-if="!realtime.isConnected" class="offline-tip">实时连接断开，消息将通过 HTTP 发送。</div>
            <div v-if="composerError" class="composer-error">{{ composerError }}</div>
            <div v-if="recording" class="recording-bar">
              <span class="rec-dot" />
              <span class="rec-time">{{ formatClock(recordSeconds) }}</span>
              <span class="rec-hint">录音中，最长 60 秒</span>
              <button type="button" class="rec-cancel" @click="cancelRecording">取消</button>
              <button type="button" class="rec-send" @click="finishRecording">停止并发送</button>
            </div>
            <div class="composer-box">
              <textarea
                ref="composerRef"
                v-model="draft"
                rows="1"
                placeholder="输入消息… Enter 发送，Shift + Enter 换行"
                @keydown="onKeydown"
              />
              <div class="composer-actions">
                <button type="button" title="发送图片" :disabled="uploadingImage" @click="pickImage">
                  <ImageIcon :size="17" />
                </button>
                <button
                  type="button"
                  :title="recording ? '停止录音' : '发送语音'"
                  :disabled="uploadingVoice || uploadingVideo"
                  @click="toggleRecording"
                >
                  <Loader2 v-if="uploadingVoice" :size="16" class="spin" />
                  <Mic v-else :size="17" />
                </button>
                <button type="button" title="发送视频" :disabled="uploadingVideo" @click="pickVideo">
                  <Loader2 v-if="uploadingVideo" :size="16" class="spin" />
                  <VideoIcon v-else :size="17" />
                </button>
                <button type="button" title="发送位置" @click="openLocationPicker">
                  <MapPin :size="17" />
                </button>
                <button type="button" title="分享文章" @click="shareOpen = true">
                  <FileText :size="17" />
                </button>
                <button type="button" class="send-btn" :disabled="!draft.trim() || sending" @click="send">
                  <Loader2 v-if="sending" :size="16" class="spin" />
                  <Send v-else :size="16" />
                </button>
              </div>
            </div>
            <input ref="imageInput" type="file" accept="image/*" class="hidden-input" @change="onImageChange" />
            <input ref="videoInput" type="file" accept="video/*" class="hidden-input" @change="onVideoChange" />
          </footer>
        </template>

        <div v-else class="conv-empty">
          <p class="eyebrow">NO CHANNEL SELECTED</p>
          <h2 class="display-title mt-5 text-4xl md:text-6xl">选择一间<br />聊天室</h2>
          <p class="mt-5 max-w-sm text-sm leading-relaxed text-fog">
            创建群聊需要至少 3 人。也可以从好友列表开始一段私聊，或把文章分享进来。
          </p>
          <div class="empty-actions">
            <BaseButton variant="outline" @click="tab = 'friends'">找好友</BaseButton>
            <BaseButton @click="createOpen = true">创建聊天室</BaseButton>
          </div>
        </div>
      </section>

      <Transition name="fade">
        <div
          v-if="infoOpen && chat.activeRoom"
          class="info-mask"
          aria-hidden="true"
          @click="infoOpen = false"
        />
      </Transition>

      <Transition name="drawer">
        <aside v-if="infoOpen && chat.activeRoom" class="info-drawer">
          <header class="info-head">
            <p class="eyebrow">ROOM INFO</p>
            <button aria-label="关闭" @click="infoOpen = false">✕</button>
          </header>
          <div class="info-hero">
            <ChatAvatar
              :src="chat.activeRoom.displayAvatar"
              :name="chat.activeRoom.displayName"
              :size="78"
              :group="chat.activeRoom.type === 'GROUP'"
            />
            <h3>{{ chat.activeRoom.displayName }}</h3>
            <p>{{ chat.activeRoom.type === 'GROUP' ? `${chat.activeRoom.memberCount} 位成员` : '私聊' }}</p>
          </div>
          <div v-if="chat.activeRoom.notice" class="notice-box">
            <p class="block-label">群公告</p>
            <p>{{ chat.activeRoom.notice }}</p>
          </div>
          <div class="members-head">
            <p class="block-label">成员（{{ chat.activeMembers.length }}）</p>
            <button v-if="canInvite" class="invite-btn" @click="inviteOpen = true">
              <UserPlus :size="13" /> 邀请好友
            </button>
          </div>
          <div class="member-list">
            <button
              v-for="member in chat.activeMembers"
              :key="member.userId"
              type="button"
              class="member"
              @click="openMember(member)"
            >
              <ChatAvatar :src="member.avatar" :name="member.nickname" :size="36" :online="member.online" />
              <div>
                <strong>{{ member.nickname }}</strong>
                <span>{{ member.role === 'OWNER' ? '群主' : member.role === 'ADMIN' ? '管理员' : '@' + member.username }}</span>
              </div>
              <span v-if="member.role === 'OWNER'" class="owner-dot">OWNER</span>
            </button>
          </div>
          <p class="read-tip">已读回执：消息下方点击「已读 N」可查看具体成员。</p>
        </aside>
      </Transition>
    </div>

    <CreateRoomDialog :open="createOpen" @close="createOpen = false" @created="onRoomCreated" />
    <InviteFriendsDialog :open="inviteOpen" :room="chat.activeRoom" @close="inviteOpen = false" @sent="onInvited" />
    <ShareArticleDialog :open="shareOpen" :room-id="chat.activeRoom?.id" @close="shareOpen = false" />
    <ReadReceiptDialog
      :open="receiptOpen"
      :room-id="chat.activeRoom?.id || 0"
      :message="receiptMessage"
      @close="receiptOpen = false"
    />
    <ChatMemberDialog :open="memberOpen" :member="memberTarget" @close="memberOpen = false" />
    <ImagePreviewDialog
      :open="previewOpen"
      :src="previewSrc"
      :alt="previewAlt"
      @close="previewOpen = false"
    />
    <LocationPickerDialog
      :open="locationPickerOpen"
      :ak="baiduMapAk"
      @close="locationPickerOpen = false"
      @send="sendLocation"
    />
    <LocationViewDialog
      :open="locationViewOpen"
      :ak="baiduMapAk"
      :location="locationTarget"
      @close="locationViewOpen = false"
    />
    <ShareProfileCardDialog
      :open="cardForwardOpen"
      :card="cardForwardTarget"
      @close="cardForwardOpen = false"
    />
  </div>
</template>

<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  ArrowLeft,
  ArrowUpRight,
  CheckCheck,
  FileText,
  Image as ImageIcon,
  Loader2,
  MapPin,
  Mic,
  MoreVertical,
  Plus,
  Send,
  Share2,
  UserPlus,
  Video as VideoIcon,
} from 'lucide-vue-next'
import BaseButton from '@/components/ui/BaseButton.vue'
import ChatAvatar from '@/components/chat/ChatAvatar.vue'
import CreateRoomDialog from '@/components/chat/CreateRoomDialog.vue'
import InviteFriendsDialog from '@/components/chat/InviteFriendsDialog.vue'
import ShareArticleDialog from '@/components/chat/ShareArticleDialog.vue'
import ShareProfileCardDialog from '@/components/profile/ShareProfileCardDialog.vue'
import ReadReceiptDialog from '@/components/chat/ReadReceiptDialog.vue'
import ChatMemberDialog from '@/components/chat/ChatMemberDialog.vue'
import ImagePreviewDialog from '@/components/chat/ImagePreviewDialog.vue'
import VoiceMessageBubble from '@/components/chat/VoiceMessageBubble.vue'
import LocationPickerDialog from '@/components/chat/LocationPickerDialog.vue'
import LocationViewDialog from '@/components/chat/LocationViewDialog.vue'
import {
  acceptFriendRequest,
  listFriendRequests,
  listFriends,
  rejectFriendRequest,
  searchUsers,
  sendFriendRequest,
  type ChatLocationExtra,
  type ChatMemberVO,
  type ChatMessageVO,
  type FriendRequestVO,
  type FriendVO,
  type UserSearchVO,
} from '@/api/chat'
import { uploadFile } from '@/api/studio'
import { useAuthStore } from '@/stores/auth'
import { useChatStore } from '@/stores/chat'
import { useRealtimeStore } from '@/stores/realtime'
import { useSiteStore } from '@/stores/site'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const chat = useChatStore()
const realtime = useRealtimeStore()
const site = useSiteStore()

const tab = ref<'rooms' | 'friends'>('rooms')
const mobileRoomOpen = ref(false)
const infoOpen = ref(false)
const createOpen = ref(false)
const inviteOpen = ref(false)
const shareOpen = ref(false)
const cardForwardOpen = ref(false)
const cardForwardTarget = ref<{
  userId: number
  nickname: string
  username: string
  avatar?: string
  bio?: string
} | null>(null)
const receiptOpen = ref(false)
const receiptMessage = ref<ChatMessageVO | null>(null)
const memberOpen = ref(false)
const memberTarget = ref<ChatMemberVO | null>(null)
const previewOpen = ref(false)
const previewSrc = ref('')
const previewAlt = ref('')
const roomKeyword = ref('')
const draft = ref('')
const messageList = ref<HTMLElement>()
const messageInner = ref<HTMLElement>()
const composerRef = ref<HTMLTextAreaElement>()
const imageInput = ref<HTMLInputElement>()
const videoInput = ref<HTMLInputElement>()
const uploadingImage = ref(false)
const uploadingVoice = ref(false)
const uploadingVideo = ref(false)
const recording = ref(false)
const recordSeconds = ref(0)
const locationPickerOpen = ref(false)
const locationViewOpen = ref(false)
const locationTarget = ref<ChatLocationExtra | null>(null)
const composerError = ref('')
const brokenImageIds = ref<Set<number>>(new Set())
const openingRoomId = ref<number | null>(null)
const friendBusy = ref('')
const sending = ref(false)
const pendingDraft = ref('')
const pendingClientMsgId = ref('')
const pendingRoomId = ref(0)
let pendingTimer: number | undefined
let lastSentAt = 0
let offRealtimeError: (() => void) | undefined
let offAck: (() => void) | undefined
let mediaRecorder: MediaRecorder | null = null
let recordStream: MediaStream | null = null
let recordChunks: Blob[] = []
let recordTimer: number | undefined
let recordStartedAt = 0
let recordCancelled = false

const friends = ref<FriendVO[]>([])
const requests = ref<FriendRequestVO[]>([])
const friendKeyword = ref('')
const friendSearching = ref(false)
const friendError = ref('')
const searchResults = ref<UserSearchVO[]>([])

const filteredRooms = computed(() => {
  const value = roomKeyword.value.trim().toLowerCase()
  if (!value) return chat.rooms
  return chat.rooms.filter((room) => room.displayName.toLowerCase().includes(value))
})
const incomingRequests = computed(() => requests.value.filter((request) => request.direction === 'IN' && request.status === 0))
const baiduMapAk = computed(() => site.config.map?.baidu_map_ak || '')
const canInvite = computed(() => {
  const room = chat.activeRoom
  if (!room || room.type !== 'GROUP') return false
  if (room.ownerId === auth.user?.id) return true
  return chat.activeMembers.some(
    (member) => member.userId === auth.user?.id && (member.role === 'OWNER' || member.role === 'ADMIN'),
  )
})
const roomSubtitle = computed(() => {
  const room = chat.activeRoom
  if (!room) return ''
  if (room.type === 'PRIVATE') {
    const other = room.members?.find((member) => member.userId !== auth.user?.id)
    return other?.online ? '在线' : '离线'
  }
  return `${room.memberCount} 位成员 · ${room.onlineCount} 在线`
})

function isOwn(message: ChatMessageVO) {
  return message.senderId === auth.user?.id
}

function showSenderMeta(message: ChatMessageVO) {
  return !isOwn(message) && chat.activeRoom?.type === 'GROUP'
}

function safeMediaUrl(value: string) {
  return /^(https?:\/\/|\/uploads\/)/i.test(value || '') ? value : ''
}

function safeImageUrl(value: string) {
  return safeMediaUrl(value)
}

function messageExtra(message: ChatMessageVO): Record<string, unknown> {
  if (!message.extra) return {}
  try {
    const parsed = JSON.parse(message.extra)
    return parsed && typeof parsed === 'object' ? (parsed as Record<string, unknown>) : {}
  } catch {
    return {}
  }
}

function extraNumber(message: ChatMessageVO, key: string) {
  const value = Number(messageExtra(message)[key])
  return Number.isFinite(value) && value > 0 ? value : 0
}

function videoPoster(message: ChatMessageVO) {
  const cover = messageExtra(message).cover
  return typeof cover === 'string' && safeMediaUrl(cover) ? cover : undefined
}

function locationInfo(message: ChatMessageVO): ChatLocationExtra {
  const extra = messageExtra(message)
  const lat = Number(extra.lat)
  const lng = Number(extra.lng)
  return {
    lat: Number.isFinite(lat) ? lat : 0,
    lng: Number.isFinite(lng) ? lng : 0,
    name: typeof extra.name === 'string' ? extra.name : '',
    address: typeof extra.address === 'string' ? extra.address : '',
  }
}

function openLocationView(message: ChatMessageVO) {
  locationTarget.value = locationInfo(message)
  locationViewOpen.value = true
}

function openLocationPicker() {
  locationPickerOpen.value = true
}

async function sendLocation(location: ChatLocationExtra) {
  locationPickerOpen.value = false
  nearBottom = true
  try {
    await chat.sendMessage({
      msgType: 'LOCATION',
      content: location.name || location.address || '位置',
      extra: JSON.stringify(location),
    })
    await pinToBottomAfterRender()
  } catch (error) {
    composerError.value = (error as Error).message
  }
}

function markImageBroken(messageId: number) {
  const next = new Set(brokenImageIds.value)
  next.add(messageId)
  brokenImageIds.value = next
}

function clock(value: string) {
  if (!value) return ''
  const date = new Date(value.replace(' ', 'T'))
  if (Number.isNaN(date.getTime())) return value
  return `${String(date.getHours()).padStart(2, '0')}:${String(date.getMinutes()).padStart(2, '0')}`
}

function shortTime(value?: string) {
  if (!value) return ''
  const date = new Date(value.replace(' ', 'T'))
  const now = new Date()
  if (date.toDateString() === now.toDateString()) return clock(value)
  return `${date.getMonth() + 1}/${date.getDate()}`
}

function timeLabel(value: string) {
  const date = new Date(value.replace(' ', 'T'))
  if (Number.isNaN(date.getTime())) return value
  const now = new Date()
  const time = clock(value)
  if (date.toDateString() === now.toDateString()) return time
  const yesterday = new Date(now)
  yesterday.setDate(now.getDate() - 1)
  if (date.toDateString() === yesterday.toDateString()) return `昨天 ${time}`
  if (date.getFullYear() === now.getFullYear()) return `${date.getMonth() + 1}月${date.getDate()}日 ${time}`
  return `${date.getFullYear()}年${date.getMonth() + 1}月${date.getDate()}日 ${time}`
}

const TIME_SEP_GAP = 2 * 60 * 1000

function showTimeSep(index: number) {
  const list = chat.activeMessages
  if (index === 0) return true
  const current = new Date(list[index].createTime.replace(' ', 'T'))
  const previous = new Date(list[index - 1].createTime.replace(' ', 'T'))
  if (Number.isNaN(current.getTime())) return true
  if (current.toDateString() !== previous.toDateString()) return true
  return current.getTime() - previous.getTime() > TIME_SEP_GAP
}

function scrollToBottom() {
  const el = messageList.value
  if (!el) return
  // 使用即时滚动：平滑滚动在连续消息/图片撑高时会被打断，导致停在半路
  el.scrollTop = el.scrollHeight
}

async function pinToBottomAfterRender() {
  await nextTick()
  if (!nearBottom) return
  scrollToBottom()
  // 等一帧，确保气泡、头像等布局完成后再贴底
  requestAnimationFrame(() => {
    if (nearBottom) scrollToBottom()
  })
}

function onScroll() {
  const el = messageList.value
  if (!el) return
  // 仅在接近底部时自动滚动；上翻阅读时不打扰
  if (el.scrollHeight - el.scrollTop - el.clientHeight < 120) {
    nearBottom = true
    if (document.visibilityState === 'visible') {
      const list = chat.activeMessages
      if (list.length) void chat.markRead(list[list.length - 1].id)
    }
  } else {
    nearBottom = false
  }
}

let nearBottom = true
let innerObserver: ResizeObserver | undefined

watch(
  () => chat.activeMessages.length,
  async (length, previous) => {
    // 自己刚发出消息时也强制贴底，避免接管位置后停在旧消息
    if (length > (previous || 0) && nearBottom) await pinToBottomAfterRender()
    if (length === 0 || !nearBottom || document.visibilityState !== 'visible') return
    const last = chat.activeMessages[length - 1]
    if (last && isOwn(last) === false) await chat.markRead(last.id)
  },
)

watch(
  // 乐观消息被服务端消息替换时长度不变，但高度/位置可能变化，需要重新贴底
  () => chat.activeMessages[chat.activeMessages.length - 1]?.id,
  () => {
    if (nearBottom) void pinToBottomAfterRender()
  },
)

watch(
  messageInner,
  (el, previous) => {
    if (previous) innerObserver?.unobserve(previous)
    if (el && innerObserver) innerObserver.observe(el)
  },
  { flush: 'post' },
)

watch(
  () => chat.activeRoomId,
  async (roomId) => {
    if (roomId) mobileRoomOpen.value = true
    nearBottom = true
    await pinToBottomAfterRender()
  },
)

async function openRoom(roomId: number) {
  if (openingRoomId.value !== null) return
  openingRoomId.value = roomId
  try {
    await chat.openRoom(roomId)
    mobileRoomOpen.value = true
    infoOpen.value = false
    nearBottom = true
    await pinToBottomAfterRender()
  } catch {
    await chat.loadRooms()
  } finally {
    openingRoomId.value = null
  }
}

async function onRoomCreated() {
  tab.value = 'rooms'
  nearBottom = true
  await pinToBottomAfterRender()
}

function onInvited() {
  // 邀请通过通知完成，这里只需要刷新成员列表
  if (chat.activeRoomId) void chat.openRoom(chat.activeRoomId).catch(() => undefined)
}

function toggleInfo() {
  infoOpen.value = !infoOpen.value
}

function openMember(member: ChatMemberVO) {
  memberTarget.value = member
  memberOpen.value = true
}

function openMemberByUser(message: ChatMessageVO) {
  const member = chat.activeMembers.find((item) => item.userId === message.senderId)
  if (member) openMember(member)
}

function openImagePreview(message: ChatMessageVO) {
  previewSrc.value = message.content
  previewAlt.value = `来自 ${message.senderNickname || '聊天'} 的图片`
  previewOpen.value = true
}

function openReceipt(message: ChatMessageVO) {
  receiptMessage.value = message
  receiptOpen.value = true
}

function openCardForward(message: ChatMessageVO) {
  if (!message.cardUserId) return
  cardForwardTarget.value = {
    userId: message.cardUserId,
    nickname: message.cardNickname || message.content || '名片',
    username: message.cardUsername || '',
    avatar: message.cardAvatar,
    bio: message.cardBio,
  }
  cardForwardOpen.value = true
}

function onKeydown(event: KeyboardEvent) {
  if (event.key === 'Enter' && !event.shiftKey) {
    event.preventDefault()
    if (!sending.value) void send()
  }
}

async function send() {
  const content = draft.value.trim()
  // 600ms 内重复触发视为双击，避免把同一条消息发送两次
  if (!content || !chat.activeRoomId || sending.value || Date.now() - lastSentAt < 600) return
  sending.value = true
  draft.value = ''
  nearBottom = true
  composerError.value = ''
  pendingDraft.value = content
  try {
    const result = await chat.sendMessage({ msgType: 'TEXT', content })
    lastSentAt = Date.now()
    pendingClientMsgId.value = result.clientMsgId
    pendingRoomId.value = result.roomId
    if (result.mode === 'rest') {
      pendingDraft.value = ''
      pendingClientMsgId.value = ''
    } else {
      if (pendingTimer) window.clearTimeout(pendingTimer)
      pendingTimer = window.setTimeout(() => {
        if (pendingDraft.value) {
          composerError.value = '消息发送超时，请刷新后确认是否已送达'
          pendingDraft.value = ''
          pendingClientMsgId.value = ''
        }
      }, 10000)
    }
    await pinToBottomAfterRender()
  } catch (error) {
    draft.value = content
    pendingDraft.value = ''
    pendingClientMsgId.value = ''
    composerError.value = (error as Error).message
  } finally {
    sending.value = false
  }
}

function pickImage() {
  imageInput.value?.click()
}

async function onImageChange(event: Event) {
  const file = (event.target as HTMLInputElement).files?.[0]
  if (!file) return
  uploadingImage.value = true
  nearBottom = true
  try {
    const uploaded = await uploadFile(file, 'chat', 'chat-image')
    await chat.sendMessage({ msgType: 'IMAGE', content: uploaded.url })
    await pinToBottomAfterRender()
  } catch (error) {
    composerError.value = (error as Error).message
  } finally {
    uploadingImage.value = false
    if (imageInput.value) imageInput.value.value = ''
  }
}

const VIDEO_MAX_SIZE = 100 * 1024 * 1024

function pickVideo() {
  if (!uploadingVideo.value) videoInput.value?.click()
}

async function onVideoChange(event: Event) {
  const input = event.target as HTMLInputElement
  const file = input.files?.[0]
  input.value = ''
  if (!file) return
  if (!file.type.startsWith('video/')) {
    composerError.value = '请选择视频文件'
    return
  }
  if (file.size > VIDEO_MAX_SIZE) {
    composerError.value = '视频不能超过 100MB'
    return
  }
  uploadingVideo.value = true
  composerError.value = ''
  nearBottom = true
  try {
    const meta = await readVideoMeta(file)
    const uploaded = await uploadFile(file, 'chat', 'chat-video')
    let coverUrl = ''
    if (meta.cover) {
      try {
        coverUrl = (await uploadFile(meta.cover, 'chat', 'chat-video-cover')).url
      } catch {
        // 封面提取失败不影响视频发送
      }
    }
    await chat.sendMessage({
      msgType: 'VIDEO',
      content: uploaded.url,
      extra: JSON.stringify({
        duration: Math.max(1, Math.round(meta.duration)),
        cover: coverUrl,
        width: meta.width,
        height: meta.height,
        size: file.size,
      }),
    })
    await pinToBottomAfterRender()
  } catch (error) {
    composerError.value = (error as Error).message
  } finally {
    uploadingVideo.value = false
  }
}

/**
 * 读取视频时长与尺寸，并截取一帧作为封面（失败时封面可省略）。
 */
function readVideoMeta(file: File): Promise<{ duration: number; width: number; height: number; cover?: File }> {
  return new Promise((resolve, reject) => {
    const objectUrl = URL.createObjectURL(file)
    const video = document.createElement('video')
    let settled = false
    let fallbackTimer: number | undefined
    video.preload = 'auto'
    video.muted = true
    video.playsInline = true
    video.src = objectUrl

    const cleanup = () => {
      if (fallbackTimer) window.clearTimeout(fallbackTimer)
      URL.revokeObjectURL(objectUrl)
      video.removeAttribute('src')
      video.load()
    }
    const done = (result: { duration: number; width: number; height: number; cover?: File }) => {
      if (settled) return
      settled = true
      cleanup()
      resolve(result)
    }
    const fail = () => {
      if (settled) return
      settled = true
      cleanup()
      reject(new Error('无法读取视频信息'))
    }

    video.onerror = fail
    video.onloadedmetadata = () => {
      const duration = Number.isFinite(video.duration) ? video.duration : 0
      const width = video.videoWidth || 0
      const height = video.videoHeight || 0
      const grabFrame = async () => {
        try {
          if (!width || !height) {
            done({ duration, width, height })
            return
          }
          const canvas = document.createElement('canvas')
          const scale = Math.min(1, 480 / Math.max(width, height))
          canvas.width = Math.max(1, Math.round(width * scale))
          canvas.height = Math.max(1, Math.round(height * scale))
          const context = canvas.getContext('2d')
          if (!context) {
            done({ duration, width, height })
            return
          }
          context.drawImage(video, 0, 0, canvas.width, canvas.height)
          const blob = await new Promise<Blob | null>((resolveBlob) => canvas.toBlob(resolveBlob, 'image/jpeg', 0.82))
          done({
            duration,
            width,
            height,
            cover: blob ? new File([blob], `video-cover-${Date.now()}.jpg`, { type: 'image/jpeg' }) : undefined,
          })
        } catch {
          done({ duration, width, height })
        }
      }
      if (duration > 0.2) {
        video.onseeked = () => {
          void grabFrame()
        }
        try {
          video.currentTime = Math.min(0.5, duration / 2)
        } catch {
          void grabFrame()
        }
        fallbackTimer = window.setTimeout(() => {
          void grabFrame()
        }, 1500)
      } else {
        void grabFrame()
      }
    }
    window.setTimeout(() => {
      if (!video.readyState) fail()
    }, 10000)
  })
}

async function toggleRecording() {
  if (recording.value) {
    finishRecording()
    return
  }
  await startRecording()
}

async function startRecording() {
  if (recording.value || uploadingVoice.value) return
  composerError.value = ''
  if (!navigator.mediaDevices?.getUserMedia || typeof MediaRecorder === 'undefined') {
    composerError.value = '当前浏览器不支持录音'
    return
  }
  try {
    const stream = await navigator.mediaDevices.getUserMedia({ audio: true })
    recordStream = stream
    const mimeType = ['audio/webm;codecs=opus', 'audio/webm', 'audio/mp4', 'audio/ogg;codecs=opus']
      .find((type) => MediaRecorder.isTypeSupported(type))
    const recorder = mimeType ? new MediaRecorder(stream, { mimeType }) : new MediaRecorder(stream)
    mediaRecorder = recorder
    recordChunks = []
    recordCancelled = false
    recorder.ondataavailable = (event) => {
      if (event.data.size > 0) recordChunks.push(event.data)
    }
    recorder.onstop = () => {
      void finalizeRecording(recorder.mimeType)
    }
    recorder.start()
    recordStartedAt = Date.now()
    recordSeconds.value = 0
    recording.value = true
    nearBottom = true
    recordTimer = window.setInterval(() => {
      recordSeconds.value = Math.floor((Date.now() - recordStartedAt) / 1000)
      if (recordSeconds.value >= 60) finishRecording()
    }, 250)
  } catch {
    releaseRecordingStream()
    composerError.value = '无法访问麦克风，请检查浏览器权限（需 HTTPS 或 localhost）'
  }
}

function finishRecording() {
  if (!recording.value || !mediaRecorder) return
  recording.value = false
  stopRecordTimer()
  mediaRecorder.stop()
}

function cancelRecording() {
  if (!recording.value) return
  recordCancelled = true
  recording.value = false
  stopRecordTimer()
  mediaRecorder?.stop()
}

async function finalizeRecording(mimeType: string) {
  const elapsedDuration = Math.max(1, Math.round((Date.now() - recordStartedAt) / 1000))
  const cancelled = recordCancelled
  const chunks = recordChunks
  recordChunks = []
  releaseRecordingStream()
  mediaRecorder = null
  if (cancelled || chunks.length === 0) return
  const rawBlob = new Blob(chunks, { type: mimeType || 'audio/webm' })
  if (!rawBlob.size) return
  uploadingVoice.value = true
  nearBottom = true
  try {
    // 浏览器录音常见为 WebM/Opus，iOS Safari 兼容性差；统一转成 WAV 后再上传
    const converted = await convertToWav(rawBlob).catch(() => null)
    const uploadBlob = converted?.blob ?? rawBlob
    const duration = converted ? Math.max(1, Math.round(converted.duration)) : elapsedDuration
    const type = uploadBlob.type || rawBlob.type || mimeType || 'audio/webm'
    const extension = type.includes('wav') ? 'wav'
      : type.includes('mp4') ? 'm4a'
        : type.includes('ogg') ? 'ogg'
          : 'webm'
    const file = new File([uploadBlob], `voice-${Date.now()}.${extension}`, { type })
    const uploaded = await uploadFile(file, 'chat', 'chat-voice')
    await chat.sendMessage({
      msgType: 'VOICE',
      content: uploaded.url,
      extra: JSON.stringify({ duration, size: uploadBlob.size }),
    })
    await pinToBottomAfterRender()
  } catch (error) {
    composerError.value = (error as Error).message
  } finally {
    uploadingVoice.value = false
  }
}

/**
 * 将浏览器录音解码后转成 16kHz 单声道 PCM WAV。
 * WAV 在 iOS Safari、Android、桌面浏览器上都能稳定播放。
 */
async function convertToWav(blob: Blob): Promise<{ blob: Blob; duration: number }> {
  const AudioContextClass = window.AudioContext || (window as any).webkitAudioContext
  if (!AudioContextClass) throw new Error('浏览器不支持音频转换')
  const context: AudioContext = new AudioContextClass()
  try {
    const decoded = await context.decodeAudioData(await blob.arrayBuffer())
    const pcm = downsampleToPcm16(decoded, 16000)
    return {
      blob: new Blob([createWavHeader(pcm.byteLength, 16000), pcm], { type: 'audio/wav' }),
      duration: decoded.duration,
    }
  } finally {
    void context.close?.()
  }
}

function downsampleToPcm16(buffer: AudioBuffer, sampleRate: number): ArrayBuffer {
  const channels = buffer.numberOfChannels
  const length = Math.max(1, Math.floor(buffer.duration * sampleRate))
  const result = new Int16Array(length)
  const channelData: Float32Array[] = []
  for (let channel = 0; channel < channels; channel++) {
    channelData.push(buffer.getChannelData(channel))
  }
  const ratio = buffer.sampleRate / sampleRate
  for (let i = 0; i < length; i++) {
    const position = i * ratio
    const index = Math.floor(position)
    const fraction = position - index
    let sample = 0
    for (let channel = 0; channel < channels; channel++) {
      const data = channelData[channel]
      const current = data[Math.min(index, data.length - 1)] || 0
      const next = data[Math.min(index + 1, data.length - 1)] || 0
      sample += current + (next - current) * fraction
    }
    sample /= channels
    const clamped = Math.max(-1, Math.min(1, sample))
    result[i] = clamped < 0 ? clamped * 0x8000 : clamped * 0x7fff
  }
  return result.buffer
}

function createWavHeader(dataLength: number, sampleRate: number): ArrayBuffer {
  const header = new ArrayBuffer(44)
  const view = new DataView(header)
  const writeString = (offset: number, value: string) => {
    for (let i = 0; i < value.length; i++) {
      view.setUint8(offset + i, value.charCodeAt(i))
    }
  }
  writeString(0, 'RIFF')
  view.setUint32(4, 36 + dataLength, true)
  writeString(8, 'WAVE')
  writeString(12, 'fmt ')
  view.setUint32(16, 16, true)
  view.setUint16(20, 1, true)
  view.setUint16(22, 1, true)
  view.setUint32(24, sampleRate, true)
  view.setUint32(28, sampleRate * 2, true)
  view.setUint16(32, 2, true)
  view.setUint16(34, 16, true)
  writeString(36, 'data')
  view.setUint32(40, dataLength, true)
  return header
}

function stopRecordTimer() {
  if (recordTimer) {
    window.clearInterval(recordTimer)
    recordTimer = undefined
  }
}

function releaseRecordingStream() {
  recordStream?.getTracks().forEach((track) => track.stop())
  recordStream = null
}

function formatClock(seconds: number) {
  const value = Math.max(0, Math.round(seconds))
  return `${String(Math.floor(value / 60)).padStart(2, '0')}:${String(value % 60).padStart(2, '0')}`
}

function switchFriends() {
  tab.value = 'friends'
  void loadFriends()
}

async function loadFriends() {
  const [friendList, requestList] = await Promise.all([listFriends(), listFriendRequests()])
  friends.value = friendList
  requests.value = requestList
}

async function searchFriend() {
  const keyword = friendKeyword.value.trim()
  if (!keyword) return
  friendSearching.value = true
  friendError.value = ''
  try {
    searchResults.value = await searchUsers(keyword)
    if (searchResults.value.length === 0) friendError.value = '没有找到匹配的用户'
  } catch (error) {
    friendError.value = (error as Error).message
  } finally {
    friendSearching.value = false
  }
}

async function addFriend(user: UserSearchVO) {
  const key = `add-${user.userId}`
  if (friendBusy.value) return
  friendBusy.value = key
  try {
    await sendFriendRequest(user.username || String(user.userId))
    user.relationStatus = 'PENDING_OUT'
    await loadFriends()
  } catch (error) {
    friendError.value = (error as Error).message
  } finally {
    friendBusy.value = ''
  }
}

async function acceptFriend(request: FriendRequestVO) {
  if (friendBusy.value) return
  friendBusy.value = `accept-${request.id}`
  try {
    await acceptFriendRequest(request.id)
    await loadFriends()
    searchResults.value = []
  } finally {
    friendBusy.value = ''
  }
}

async function rejectFriend(request: FriendRequestVO) {
  if (friendBusy.value) return
  friendBusy.value = `reject-${request.id}`
  try {
    await rejectFriendRequest(request.id)
    await loadFriends()
  } finally {
    friendBusy.value = ''
  }
}

async function startPrivate(userId: number) {
  if (friendBusy.value) return
  friendBusy.value = `private-${userId}`
  try {
    await chat.startPrivate(userId)
    tab.value = 'rooms'
    nearBottom = true
    await pinToBottomAfterRender()
  } finally {
    friendBusy.value = ''
  }
}

function relationLabel(status: UserSearchVO['relationStatus']) {
  if (status === 'FRIEND') return '已是好友'
  if (status === 'PENDING_OUT') return '已发送'
  if (status === 'PENDING_IN') return '待处理'
  if (status === 'SELF') return '自己'
  return ''
}

async function handleRouteRoom() {
  const raw = route.query.room
  const value = Array.isArray(raw) ? raw[0] : raw
  const roomId = value ? Number(value) : 0
  if (!roomId) return
  if (!chat.rooms.some((room) => room.id === roomId)) {
    await chat.loadRooms()
  }
  await openRoom(roomId)
}

onMounted(async () => {
  chat.init()
  document.addEventListener('visibilitychange', onVisibilityChange)
  innerObserver = new ResizeObserver(() => {
    if (nearBottom) scrollToBottom()
  })
  if (messageInner.value) innerObserver.observe(messageInner.value)
  offRealtimeError = realtime.on('ERROR', (data) => {
    const payload = data as { message?: string } | null
    composerError.value = payload?.message || '消息发送失败'
    if (pendingClientMsgId.value) {
      chat.removeMessage(pendingRoomId.value, pendingClientMsgId.value)
      pendingClientMsgId.value = ''
    }
    if (pendingDraft.value) {
      draft.value = pendingDraft.value
      pendingDraft.value = ''
    }
    if (pendingTimer) {
      window.clearTimeout(pendingTimer)
      pendingTimer = undefined
    }
  })
  offAck = realtime.on('CHAT_ACK', () => {
    pendingDraft.value = ''
    pendingClientMsgId.value = ''
    if (pendingTimer) {
      window.clearTimeout(pendingTimer)
      pendingTimer = undefined
    }
  })
  await chat.loadRooms()
  await handleRouteRoom()
  if (chat.activeRoomId) {
    mobileRoomOpen.value = true
    nearBottom = true
    await pinToBottomAfterRender()
  }
  await loadFriends()
})

watch(
  () => route.query.room,
  () => {
    void handleRouteRoom()
  },
)

function onVisibilityChange() {
  if (document.visibilityState !== 'visible' || !nearBottom) return
  const list = chat.activeMessages
  if (list.length) void chat.markRead(list[list.length - 1].id)
}

onBeforeUnmount(() => {
  offRealtimeError?.()
  offAck?.()
  if (pendingTimer) window.clearTimeout(pendingTimer)
  stopRecordTimer()
  if (mediaRecorder && mediaRecorder.state !== 'inactive') {
    recordCancelled = true
    mediaRecorder.stop()
  }
  releaseRecordingStream()
  innerObserver?.disconnect()
  innerObserver = undefined
  document.removeEventListener('visibilitychange', onVisibilityChange)
})
</script>

<style scoped>
.chat-page {
  height: calc(100vh - 76px);
  padding: 0 clamp(0px, 2vw, 24px);
}
.chat-shell {
  position: relative;
  display: grid;
  grid-template-columns: 330px minmax(0, 1fr);
  height: 100%;
  max-width: 1560px;
  margin: 0 auto;
  border-left: 1px solid rgb(var(--paper-rgb) / 0.1);
  border-right: 1px solid rgb(var(--paper-rgb) / 0.1);
}
.sidebar {
  display: flex;
  min-height: 0;
  flex-direction: column;
  border-right: 1px solid rgb(var(--paper-rgb) / 0.1);
  background: rgb(var(--surface-2-rgb));
}
.sidebar-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  padding: 22px 20px 14px;
}
.sidebar-head h1 {
  margin: 6px 0 0;
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 28px;
  font-weight: 600;
  letter-spacing: -0.04em;
}
.new-group {
  display: grid;
  place-items: center;
  width: 34px;
  height: 34px;
  color: rgb(var(--on-acid-rgb));
  background: rgb(var(--acid-rgb));
  transition: transform 0.2s;
}
.new-group:hover {
  transform: rotate(90deg);
}
.sidebar-tabs {
  display: flex;
  border-top: 1px solid rgb(var(--paper-rgb) / 0.08);
  border-bottom: 1px solid rgb(var(--paper-rgb) / 0.08);
}
.sidebar-tabs button {
  flex: 1;
  padding: 11px 6px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.16em;
  color: rgb(var(--paper-rgb) / 0.4);
  border-bottom: 1px solid transparent;
}
.sidebar-tabs button.active {
  color: rgb(var(--acid-rgb));
  border-bottom-color: rgb(var(--acid-rgb));
}
.sidebar-tabs span {
  display: inline-grid;
  place-items: center;
  min-width: 14px;
  height: 14px;
  margin-left: 4px;
  padding: 0 3px;
  border-radius: 999px;
  background: rgb(var(--acid-rgb));
  color: rgb(var(--on-acid-rgb));
  font-size: 8px;
}
.sidebar-body {
  min-height: 0;
  flex: 1;
  overflow-y: auto;
  padding: 12px 10px 20px;
}
.search {
  width: 100%;
  height: 36px;
  padding: 0 11px;
  background: rgb(var(--paper-rgb) / 0.04);
  border: 1px solid rgb(var(--paper-rgb) / 0.1);
  color: rgb(var(--paper-rgb));
  font-size: 12px;
  outline: none;
  margin-bottom: 10px;
}
.search:focus {
  border-color: rgb(var(--acid-rgb) / 0.45);
}
.sidebar-empty {
  padding: 20px 12px;
  text-align: center;
  font-size: 11px;
  line-height: 1.7;
  color: rgb(var(--paper-rgb) / 0.32);
}
.room-item {
  display: flex;
  gap: 12px;
  width: 100%;
  padding: 11px 10px;
  text-align: left;
  border-left: 2px solid transparent;
  transition: background 0.2s, border-color 0.2s;
}
.room-item:hover {
  background: rgb(var(--paper-rgb) / 0.03);
}
.room-item.active {
  background: rgb(var(--acid-rgb) / 0.05);
  border-left-color: rgb(var(--acid-rgb));
}
.room-main {
  min-width: 0;
  flex: 1;
}
.room-title {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: 8px;
}
.room-title strong {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 13px;
  font-weight: 600;
}
.room-title time {
  flex: none;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 8px;
  color: rgb(var(--paper-rgb) / 0.25);
}
.room-sub {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  margin-top: 3px;
}
.room-sub > span:first-child {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: 11px;
  color: rgb(var(--paper-rgb) / 0.38);
}
.unread {
  flex: none;
  display: grid;
  place-items: center;
  min-width: 17px;
  height: 17px;
  padding: 0 4px;
  border-radius: 999px;
  background: rgb(var(--acid-rgb));
  color: rgb(var(--on-acid-rgb));
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 8px;
  font-weight: 600;
}
.sidebar-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 10px 16px;
  border-top: 1px solid rgb(var(--paper-rgb) / 0.08);
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 8px;
  letter-spacing: 0.12em;
}
.conn {
  color: rgb(var(--paper-rgb) / 0.3);
}
.conn.connected {
  color: rgb(var(--acid-rgb));
}
.conn.connecting {
  color: rgb(var(--ember-rgb));
}
.user-mini {
  color: rgb(var(--paper-rgb) / 0.35);
}
.friends-panel {
  padding-top: 14px;
}
.add-friend {
  display: flex;
  gap: 6px;
  margin-bottom: 8px;
}
.add-friend .search {
  margin-bottom: 0;
}
.add-friend button {
  flex: none;
  padding: 0 12px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.08em;
  color: rgb(var(--on-acid-rgb));
  background: rgb(var(--acid-rgb));
}
.friend-error {
  margin: 0 4px 10px;
  font-size: 10px;
  color: rgb(var(--ember-rgb));
}
.search-results,
.request-block {
  margin-bottom: 14px;
  padding-bottom: 10px;
  border-bottom: 1px solid rgb(var(--paper-rgb) / 0.08);
}
.search-user,
.request-item,
.friend-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 7px 4px;
}
.search-user div,
.request-item div,
.friend-item div {
  min-width: 0;
  flex: 1;
}
.search-user strong,
.request-item strong,
.friend-item strong {
  display: block;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: 12px;
  font-weight: 500;
}
.search-user div span,
.request-item div span,
.friend-item div span {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 8px;
  color: rgb(var(--paper-rgb) / 0.3);
}
.mini-btn {
  flex: none;
  padding: 4px 8px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 8px;
  letter-spacing: 0.06em;
  color: rgb(var(--on-acid-rgb));
  background: rgb(var(--acid-rgb));
}
.mini-btn.ghost {
  background: transparent;
  color: rgb(var(--paper-rgb) / 0.45);
  border: 1px solid rgb(var(--paper-rgb) / 0.15);
}
.mini-btn:disabled,
.room-item:disabled {
  opacity: 0.5;
  cursor: wait;
}
.spin {
  animation: spin 0.8s linear infinite;
}
@keyframes spin {
  to {
    transform: rotate(360deg);
  }
}
.relation {
  flex: none;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 8px;
  color: rgb(var(--paper-rgb) / 0.3);
}
.block-label {
  margin: 10px 4px 6px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 8px;
  letter-spacing: 0.18em;
  color: rgb(var(--paper-rgb) / 0.28);
}
.conversation {
  display: flex;
  min-width: 0;
  min-height: 0;
  flex-direction: column;
  background:
    radial-gradient(circle at 20% 10%, rgb(var(--acid-rgb) / 0.035), transparent 40%),
    radial-gradient(circle at 85% 80%, rgb(96 132 255 / 0.03), transparent 45%),
    rgb(var(--ink-rgb));
}
.conv-head {
  display: flex;
  align-items: center;
  gap: 12px;
  height: 62px;
  padding: 0 18px;
  border-bottom: 1px solid rgb(var(--paper-rgb) / 0.1);
  background: rgb(var(--ink-rgb) / 0.7);
  backdrop-filter: blur(12px);
}
.conv-identity {
  display: flex;
  align-items: center;
  gap: 11px;
  min-width: 0;
  flex: 1;
  text-align: left;
}
.conv-identity div {
  min-width: 0;
}
.conv-identity strong {
  display: block;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 15px;
}
.conv-identity div span {
  display: block;
  margin-top: 1px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 8px;
  letter-spacing: 0.08em;
  color: rgb(var(--paper-rgb) / 0.32);
}
.conv-actions {
  display: flex;
  align-items: center;
  gap: 14px;
}
.conv-actions button {
  color: rgb(var(--paper-rgb) / 0.45);
}
.conv-actions button:hover {
  color: rgb(var(--acid-rgb));
}
.net-dot {
  width: 6px;
  height: 6px;
  border-radius: 999px;
  background: rgb(var(--paper-rgb) / 0.2);
}
.net-dot.connected {
  background: rgb(var(--acid-rgb));
  box-shadow: 0 0 8px rgb(var(--acid-rgb) / 0.8);
}
.net-dot.connecting {
  background: rgb(var(--ember-rgb));
}
.mobile-back {
  display: none;
  color: rgb(var(--paper-rgb) / 0.5);
}
.messages {
  min-height: 0;
  flex: 1;
  overflow-y: auto;
  overscroll-behavior: contain;
}
.messages-inner {
  padding: 22px clamp(16px, 4vw, 40px) 30px;
}
.load-more {
  display: block;
  margin: 0 auto 18px;
  padding: 5px 12px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 8px;
  letter-spacing: 0.1em;
  color: rgb(var(--paper-rgb) / 0.35);
  border: 1px solid rgb(var(--paper-rgb) / 0.12);
}
.load-more:hover {
  color: rgb(var(--acid-rgb));
  border-color: rgb(var(--acid-rgb) / 0.35);
}
.time-sep {
  display: flex;
  justify-content: center;
  margin: 18px 0 10px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  letter-spacing: 0.04em;
  color: rgb(var(--paper-rgb) / 0.4);
}
.system-msg {
  display: flex;
  justify-content: center;
  margin: 12px 0;
}
.system-msg span {
  padding: 4px 11px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 8px;
  letter-spacing: 0.06em;
  color: rgb(var(--paper-rgb) / 0.48);
  border: 1px solid rgb(var(--paper-rgb) / 0.12);
  background: rgb(var(--paper-rgb) / 0.03);
}
.message-row {
  display: flex;
  width: 100%;
  align-items: flex-start;
  gap: 10px;
  margin: 12px 0;
}
.message-row.own {
  flex-direction: row-reverse;
}
.msg-avatar {
  flex: none;
  margin-top: 2px;
}
.message-row.has-meta .msg-avatar {
  margin-top: 18px;
}
.msg-body {
  display: flex;
  min-width: 0;
  flex-direction: column;
  align-items: flex-start;
  max-width: min(72%, 620px);
}
.message-row.own .msg-body {
  align-items: flex-end;
}
.msg-meta {
  display: flex;
  align-items: baseline;
  gap: 8px;
  margin: 0 0 4px 3px;
}
.msg-meta strong {
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 11px;
  font-weight: 600;
  color: rgb(var(--paper-rgb) / 0.65);
}
.bubble {
  position: relative;
  padding: 10px 13px;
  background: rgb(var(--paper-rgb) / 0.055);
  border: 1px solid rgb(var(--paper-rgb) / 0.08);
  color: rgb(var(--paper-rgb) / 0.8);
}
.bubble p {
  margin: 0;
  white-space: pre-wrap;
  word-break: break-word;
  font-size: 13px;
  line-height: 1.7;
}
.message-row.own .bubble {
  background: rgb(var(--acid-rgb) / 0.09);
  border-color: rgb(var(--acid-rgb) / 0.22);
  color: rgb(var(--paper-rgb) / 0.88);
}
.image-bubble {
  padding: 3px;
  background: rgb(var(--paper-rgb) / 0.05);
}
.image-trigger {
  display: block;
  padding: 0;
  border: 0;
  background: transparent;
  cursor: zoom-in;
}
.image-bubble img {
  display: block;
  min-width: 120px;
  min-height: 80px;
  max-width: 320px;
  max-height: 260px;
  object-fit: cover;
}
.invalid-image {
  margin: 0;
  padding: 14px 18px;
  font-size: 12px;
  color: rgb(var(--ember-rgb));
}
.voice-bubble {
  padding: 8px 11px;
}
.video-bubble {
  max-width: min(360px, 62vw);
  padding: 3px;
  background: rgb(var(--paper-rgb) / 0.05);
}
.video-bubble video {
  display: block;
  width: 100%;
  max-width: 340px;
  max-height: 300px;
  background: #000;
}
.location-bubble {
  display: flex;
  max-width: 310px;
  align-items: center;
  gap: 10px;
  padding: 9px 11px;
  text-align: left;
  color: inherit;
  font: inherit;
  cursor: pointer;
  transition: border-color 0.2s, background 0.2s;
}
.location-bubble:hover {
  border-color: rgb(var(--acid-rgb) / 0.45);
  background: rgb(var(--acid-rgb) / 0.05);
}
.location-pin {
  display: grid;
  width: 32px;
  height: 32px;
  flex: none;
  place-items: center;
  border-radius: 999px;
  background: rgb(var(--acid-rgb) / 0.16);
  color: rgb(var(--acid-rgb));
}
.location-info {
  display: flex;
  min-width: 0;
  flex: 1;
  flex-direction: column;
  gap: 2px;
}
.location-info strong {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 12px;
  font-weight: 600;
}
.location-info small {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: 10px;
  color: rgb(var(--paper-rgb) / 0.42);
}
.location-arrow {
  flex: none;
  color: rgb(var(--paper-rgb) / 0.3);
}
.article-card {
  display: flex;
  align-items: center;
  gap: 12px;
  max-width: 380px;
  padding: 10px;
  border: 1px solid rgb(var(--paper-rgb) / 0.12);
  background: rgb(var(--paper-rgb) / 0.035);
  transition: border-color 0.2s, background 0.2s;
}
.article-card:hover {
  border-color: rgb(var(--acid-rgb) / 0.4);
  background: rgb(var(--acid-rgb) / 0.04);
}
.article-card img {
  width: 78px;
  height: 62px;
  flex: none;
  object-fit: cover;
}
.article-card div {
  min-width: 0;
  flex: 1;
}
.article-label {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 7px;
  letter-spacing: 0.14em;
  color: rgb(var(--acid-rgb) / 0.7);
}
.article-card strong {
  display: block;
  margin-top: 3px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 13px;
}
.article-card p {
  margin: 3px 0 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: 10px;
  color: rgb(var(--paper-rgb) / 0.35);
}
.article-arrow {
  flex: none;
  color: rgb(var(--paper-rgb) / 0.3);
}
/* 名片气泡：档案卡样式 */
.profile-card-wrap {
  display: inline-flex;
  flex-direction: column;
  gap: 6px;
  max-width: 340px;
}
.profile-card {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px;
  border: 1px solid rgb(var(--paper-rgb) / 0.16);
  background: linear-gradient(135deg, rgb(var(--paper-rgb) / 0.06), rgb(var(--paper-rgb) / 0.02));
  transition: border-color 0.2s, background 0.2s;
}
.profile-card:hover {
  border-color: rgb(var(--acid-rgb) / 0.45);
  background: rgb(var(--acid-rgb) / 0.04);
}
.profile-card-main {
  display: flex;
  min-width: 0;
  flex: 1;
  flex-direction: column;
  gap: 2px;
}
.profile-card-label {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 7px;
  letter-spacing: 0.14em;
  color: rgb(var(--acid-rgb) / 0.7);
}
.profile-card strong {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 14px;
}
.profile-card-handle {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  color: rgb(var(--paper-rgb) / 0.38);
}
.profile-card-bio {
  margin: 2px 0 0;
  overflow: hidden;
  display: -webkit-box;
  -webkit-line-clamp: 1;
  -webkit-box-orient: vertical;
  font-size: 10px;
  color: rgb(var(--paper-rgb) / 0.35);
}
.profile-card-arrow {
  flex: none;
  color: rgb(var(--paper-rgb) / 0.3);
}
.profile-card-forward {
  display: inline-flex;
  align-items: center;
  align-self: flex-end;
  gap: 4px;
  padding: 4px 10px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.08em;
  color: rgb(var(--paper-rgb) / 0.5);
  border: 1px solid rgb(var(--paper-rgb) / 0.14);
  transition: color 0.2s, border-color 0.2s;
}
.profile-card-forward:hover {
  color: rgb(var(--acid-rgb));
  border-color: rgb(var(--acid-rgb) / 0.4);
}
.profile-card-forward:disabled {
  opacity: 0.4;
  cursor: default;
}
.own-meta {
  display: flex;
  justify-content: flex-end;
  margin-top: 3px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 8px;
  color: rgb(var(--paper-rgb) / 0.25);
}
.own-meta button {
  display: inline-flex;
  align-items: center;
  gap: 3px;
  color: rgb(var(--acid-rgb) / 0.65);
}
.own-meta button:hover {
  color: rgb(var(--acid-rgb));
}
.composer {
  border-top: 1px solid rgb(var(--paper-rgb) / 0.1);
  padding: 12px clamp(16px, 4vw, 40px) 16px;
  background: rgb(var(--ink-rgb) / 0.6);
}
.offline-tip {
  max-width: 900px;
  margin: 0 auto 6px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 8px;
  letter-spacing: 0.08em;
  color: rgb(var(--ember-rgb));
}
.composer-error {
  max-width: 900px;
  margin: 0 auto 6px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  color: rgb(var(--ember-rgb));
}
.recording-bar {
  display: flex;
  align-items: center;
  gap: 10px;
  max-width: 900px;
  margin: 0 auto 8px;
  padding: 9px 12px;
  border: 1px solid rgb(var(--ember-rgb) / 0.42);
  background: rgb(var(--ember-rgb) / 0.06);
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.04em;
  color: rgb(var(--paper-rgb) / 0.62);
}
.rec-dot {
  width: 8px;
  height: 8px;
  flex: none;
  border-radius: 999px;
  background: rgb(var(--ember-rgb));
  animation: rec-pulse 1s ease-in-out infinite;
}
.rec-time {
  flex: none;
  color: rgb(var(--ember-rgb));
}
.rec-hint {
  flex: 1;
}
.recording-bar button {
  flex: none;
  padding: 5px 9px;
  font-family: inherit;
  font-size: 8px;
  letter-spacing: 0.06em;
}
.rec-cancel {
  border: 1px solid rgb(var(--paper-rgb) / 0.2);
  color: rgb(var(--paper-rgb) / 0.55);
}
.rec-send {
  background: rgb(var(--acid-rgb));
  color: rgb(var(--on-acid-rgb));
}
@keyframes rec-pulse {
  0%,
  100% {
    opacity: 1;
  }
  50% {
    opacity: 0.3;
  }
}
.composer-box {
  display: flex;
  align-items: flex-end;
  gap: 10px;
  max-width: 900px;
  margin: 0 auto;
  padding: 8px 10px;
  border: 1px solid rgb(var(--paper-rgb) / 0.14);
  background: rgb(var(--paper-rgb) / 0.03);
}
.composer-box:focus-within {
  border-color: rgb(var(--acid-rgb) / 0.45);
}
.composer-box textarea {
  min-height: 34px;
  max-height: 140px;
  flex: 1;
  resize: none;
  background: transparent;
  border: 0;
  padding: 7px 4px;
  color: rgb(var(--paper-rgb));
  font-size: 13px;
  line-height: 1.6;
  outline: none;
}
.composer-actions {
  display: flex;
  align-items: center;
  gap: 8px;
}
.composer-actions button {
  display: grid;
  place-items: center;
  width: 34px;
  height: 34px;
  color: rgb(var(--paper-rgb) / 0.45);
  transition: color 0.2s, background 0.2s;
}
.composer-actions button:hover {
  color: rgb(var(--acid-rgb));
}
.composer-actions .send-btn {
  color: rgb(var(--on-acid-rgb));
  background: rgb(var(--acid-rgb));
}
.composer-actions .send-btn:disabled {
  opacity: 0.3;
}
.hidden-input {
  display: none;
}
.conv-empty {
  display: flex;
  flex: 1;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 40px;
  text-align: center;
}
.empty-actions {
  display: flex;
  gap: 10px;
  margin-top: 28px;
}
.info-mask {
  position: absolute;
  inset: 0;
  z-index: 4;
  background: rgb(var(--scrim-rgb) / 0.32);
  backdrop-filter: blur(2px);
}
.fade-enter-active,
.fade-leave-active {
  transition: opacity 0.2s ease;
}
.fade-enter-from,
.fade-leave-to {
  opacity: 0;
}
.info-drawer {
  position: absolute;
  top: 0;
  right: 0;
  z-index: 5;
  display: flex;
  width: 330px;
  height: 100%;
  flex-direction: column;
  overflow-y: auto;
  border-left: 1px solid rgb(var(--paper-rgb) / 0.14);
  background: rgb(var(--surface-2-rgb));
  box-shadow: -20px 0 60px rgb(0 0 0 / 0.25);
}
.info-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 18px 18px 10px;
}
.info-head button {
  color: rgb(var(--paper-rgb) / 0.4);
}
.info-hero {
  padding: 8px 18px 20px;
  text-align: center;
  border-bottom: 1px solid rgb(var(--paper-rgb) / 0.1);
}
.info-hero :deep(.chat-avatar) {
  margin: 0 auto 12px;
}
.info-hero h3 {
  margin: 0;
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 20px;
}
.info-hero p {
  margin: 4px 0 0;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  color: rgb(var(--paper-rgb) / 0.3);
}
.notice-box {
  padding: 14px 18px;
  border-bottom: 1px solid rgb(var(--paper-rgb) / 0.08);
}
.notice-box p:last-child {
  margin: 0;
  font-size: 11px;
  line-height: 1.7;
  color: rgb(var(--paper-rgb) / 0.5);
}
.members-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 10px 18px 0;
}
.invite-btn {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 8px;
  letter-spacing: 0.08em;
  color: rgb(var(--acid-rgb));
}
.member-list {
  padding: 4px 8px 10px;
}
.member {
  display: flex;
  align-items: center;
  gap: 10px;
  width: 100%;
  padding: 7px 10px;
  text-align: left;
}
.member:hover {
  background: rgb(var(--paper-rgb) / 0.035);
}
.member div {
  min-width: 0;
  flex: 1;
}
.member strong {
  display: block;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: 12px;
  font-weight: 500;
}
.member div span {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 8px;
  color: rgb(var(--paper-rgb) / 0.3);
}
.member .owner-dot {
  padding: 2px 5px;
  font-size: 7px;
  letter-spacing: 0.08em;
  color: rgb(var(--acid-rgb));
  border: 1px solid rgb(var(--acid-rgb) / 0.35);
}
.read-tip {
  margin: auto 18px 22px;
  padding-top: 14px;
  border-top: 1px solid rgb(var(--paper-rgb) / 0.08);
  font-size: 10px;
  line-height: 1.7;
  color: rgb(var(--paper-rgb) / 0.28);
}
.drawer-enter-active,
.drawer-leave-active {
  transition: transform 0.25s cubic-bezier(0.16, 1, 0.3, 1), opacity 0.25s;
}
.drawer-enter-from,
.drawer-leave-to {
  transform: translateX(24px);
  opacity: 0;
}
@media (max-width: 1100px) {
  .chat-shell {
    grid-template-columns: 280px minmax(0, 1fr);
  }
}
@media (max-width: 760px) {
  .chat-page {
    height: calc(100vh - 76px);
    padding: 0;
  }
  .chat-shell {
    grid-template-columns: 1fr;
  }
  .sidebar {
    border-right: 0;
  }
  .sidebar.mobile-hide {
    display: none;
  }
  .conversation {
    display: none;
  }
  .chat-shell:has(.sidebar.mobile-hide) .conversation {
    display: flex;
  }
  .mobile-back {
    display: grid;
    place-items: center;
  }
  .msg-body {
    max-width: 82%;
  }
  .info-drawer {
    width: 100%;
  }
  .conv-empty {
    display: none;
  }
}
</style>
