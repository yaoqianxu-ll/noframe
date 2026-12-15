<template>
  <Teleport to="body">
    <Transition name="fade">
      <div v-if="open" class="mask" @click.self="emit('close')">
        <div class="dialog">
          <header>
            <div>
              <p class="eyebrow">{{ article ? 'SHARE ARTICLE' : 'SHARE TO ROOM' }}</p>
              <h3>{{ article ? '分享这篇文章' : '选择要分享的文章' }}</h3>
            </div>
            <button aria-label="关闭" @click="emit('close')">✕</button>
          </header>

          <div v-if="article" class="article-preview">
            <img v-if="article.cover" :src="article.cover" alt="" />
            <div>
              <strong>{{ article.title }}</strong>
              <p>{{ article.summary || article.subtitle || '' }}</p>
            </div>
          </div>

          <template v-if="article">
            <div class="target-tabs">
              <button type="button" :class="{ active: targetTab === 'rooms' }" @click="switchTab('rooms')">
                聊天室 <span>{{ rooms.length }}</span>
              </button>
              <button type="button" :class="{ active: targetTab === 'friends' }" @click="switchTab('friends')">
                好友 <span>{{ friends.length }}</span>
              </button>
            </div>
            <input
              v-model="targetKeyword"
              class="search target-search"
              :placeholder="targetTab === 'rooms' ? '搜索聊天室…' : '搜索好友昵称或用户名…'"
            />

            <div v-if="loading" class="empty">加载中…</div>
            <template v-else-if="targetTab === 'rooms'">
              <div v-if="filteredRooms.length === 0" class="empty">
                {{ rooms.length === 0 ? '还没有加入聊天室' : '没有匹配的聊天室' }}
              </div>
              <div v-else class="target-list">
                <button v-for="room in filteredRooms" :key="room.id" type="button" class="target" :disabled="sharing || sent" @click="sendToRoom(room)">
                  <ChatAvatar :src="room.displayAvatar" :name="room.displayName" :size="38" :group="room.type === 'GROUP'" />
                  <span class="target-name">{{ room.displayName }}</span>
                  <small>{{ room.type === 'GROUP' ? `${room.memberCount} 人` : '私聊' }}</small>
                </button>
              </div>
            </template>
            <template v-else>
              <div v-if="filteredFriends.length === 0" class="empty">
                {{ friends.length === 0 ? '还没有好友' : '没有匹配的好友' }}
              </div>
              <div v-else class="target-list">
                <button v-for="friend in filteredFriends" :key="friend.userId" type="button" class="target" :disabled="sharing || sent" @click="sendToFriend(friend)">
                  <ChatAvatar :src="friend.avatar" :name="friend.nickname" :size="38" :online="friend.online" />
                  <span class="target-name">{{ friend.nickname }}</span>
                  <small>@{{ friend.username }}</small>
                </button>
              </div>
            </template>
          </template>

          <template v-else>
            <input v-model="keyword" class="search" placeholder="搜索我的已发布文章…" @input="filterArticles" />
            <div v-if="loading" class="empty">加载文章…</div>
            <div v-else-if="filtered.length === 0" class="empty">没有可分享的已发布文章</div>
            <div v-else class="article-list">
              <button v-for="item in filtered" :key="item.id" type="button" class="article-item" :disabled="sharing || sent" @click="sendToCurrentRoom(item)">
                <img v-if="item.cover" :src="item.cover" alt="" />
                <div>
                  <strong>{{ item.title }}</strong>
                  <span>{{ item.summary || item.subtitle || '无摘要' }}</span>
                </div>
                <small>分享 →</small>
              </button>
            </div>
          </template>

          <p v-if="sharing" class="sharing-tip">正在分享…</p>
          <p v-if="error" class="error">{{ error }}</p>
          <div v-if="sent" class="success-banner">
            <CheckCircle2 :size="16" />
            <span>{{ sentLabel }}</span>
          </div>
        </div>
      </div>
    </Transition>
  </Teleport>
</template>

<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { CheckCircle2 } from 'lucide-vue-next'
import { useBodyScrollLock } from '@/composables/useBodyScrollLock'
import { useToast } from '@/composables/useToast'
import ChatAvatar from './ChatAvatar.vue'
import { listChatRooms, listFriends, type ChatRoomVO, type FriendVO } from '@/api/chat'
import { pageStudioArticles, type StudioArticleVO } from '@/api/studio'
import { useChatStore } from '@/stores/chat'

const props = defineProps<{
  open: boolean
  article?: { id: number; title: string; summary?: string; subtitle?: string; cover?: string } | null
  roomId?: number | null
}>()
const emit = defineEmits<{ (e: 'close'): void; (e: 'sent'): void }>()

const chat = useChatStore()
const toast = useToast()

useBodyScrollLock(() => props.open)
const rooms = ref<ChatRoomVO[]>([])
const friends = ref<FriendVO[]>([])
const articles = ref<StudioArticleVO[]>([])
const filtered = ref<StudioArticleVO[]>([])
const loading = ref(false)
const keyword = ref('')
const targetKeyword = ref('')
const targetTab = ref<'rooms' | 'friends'>('rooms')
const error = ref('')
const sharing = ref(false)
const sent = ref(false)
const sentLabel = ref('')

const filteredRooms = computed(() => {
  const value = targetKeyword.value.trim().toLowerCase()
  if (!value) return rooms.value
  return rooms.value.filter((room) => room.displayName.toLowerCase().includes(value))
})
const filteredFriends = computed(() => {
  const value = targetKeyword.value.trim().toLowerCase()
  if (!value) return friends.value
  return friends.value.filter(
    (friend) =>
      friend.nickname.toLowerCase().includes(value) ||
      friend.username.toLowerCase().includes(value),
  )
})

watch(
  () => props.open,
  async (open) => {
    if (!open) return
    error.value = ''
    sent.value = false
    sentLabel.value = ''
    keyword.value = ''
    targetKeyword.value = ''
    targetTab.value = 'rooms'
    loading.value = true
    try {
      if (props.article) {
        const [roomList, friendList] = await Promise.all([listChatRooms(), listFriends()])
        rooms.value = roomList
        friends.value = friendList
        if (roomList.length === 0 && friendList.length > 0) {
          targetTab.value = 'friends'
        }
      } else {
        const data = await pageStudioArticles({ page: 1, pageSize: 50 })
        articles.value = data.records.filter((item) => item.status === 1 && item.reviewStatus === 2)
        filtered.value = articles.value
      }
    } finally {
      loading.value = false
    }
  },
)

function switchTab(tab: 'rooms' | 'friends') {
  targetTab.value = tab
  targetKeyword.value = ''
}

function filterArticles() {
  const value = keyword.value.trim().toLowerCase()
  filtered.value = articles.value.filter((item) => item.title.toLowerCase().includes(value))
}

async function sendToRoom(room: ChatRoomVO) {
  if (!props.article) return
  await send(props.article.id, { roomId: room.id }, `已分享到「${room.displayName}」`)
}

async function sendToFriend(friend: FriendVO) {
  if (!props.article) return
  await send(props.article.id, { userId: friend.userId }, `已发送给「${friend.nickname}」`)
}

async function sendToCurrentRoom(item: StudioArticleVO) {
  if (!props.roomId) return
  const label = chat.activeRoom?.displayName || '当前聊天室'
  await send(item.id, { roomId: props.roomId }, `已分享到「${label}」`)
}

async function send(articleId: number, target: { roomId?: number; userId?: number }, successLabel: string) {
  if (sharing.value || sent.value) return
  error.value = ''
  sharing.value = true
  try {
    await chat.shareArticle(articleId, target)
    sent.value = true
    sentLabel.value = successLabel
    toast.success(successLabel)
    emit('sent')
    window.setTimeout(() => emit('close'), 1100)
  } catch (err) {
    const message = (err as Error).message || '分享失败'
    error.value = message
    toast.error(message)
  } finally {
    sharing.value = false
  }
}
</script>

<style scoped>
.mask {
  position: fixed;
  inset: 0;
  z-index: 95;
  display: grid;
  place-items: center;
  overflow: hidden;
  padding: 20px;
  background: rgb(0 0 0 / 0.55);
  backdrop-filter: blur(4px);
  overscroll-behavior: contain;
}
.dialog {
  width: min(500px, 100%);
  max-height: 86vh;
  overflow-y: auto;
  overscroll-behavior: contain;
  padding-bottom: 20px;
  background: rgb(var(--ink-rgb));
  border: 1px solid rgb(var(--paper-rgb) / 0.15);
}
header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  padding: 20px 22px 14px;
}
header h3 {
  margin: 8px 0 0;
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 24px;
}
header button {
  color: rgb(var(--paper-rgb) / 0.4);
}
.article-preview {
  display: flex;
  gap: 14px;
  margin: 0 22px 18px;
  padding: 12px;
  border: 1px solid rgb(var(--paper-rgb) / 0.12);
  background: rgb(var(--paper-rgb) / 0.03);
}
.article-preview img {
  width: 74px;
  height: 56px;
  object-fit: cover;
  flex: none;
}
.article-preview strong {
  font-size: 13px;
}
.article-preview p {
  margin: 5px 0 0;
  font-size: 11px;
  line-height: 1.6;
  color: rgb(var(--paper-rgb) / 0.4);
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.target-tabs {
  display: flex;
  gap: 4px;
  margin: 0 22px 12px;
  border-bottom: 1px solid rgb(var(--paper-rgb) / 0.1);
}
.target-tabs button {
  position: relative;
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 9px 14px 10px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  letter-spacing: 0.12em;
  color: rgb(var(--paper-rgb) / 0.42);
  border-bottom: 1px solid transparent;
  transition: color 0.2s, border-color 0.2s;
}
.target-tabs button:hover {
  color: rgb(var(--paper-rgb) / 0.75);
}
.target-tabs button.active {
  color: rgb(var(--acid-rgb));
  border-bottom-color: rgb(var(--acid-rgb));
}
.target-tabs button span {
  display: inline-grid;
  place-items: center;
  min-width: 16px;
  height: 16px;
  padding: 0 4px;
  border: 1px solid currentColor;
  border-radius: 999px;
  font-size: 8px;
  line-height: 1;
  opacity: 0.65;
}
.target-list {
  display: flex;
  flex-direction: column;
  padding: 0 22px;
}
.target {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 8px 4px;
  text-align: left;
  border-bottom: 1px solid rgb(var(--paper-rgb) / 0.06);
}
.target:disabled,
.article-item:disabled {
  opacity: 0.45;
  cursor: wait;
}
.target:hover {
  background: rgb(var(--paper-rgb) / 0.03);
}
.target > .target-name {
  flex: 1;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: 13px;
}
.target small {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  color: rgb(var(--paper-rgb) / 0.3);
}
.search {
  width: calc(100% - 44px);
  margin: 0 22px 10px;
  height: 40px;
  padding: 0 12px;
  background: rgb(var(--paper-rgb) / 0.04);
  border: 1px solid rgb(var(--paper-rgb) / 0.14);
  color: rgb(var(--paper-rgb));
  font-size: 13px;
  outline: none;
}
.target-search {
  margin-bottom: 12px;
}
.target-search:focus {
  border-color: rgb(var(--acid-rgb) / 0.5);
}
.article-list {
  padding: 0 22px;
}
.article-item {
  display: flex;
  align-items: center;
  gap: 12px;
  width: 100%;
  padding: 10px 0;
  text-align: left;
  border-bottom: 1px solid rgb(var(--paper-rgb) / 0.06);
}
.article-item img {
  width: 56px;
  height: 42px;
  object-fit: cover;
  flex: none;
}
.article-item div {
  min-width: 0;
  flex: 1;
}
.article-item strong {
  display: block;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: 13px;
}
.article-item span {
  display: block;
  margin-top: 3px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: 11px;
  color: rgb(var(--paper-rgb) / 0.35);
}
.article-item small {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  color: rgb(var(--acid-rgb) / 0.8);
}
.empty {
  margin: 0 22px;
  padding: 24px 10px;
  text-align: center;
  font-size: 12px;
  color: rgb(var(--paper-rgb) / 0.35);
  border: 1px dashed rgb(var(--paper-rgb) / 0.12);
}
.sharing-tip {
  margin: 10px 20px 0;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  letter-spacing: 0.08em;
  color: rgb(var(--acid-rgb));
}
.error {
  margin: 14px 22px 0;
  font-size: 12px;
  color: rgb(var(--ember-rgb));
}
.success-banner {
  display: flex;
  align-items: center;
  gap: 8px;
  margin: 14px 22px 0;
  padding: 10px 12px;
  border: 1px solid rgb(var(--acid-rgb) / 0.4);
  background: rgb(var(--acid-rgb) / 0.06);
  color: rgb(var(--acid-rgb));
  font-size: 12px;
}
.fade-enter-active,
.fade-leave-active {
  transition: opacity 0.2s;
}
.fade-enter-from,
.fade-leave-to {
  opacity: 0;
}
</style>
