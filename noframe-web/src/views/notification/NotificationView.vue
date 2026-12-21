<template>
  <div class="notify-page container-nf py-14">
    <header class="page-head">
      <div>
        <p class="eyebrow">INBOX / 通知中心</p>
        <h1 class="display-title mt-4 text-5xl md:text-6xl">Signals<span class="text-acid">.</span></h1>
        <p class="mt-4 text-sm text-fog">文章审核、点赞、评论、分享、协作邀请与系统公告都会实时汇合在这里。</p>
      </div>
      <div class="head-actions">
        <BaseButton variant="outline" size="md" :disabled="unread === 0" :loading="marking" @click="readAll">
          全部标为已读
        </BaseButton>
      </div>
    </header>

    <div class="toolbar">
      <div class="tabs">
        <button :class="{ active: filter === 'all' }" @click="setFilter('all')">全部</button>
        <button :class="{ active: filter === 'unread' }" @click="setFilter('unread')">未读</button>
      </div>
      <span class="count">{{ unread }} UNREAD / {{ total }} TOTAL</span>
    </div>

    <div v-if="loading" class="empty">正在读取通知…</div>
    <div v-else-if="items.length === 0" class="empty">
      <p class="eyebrow">ALL CLEAR</p>
      <h2 class="display-title mt-4 text-3xl">没有通知</h2>
      <p class="mt-3 text-sm text-fog">新的审核结果与邀请会出现在这里。</p>
    </div>
    <div v-else class="list">
      <article
        v-for="item in items"
        :key="item.id"
        class="item"
        :class="{ unread: !item.readStatus }"
        @click="open(item)"
      >
        <span class="icon" :class="meta(item.type).tone">
          <component :is="meta(item.type).icon" :size="18" />
        </span>
        <div class="body">
          <div class="title-row">
            <h3>{{ item.title }}</h3>
            <time>{{ formatDateTime(item.createTime) }}</time>
          </div>
          <p>{{ item.content }}</p>
          <div v-if="item.type === 'CHAT_INVITE'" class="actions" @click.stop>
            <template v-if="item.actionStatus === 0">
              <BaseButton size="sm" :loading="handling === item.id" @click="accept(item)">加入聊天室</BaseButton>
              <BaseButton variant="ghost" size="sm" :disabled="handling === item.id" @click="reject(item)">拒绝</BaseButton>
            </template>
            <span v-else class="acted">{{ item.actionStatus === 1 ? '已加入' : '已拒绝' }}</span>
          </div>
          <span v-else-if="item.link" class="link">前往查看 ↗</span>
        </div>
      </article>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { AtSign, Bell, FileCheck2, Heart, IdCard, Megaphone, MessageCircle, MessageSquare, Share2, Users } from 'lucide-vue-next'
import BaseButton from '@/components/ui/BaseButton.vue'
import {
  getUnreadNotificationCount,
  markAllNotificationsRead,
  markNotificationRead,
  pageNotifications,
  type NotificationType,
  type NotificationVO,
} from '@/api/notification'
import { acceptChatInvite, rejectChatInvite } from '@/api/chat'
import { useRealtimeStore } from '@/stores/realtime'
import { useChatStore } from '@/stores/chat'
import { formatDateTime } from '@/lib/utils'

const router = useRouter()
const realtime = useRealtimeStore()
const chat = useChatStore()

const items = ref<NotificationVO[]>([])
const loading = ref(true)
const marking = ref(false)
const filter = ref<'all' | 'unread'>('all')
const unread = ref(0)
const total = ref(0)
const handling = ref<number | null>(null)

function meta(type: NotificationType) {
  switch (type) {
    case 'CHAT_INVITE':
      return { icon: Users, tone: 'acid' }
    case 'ARTICLE_REVIEW':
      return { icon: FileCheck2, tone: 'ember' }
    case 'ARTICLE_COLLAB':
      return { icon: Share2, tone: 'info' }
    case 'ANNOUNCEMENT':
      return { icon: Megaphone, tone: 'warning' }
    case 'ARTICLE_SHARE':
      return { icon: MessageSquare, tone: 'info' }
    case 'ARTICLE_LIKE':
      return { icon: Heart, tone: 'acid' }
    case 'ARTICLE_COMMENT':
      return { icon: MessageCircle, tone: 'ember' }
    case 'COMMENT_MENTION':
      return { icon: AtSign, tone: 'acid' }
    case 'PROFILE_CARD_SHARE':
      return { icon: IdCard, tone: 'acid' }
    default:
      return { icon: Bell, tone: 'muted' }
  }
}

async function load() {
  loading.value = true
  try {
    const data = await pageNotifications({
      page: 1,
      pageSize: 50,
      readStatus: filter.value === 'unread' ? 0 : null,
    })
    items.value = data.records
    total.value = data.total
    unread.value = await getUnreadNotificationCount()
    realtime.unreadCount = unread.value
  } finally {
    loading.value = false
  }
}

function setFilter(value: 'all' | 'unread') {
  filter.value = value
  void load()
}

async function open(item: NotificationVO) {
  if (!item.readStatus) {
    await markNotificationRead(item.id)
    realtime.markNotificationLocal(item.id)
    item.readStatus = 1
    unread.value = Math.max(0, unread.value - 1)
  }
  if (item.type === 'CHAT_INVITE' && item.actionStatus === 0) return
  if (item.link) await router.push(item.link)
}

async function readAll() {
  marking.value = true
  try {
    await markAllNotificationsRead()
    realtime.clearUnread()
    unread.value = 0
    items.value = items.value.map((item) => ({ ...item, readStatus: 1 }))
  } finally {
    marking.value = false
  }
}

async function accept(item: NotificationVO) {
  handling.value = item.id
  try {
    await chat.acceptInvite(item.id)
    item.actionStatus = 1
    item.readStatus = 1
    realtime.markNotificationLocal(item.id)
    await router.push({ path: '/chat', query: { room: String(item.bizId || '') } })
  } finally {
    handling.value = null
  }
}

async function reject(item: NotificationVO) {
  handling.value = item.id
  try {
    await rejectChatInvite(item.id)
    item.actionStatus = 2
    item.readStatus = 1
    realtime.markNotificationLocal(item.id)
  } finally {
    handling.value = null
  }
}

onMounted(load)
</script>

<style scoped>
.page-head {
  display: flex;
  flex-wrap: wrap;
  align-items: flex-end;
  justify-content: space-between;
  gap: 24px;
  padding-bottom: 34px;
  border-bottom: 1px solid rgb(var(--paper-rgb) / 0.12);
}
.toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 24px;
}
.tabs {
  display: flex;
  gap: 4px;
}
.tabs button {
  padding: 8px 16px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  letter-spacing: 0.12em;
  color: rgb(var(--paper-rgb) / 0.45);
  border: 1px solid transparent;
}
.tabs button.active {
  color: rgb(var(--acid-rgb));
  border-color: rgb(var(--acid-rgb) / 0.35);
  background: rgb(var(--acid-rgb) / 0.06);
}
.count {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.16em;
  color: rgb(var(--paper-rgb) / 0.3);
}
.list {
  margin-top: 18px;
  border-top: 1px solid rgb(var(--paper-rgb) / 0.1);
}
.item {
  display: flex;
  gap: 18px;
  padding: 22px 8px;
  border-bottom: 1px solid rgb(var(--paper-rgb) / 0.08);
  cursor: pointer;
  transition: background 0.2s, padding 0.2s;
}
.item:hover {
  background: rgb(var(--paper-rgb) / 0.025);
  padding-left: 16px;
  padding-right: 16px;
}
.item.unread {
  background: rgb(var(--acid-rgb) / 0.035);
}
.icon {
  display: grid;
  place-items: center;
  width: 40px;
  height: 40px;
  flex: none;
  border: 1px solid rgb(var(--paper-rgb) / 0.12);
  color: rgb(var(--paper-rgb) / 0.5);
}
.icon.acid {
  color: rgb(var(--acid-rgb));
  border-color: rgb(var(--acid-rgb) / 0.35);
}
.icon.ember {
  color: rgb(var(--ember-rgb));
  border-color: rgb(var(--ember-rgb) / 0.35);
}
.icon.info {
  color: #8fb4ff;
  border-color: rgb(143 180 255 / 0.3);
}
.icon.warning {
  color: #fbbf24;
  border-color: rgb(251 191 36 / 0.3);
}
.body {
  min-width: 0;
  flex: 1;
}
.title-row {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: 18px;
}
.title-row h3 {
  margin: 0;
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 16px;
  font-weight: 600;
}
.title-row time {
  flex: none;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.08em;
  color: rgb(var(--paper-rgb) / 0.28);
}
.body p {
  margin: 6px 0 0;
  font-size: 12px;
  line-height: 1.7;
  color: rgb(var(--paper-rgb) / 0.5);
}
.actions {
  display: flex;
  gap: 8px;
  margin-top: 12px;
}
.acted {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.1em;
  color: rgb(var(--paper-rgb) / 0.35);
}
.link {
  display: inline-block;
  margin-top: 10px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.1em;
  color: rgb(var(--acid-rgb) / 0.8);
}
.empty {
  padding: 80px 20px;
  text-align: center;
  border: 1px dashed rgb(var(--paper-rgb) / 0.15);
  margin-top: 24px;
  color: rgb(var(--paper-rgb) / 0.45);
}
</style>
