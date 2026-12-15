<template>
  <div class="container-nf friends-page">
    <header class="page-head">
      <div>
        <p class="eyebrow">FRIENDS / 我的好友</p>
        <h1 class="display-title mt-4 text-5xl md:text-7xl">Circle<span class="text-acid">.</span></h1>
        <p class="mt-5 max-w-xl text-sm leading-relaxed text-fog">
          好友可以发起私聊、创建群聊，也可以互相分享文章。在线状态会实时更新。
        </p>
      </div>
      <div class="head-actions">
        <BaseButton variant="outline" size="md" @click="router.push('/chat')">去聊天</BaseButton>
        <BaseButton size="md" @click="focusSearch">＋ 添加好友</BaseButton>
      </div>
    </header>

    <section ref="searchSection" class="search-panel">
      <div class="search-copy">
        <p class="eyebrow">FIND PEOPLE</p>
        <p>输入用户名、昵称或邮箱，发送好友请求。</p>
      </div>
      <form class="search-form" @submit.prevent="search">
        <BaseInput ref="searchInput" v-model="keyword" placeholder="用户名 / 昵称 / 邮箱" />
        <BaseButton type="submit" :loading="searching">查找</BaseButton>
      </form>
      <p v-if="searchMessage" class="search-message" :class="{ error: searchError }">{{ searchMessage }}</p>
      <div v-if="results.length" class="search-results">
        <div v-for="user in results" :key="user.userId" class="search-user">
          <ChatAvatar :src="user.avatar" :name="user.nickname" :size="38" />
          <div class="search-user-main">
            <strong>{{ user.nickname }}</strong>
            <span>@{{ user.username }}</span>
          </div>
          <BaseButton
            v-if="user.relationStatus === 'NONE'"
            variant="outline"
            size="sm"
            :loading="acting === `add-${user.userId}`"
            :disabled="!!acting && acting !== `add-${user.userId}`"
            @click="add(user)"
          >
            加好友
          </BaseButton>
          <span v-else class="relation-tag">{{ relationLabel(user.relationStatus) }}</span>
        </div>
      </div>
    </section>

    <section v-if="incoming.length" class="request-section">
      <div class="section-head">
        <h2>好友请求</h2>
        <span>{{ incoming.length }} PENDING</span>
      </div>
      <div class="request-list">
        <div v-for="request in incoming" :key="request.id" class="request-item">
          <ChatAvatar :src="request.avatar" :name="request.nickname" :size="38" />
          <div class="request-main">
            <strong>{{ request.nickname }}</strong>
            <span>@{{ request.username }} · {{ formatDate(request.createTime) }}</span>
          </div>
          <BaseButton
            size="sm"
            :loading="acting === `accept-${request.id}`"
            :disabled="!!acting && acting !== `accept-${request.id}`"
            @click="accept(request)"
          >
            接受
          </BaseButton>
          <BaseButton
            variant="ghost"
            size="sm"
            :loading="acting === `reject-${request.id}`"
            :disabled="!!acting && acting !== `reject-${request.id}`"
            @click="reject(request)"
          >
            拒绝
          </BaseButton>
        </div>
      </div>
    </section>

    <section class="friend-section">
      <div class="section-head">
        <h2>我的好友</h2>
        <span>{{ friends.length }} FRIENDS</span>
      </div>
      <div v-if="loading" class="state">正在加载好友列表…</div>
      <div v-else-if="friends.length === 0" class="state">
        还没有好友，搜索用户名发送好友请求吧。
      </div>
      <div v-else class="friend-grid">
        <article v-for="friend in friends" :key="friend.userId" class="friend-card">
          <div class="friend-top">
            <ChatAvatar :src="friend.avatar" :name="friend.nickname" :size="54" :online="friend.online" />
            <span class="status" :class="{ online: friend.online }">
              {{ friend.online ? '在线' : lastOnlineLabel(friend) }}
            </span>
          </div>
          <h3>{{ friend.nickname }}</h3>
          <p class="username">@{{ friend.username }}</p>
          <p class="bio">{{ friend.bio || '这个人还没有写个人简介。' }}</p>
          <div class="friend-actions">
            <button type="button" :disabled="!!acting" @click="startChat(friend)">
              {{ acting === `chat-${friend.userId}` ? '打开中…' : '发消息' }}
            </button>
            <button type="button" @click="openProfile(friend)">主页</button>
            <button type="button" class="danger" :disabled="!!acting" @click="remove(friend)">
              {{ acting === `remove-${friend.userId}` ? '删除中…' : '删除' }}
            </button>
          </div>
        </article>
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import BaseButton from '@/components/ui/BaseButton.vue'
import BaseInput from '@/components/ui/BaseInput.vue'
import ChatAvatar from '@/components/chat/ChatAvatar.vue'
import {
  acceptFriendRequest,
  listFriendRequests,
  listFriends,
  rejectFriendRequest,
  removeFriend,
  searchUsers,
  sendFriendRequest,
  type FriendRequestVO,
  type FriendVO,
  type UserSearchVO,
} from '@/api/chat'
import { useChatStore } from '@/stores/chat'
import { formatDate, formatDateTime } from '@/lib/utils'

const router = useRouter()
const chat = useChatStore()
const friends = ref<FriendVO[]>([])
const requests = ref<FriendRequestVO[]>([])
const loading = ref(true)
const keyword = ref('')
const searching = ref(false)
const searchMessage = ref('')
const searchError = ref(false)
const results = ref<UserSearchVO[]>([])
const searchSection = ref<HTMLElement>()
const searchInput = ref<InstanceType<typeof BaseInput> | null>(null)
const acting = ref('')

const incoming = computed(() => requests.value.filter((request) => request.direction === 'IN' && request.status === 0))

function lastOnlineLabel(friend: FriendVO) {
  return friend.lastOnlineTime ? `上次上线 ${formatDateTime(friend.lastOnlineTime)}` : '离线'
}

async function load() {
  loading.value = true
  try {
    const [friendList, requestList] = await Promise.all([listFriends(), listFriendRequests()])
    friends.value = friendList
    requests.value = requestList
  } finally {
    loading.value = false
  }
}

function focusSearch() {
  searchSection.value?.scrollIntoView({ behavior: 'smooth', block: 'center' })
  const input = searchInput.value?.$el as HTMLInputElement | undefined
  input?.focus()
}

async function search() {
  const value = keyword.value.trim()
  if (!value) return
  searching.value = true
  searchMessage.value = ''
  searchError.value = false
  try {
    results.value = await searchUsers(value)
    if (!results.value.length) {
      searchMessage.value = '没有找到匹配的用户'
      searchError.value = true
    }
  } catch (error) {
    searchMessage.value = (error as Error).message
    searchError.value = true
  } finally {
    searching.value = false
  }
}

async function withAction(key: string, task: () => Promise<void>) {
  if (acting.value) return
  acting.value = key
  try {
    await task()
  } finally {
    acting.value = ''
  }
}

async function add(user: UserSearchVO) {
  await withAction(`add-${user.userId}`, async () => {
    try {
      await sendFriendRequest(user.username || String(user.userId))
      user.relationStatus = 'PENDING_OUT'
      await load()
    } catch (error) {
      searchMessage.value = (error as Error).message
      searchError.value = true
    }
  })
}

async function accept(request: FriendRequestVO) {
  await withAction(`accept-${request.id}`, async () => {
    await acceptFriendRequest(request.id)
    await load()
  })
}

async function reject(request: FriendRequestVO) {
  await withAction(`reject-${request.id}`, async () => {
    await rejectFriendRequest(request.id)
    await load()
  })
}

async function startChat(friend: FriendVO) {
  await withAction(`chat-${friend.userId}`, async () => {
    await chat.startPrivate(friend.userId)
    await router.push('/chat')
  })
}

function openProfile(friend: FriendVO) {
  void router.push(`/u/${friend.userId}`)
}

async function remove(friend: FriendVO) {
  if (!window.confirm(`确定删除好友 ${friend.nickname || friend.username}？`)) return
  await withAction(`remove-${friend.userId}`, async () => {
    await removeFriend(friend.userId)
    await load()
  })
}

function relationLabel(status: UserSearchVO['relationStatus']) {
  if (status === 'FRIEND') return '已是好友'
  if (status === 'PENDING_OUT') return '已发送'
  if (status === 'PENDING_IN') return '待处理'
  if (status === 'SELF') return '自己'
  return ''
}

onMounted(load)
</script>

<style scoped>
.friends-page {
  padding-top: 64px;
  padding-bottom: 100px;
}
.page-head {
  display: flex;
  flex-wrap: wrap;
  align-items: flex-end;
  justify-content: space-between;
  gap: 28px;
  padding-bottom: 36px;
  border-bottom: 1px solid rgb(var(--paper-rgb) / 0.12);
}
.head-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
}
.search-panel {
  margin-top: 34px;
  padding: 24px;
  border: 1px solid rgb(var(--paper-rgb) / 0.12);
  background: rgb(var(--paper-rgb) / 0.02);
}
.search-copy {
  display: flex;
  flex-wrap: wrap;
  align-items: baseline;
  justify-content: space-between;
  gap: 8px;
  margin-bottom: 16px;
}
.search-copy p:last-child {
  font-size: 12px;
  color: rgb(var(--paper-rgb) / 0.45);
}
.search-form {
  display: flex;
  gap: 12px;
}
.search-form :deep(input) {
  flex: 1;
}
.search-message {
  margin: 12px 0 0;
  font-size: 12px;
  color: var(--acid);
}
.search-message.error {
  color: var(--ember);
}
.search-results {
  display: flex;
  flex-direction: column;
  margin-top: 16px;
  border-top: 1px solid rgb(var(--paper-rgb) / 0.1);
}
.search-user {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px 0;
  border-bottom: 1px solid rgb(var(--paper-rgb) / 0.08);
}
.search-user-main {
  min-width: 0;
  flex: 1;
}
.search-user-main strong {
  display: block;
  font-size: 13px;
}
.search-user-main span {
  display: block;
  margin-top: 2px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  color: rgb(var(--paper-rgb) / 0.35);
}
.relation-tag {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.08em;
  color: rgb(var(--paper-rgb) / 0.4);
  border: 1px solid rgb(var(--paper-rgb) / 0.14);
  padding: 4px 8px;
}
.request-section,
.friend-section {
  margin-top: 46px;
}
.section-head {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: 16px;
  padding-bottom: 14px;
  border-bottom: 1px solid rgb(var(--paper-rgb) / 0.12);
}
.section-head h2 {
  margin: 0;
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 24px;
  font-weight: 600;
}
.section-head span {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.16em;
  color: rgb(var(--paper-rgb) / 0.3);
}
.request-list {
  display: flex;
  flex-direction: column;
}
.request-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 14px 0;
  border-bottom: 1px solid rgb(var(--paper-rgb) / 0.08);
}
.request-main {
  min-width: 0;
  flex: 1;
}
.request-main strong {
  display: block;
  font-size: 13px;
}
.request-main span {
  display: block;
  margin-top: 2px;
  font-size: 10px;
  color: rgb(var(--paper-rgb) / 0.35);
}
.state {
  padding: 50px 20px;
  text-align: center;
  font-size: 13px;
  color: rgb(var(--paper-rgb) / 0.42);
}
.friend-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(260px, 1fr));
  gap: 16px;
  margin-top: 22px;
}
.friend-card {
  display: flex;
  flex-direction: column;
  padding: 22px;
  border: 1px solid rgb(var(--paper-rgb) / 0.12);
  background: rgb(var(--paper-rgb) / 0.02);
  transition: border-color 0.2s, transform 0.2s;
}
.friend-card:hover {
  border-color: rgb(var(--acid-rgb) / 0.35);
  transform: translateY(-2px);
}
.friend-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
}
.status {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 8px;
  letter-spacing: 0.06em;
  color: rgb(var(--paper-rgb) / 0.3);
  text-align: right;
}
.status.online {
  color: rgb(var(--acid-rgb));
}
.friend-card h3 {
  margin: 16px 0 0;
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 19px;
  font-weight: 600;
}
.username {
  margin: 3px 0 0;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  color: rgb(var(--paper-rgb) / 0.32);
}
.bio {
  min-height: 36px;
  margin: 12px 0 0;
  font-size: 12px;
  line-height: 1.6;
  color: rgb(var(--paper-rgb) / 0.45);
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.friend-actions {
  display: flex;
  gap: 10px;
  margin-top: 18px;
  padding-top: 14px;
  border-top: 1px solid rgb(var(--paper-rgb) / 0.08);
}
.friend-actions button {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.08em;
  color: rgb(var(--paper-rgb) / 0.55);
  transition: color 0.2s;
}
.friend-actions button:hover {
  color: rgb(var(--acid-rgb));
}
.friend-actions button:disabled {
  opacity: 0.45;
  cursor: wait;
}
.friend-actions button.danger:hover {
  color: var(--ember);
}
@media (max-width: 640px) {
  .search-form {
    flex-direction: column;
  }
  .friend-grid {
    grid-template-columns: 1fr;
  }
}
</style>
