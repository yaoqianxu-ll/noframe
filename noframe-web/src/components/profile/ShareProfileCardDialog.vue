<template>
  <Teleport to="body">
    <Transition name="fade">
      <div v-if="open" class="mask" @click.self="emit('close')">
        <div class="dialog">
          <header>
            <div>
              <p class="eyebrow">SHARE CARD / 发送名片</p>
              <h3>发送给好友</h3>
            </div>
            <button aria-label="关闭" @click="emit('close')">✕</button>
          </header>

          <!-- 名片小预览 -->
          <div v-if="card" class="card-preview">
            <ChatAvatar :src="card.avatar" :name="card.nickname" :size="48" />
            <div class="card-preview-main">
              <span class="card-preview-label">NOFRAME · PERSONAL RECORD</span>
              <strong>{{ card.nickname || card.username }}</strong>
              <span class="card-preview-handle">@{{ card.username }}</span>
              <p v-if="card.bio" class="card-preview-bio">{{ card.bio }}</p>
            </div>
          </div>

          <template v-if="card && !sent">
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
                <button
                  v-for="room in filteredRooms"
                  :key="room.id"
                  type="button"
                  class="target"
                  :disabled="sharing || sent"
                  @click="sendToRoom(room)"
                >
                  <ChatAvatar
                    :src="room.displayAvatar"
                    :name="room.displayName"
                    :size="38"
                    :group="room.type === 'GROUP'"
                  />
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
                <button
                  v-for="friend in filteredFriends"
                  :key="friend.userId"
                  type="button"
                  class="target"
                  :disabled="sharing || sent"
                  @click="sendToFriend(friend)"
                >
                  <ChatAvatar :src="friend.avatar" :name="friend.nickname" :size="38" :online="friend.online" />
                  <span class="target-name">{{ friend.nickname }}</span>
                  <small>@{{ friend.username }}</small>
                </button>
              </div>
            </template>
          </template>

          <p v-if="sharing" class="sharing-tip">正在发送…</p>
          <p v-if="error" class="error">{{ error }}</p>
          <div v-if="sent" class="success-banner" role="status" aria-live="polite">
            <CheckCircle2 :size="18" />
            <div>
              <strong>发送成功</strong>
              <span>{{ sentLabel }}</span>
            </div>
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
import ChatAvatar from '@/components/chat/ChatAvatar.vue'
import { listChatRooms, listFriends, type ChatRoomVO, type FriendVO } from '@/api/chat'
import { useChatStore } from '@/stores/chat'

const props = defineProps<{
  open: boolean
  card: {
    userId: number
    nickname: string
    username: string
    avatar?: string
    bio?: string
  } | null
}>()
const emit = defineEmits<{ (e: 'close'): void; (e: 'sent'): void }>()

const chat = useChatStore()
const toast = useToast()

useBodyScrollLock(() => props.open)
const rooms = ref<ChatRoomVO[]>([])
const friends = ref<FriendVO[]>([])
const loading = ref(false)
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
    targetKeyword.value = ''
    targetTab.value = 'rooms'
    loading.value = true
    try {
      const [roomList, friendList] = await Promise.all([listChatRooms(), listFriends()])
      rooms.value = roomList
      friends.value = friendList
      if (roomList.length === 0 && friendList.length > 0) {
        targetTab.value = 'friends'
      }
    } catch (err) {
      error.value = (err as Error).message || '加载失败'
    } finally {
      loading.value = false
    }
  },
)

function switchTab(tab: 'rooms' | 'friends') {
  targetTab.value = tab
  targetKeyword.value = ''
}

async function sendToRoom(room: ChatRoomVO) {
  await send({ roomId: room.id }, `已分享到「${room.displayName}」`)
}

async function sendToFriend(friend: FriendVO) {
  await send({ userId: friend.userId }, `已发送给「${friend.nickname}」`)
}

async function send(target: { roomId?: number; userId?: number }, successLabel: string) {
  if (!props.card || sharing.value || sent.value) return
  error.value = ''
  sharing.value = true
  try {
    await chat.shareCard(props.card.userId, target)
    sent.value = true
    sentLabel.value = successLabel
    toast.success(successLabel, 3200)
    emit('sent')
    window.setTimeout(() => emit('close'), 1500)
  } catch (err) {
    const message = (err as Error).message || '发送失败'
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
  z-index: 1300;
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
.card-preview {
  display: flex;
  gap: 14px;
  margin: 0 22px 18px;
  padding: 14px;
  border: 1px solid rgb(var(--paper-rgb) / 0.12);
  background: rgb(var(--paper-rgb) / 0.03);
}
.card-preview-main {
  min-width: 0;
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 3px;
}
.card-preview-label {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 8px;
  letter-spacing: 0.16em;
  color: rgb(var(--acid-rgb) / 0.7);
}
.card-preview strong {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 16px;
}
.card-preview-handle {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  color: rgb(var(--paper-rgb) / 0.4);
}
.card-preview-bio {
  margin: 2px 0 0;
  font-size: 11px;
  line-height: 1.6;
  color: rgb(var(--paper-rgb) / 0.45);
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
.target:disabled {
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
  gap: 12px;
  margin: 18px 22px 8px;
  padding: 16px 14px;
  border: 1px solid rgb(var(--acid-rgb) / 0.5);
  background: rgb(var(--acid-rgb) / 0.08);
  color: rgb(var(--acid-rgb));
  font-size: 12px;
}
.success-banner > svg {
  flex: none;
}
.success-banner div {
  display: flex;
  min-width: 0;
  flex-direction: column;
  gap: 3px;
}
.success-banner strong {
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 14px;
  font-weight: 600;
}
.success-banner span {
  color: rgb(var(--paper-rgb) / 0.62);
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
