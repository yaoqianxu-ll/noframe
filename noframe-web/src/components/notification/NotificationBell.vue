<template>
  <div class="bell-wrap">
    <button class="icon-btn bell-btn" aria-label="通知中心" @click="open = true">
      <Bell :size="17" />
      <span v-if="realtime.unreadCount > 0" class="badge">{{ displayCount(realtime.unreadCount) }}</span>
    </button>

    <Teleport to="body">
      <Transition name="notify">
        <div v-if="open" class="notify-mask" @click.self="open = false">
          <aside class="notify-panel" role="dialog" aria-label="通知中心">
            <header class="notify-head">
              <div>
                <p class="eyebrow">NOTIFICATIONS</p>
                <h2>通知中心</h2>
              </div>
              <button class="close-btn" aria-label="关闭" @click="open = false">
                <X :size="18" />
              </button>
            </header>

            <div class="notify-toolbar">
              <span class="notify-count">
                {{ realtime.unreadCount > 0 ? `${realtime.unreadCount} 条未读` : '全部已读' }}
              </span>
              <button :disabled="realtime.unreadCount === 0 || marking" @click="readAll">
                全部已读
              </button>
            </div>

            <div class="notify-list">
              <div v-if="loading" class="notify-empty">加载中…</div>
              <div v-else-if="realtime.notifications.length === 0" class="notify-empty">
                <BellOff :size="26" />
                <p>暂时没有新通知</p>
              </div>
              <article
                v-for="item in realtime.notifications"
                :key="item.id"
                class="notify-item"
                :class="{ unread: !item.readStatus }"
                @click="handleClick(item)"
              >
                <span class="notify-icon" :class="meta(item.type).tone">
                  <component :is="meta(item.type).icon" :size="16" />
                </span>
                <div class="notify-body">
                  <div class="notify-title">
                    <span>{{ item.title }}</span>
                    <span class="notify-time">{{ relativeTime(item.createTime) }}</span>
                  </div>
                  <p class="notify-content">{{ item.content }}</p>
                  <div v-if="item.type === 'CHAT_INVITE' && item.actionStatus === 0" class="invite-actions" @click.stop>
                    <button class="accept" :disabled="handling === item.id" @click="acceptInvite(item)">
                      加入聊天室
                    </button>
                    <button class="reject" :disabled="handling === item.id" @click="rejectInvite(item)">
                      拒绝
                    </button>
                  </div>
                  <span v-else-if="item.link" class="notify-link">
                    查看详情 <ArrowUpRight :size="12" />
                  </span>
                </div>
              </article>
            </div>

            <footer class="notify-footer">
              <button @click="goAll">查看全部通知</button>
            </footer>
          </aside>
        </div>
      </Transition>
    </Teleport>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useBodyScrollLock } from '@/composables/useBodyScrollLock'
import { useRouter } from 'vue-router'
import {
  ArrowUpRight,
  AtSign,
  Bell,
  BellOff,
  FileCheck2,
  Heart,
  IdCard,
  Megaphone,
  MessageCircle,
  MessageSquare,
  Share2,
  Users,
  X,
} from 'lucide-vue-next'
import {
  markAllNotificationsRead,
  markNotificationRead,
  type NotificationType,
  type NotificationVO,
} from '@/api/notification'
import { acceptChatInvite, rejectChatInvite } from '@/api/chat'
import { useRealtimeStore } from '@/stores/realtime'
import { useChatStore } from '@/stores/chat'

const router = useRouter()
const realtime = useRealtimeStore()
const chat = useChatStore()
const open = ref(false)

useBodyScrollLock(() => open.value)
const loading = ref(false)
const marking = ref(false)
const handling = ref<number | null>(null)

function displayCount(value: number) {
  return value > 99 ? '99+' : String(value)
}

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

function relativeTime(value: string) {
  if (!value) return ''
  const date = new Date(value.replace(' ', 'T'))
  const diff = Date.now() - date.getTime()
  if (diff < 60_000) return '刚刚'
  if (diff < 3_600_000) return `${Math.floor(diff / 60_000)} 分钟前`
  if (diff < 86_400_000) return `${Math.floor(diff / 3_600_000)} 小时前`
  return new Intl.DateTimeFormat('zh-CN', { month: '2-digit', day: '2-digit' }).format(date)
}

async function readAll() {
  marking.value = true
  try {
    await markAllNotificationsRead()
    realtime.clearUnread()
  } finally {
    marking.value = false
  }
}

async function handleClick(item: NotificationVO) {
  if (!item.readStatus) {
    try {
      await markNotificationRead(item.id)
      realtime.markNotificationLocal(item.id)
    } catch {
      // 忽略单条已读失败
    }
  }
  if (item.type === 'CHAT_INVITE' && item.actionStatus === 0) return
  if (item.link) {
    open.value = false
    await router.push(item.link)
  }
}

async function acceptInvite(item: NotificationVO) {
  handling.value = item.id
  try {
    await chat.acceptInvite(item.id)
    realtime.markNotificationLocal(item.id)
    item.actionStatus = 1
    open.value = false
    await router.push({ path: '/chat', query: { room: String(item.bizId || '') } })
  } finally {
    handling.value = null
  }
}

async function rejectInvite(item: NotificationVO) {
  handling.value = item.id
  try {
    await rejectChatInvite(item.id)
    realtime.markNotificationLocal(item.id)
    item.actionStatus = 2
  } finally {
    handling.value = null
  }
}

async function goAll() {
  open.value = false
  await router.push('/notifications')
}

onMounted(async () => {
  loading.value = true
  try {
    await realtime.refreshNotifications()
  } finally {
    loading.value = false
  }
})
</script>

<style scoped>
.bell-wrap {
  position: relative;
}
.bell-btn {
  position: relative;
}
.badge {
  position: absolute;
  top: -5px;
  right: -6px;
  min-width: 16px;
  height: 16px;
  padding: 0 4px;
  display: grid;
  place-items: center;
  border-radius: 999px;
  background: rgb(var(--ember-rgb));
  color: #fff;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  line-height: 1;
  border: 2px solid rgb(var(--ink-rgb));
}
.notify-mask {
  position: fixed;
  inset: 0;
  z-index: 90;
  background: rgb(0 0 0 / 0.35);
  backdrop-filter: blur(2px);
}
.notify-panel {
  position: absolute;
  top: 0;
  right: 0;
  display: flex;
  flex-direction: column;
  width: min(420px, 100vw);
  height: 100%;
  background: rgb(var(--ink-rgb));
  border-left: 1px solid rgb(var(--paper-rgb) / 0.12);
  box-shadow: -30px 0 80px rgb(0 0 0 / 0.35);
}
.notify-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  padding: 28px 26px 18px;
  border-bottom: 1px solid rgb(var(--paper-rgb) / 0.1);
}
.notify-head h2 {
  margin: 8px 0 0;
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 26px;
  font-weight: 600;
  letter-spacing: -0.03em;
}
.close-btn {
  display: grid;
  place-items: center;
  width: 34px;
  height: 34px;
  color: rgb(var(--paper-rgb) / 0.55);
  border: 1px solid rgb(var(--paper-rgb) / 0.14);
  transition: color 0.2s, border-color 0.2s;
}
.close-btn:hover {
  color: rgb(var(--acid-rgb));
  border-color: rgb(var(--acid-rgb) / 0.45);
}
.notify-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 14px 26px;
  border-bottom: 1px solid rgb(var(--paper-rgb) / 0.08);
}
.notify-count {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  letter-spacing: 0.14em;
  color: rgb(var(--paper-rgb) / 0.45);
}
.notify-toolbar button {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  letter-spacing: 0.12em;
  color: rgb(var(--acid-rgb));
}
.notify-toolbar button:disabled {
  opacity: 0.35;
}
.notify-list {
  flex: 1;
  overflow-y: auto;
}
.notify-empty {
  display: flex;
  min-height: 200px;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 12px;
  color: rgb(var(--paper-rgb) / 0.35);
  font-size: 13px;
}
.notify-item {
  display: flex;
  gap: 14px;
  padding: 16px 26px;
  border-bottom: 1px solid rgb(var(--paper-rgb) / 0.07);
  cursor: pointer;
  transition: background 0.2s;
}
.notify-item:hover {
  background: rgb(var(--paper-rgb) / 0.035);
}
.notify-item.unread {
  background: rgb(var(--acid-rgb) / 0.045);
}
.notify-icon {
  display: grid;
  place-items: center;
  width: 34px;
  height: 34px;
  flex: none;
  border: 1px solid rgb(var(--paper-rgb) / 0.12);
}
.notify-icon.acid {
  color: rgb(var(--acid-rgb));
  border-color: rgb(var(--acid-rgb) / 0.35);
  background: rgb(var(--acid-rgb) / 0.08);
}
.notify-icon.ember {
  color: rgb(var(--ember-rgb));
  border-color: rgb(var(--ember-rgb) / 0.35);
  background: rgb(var(--ember-rgb) / 0.08);
}
.notify-icon.info {
  color: #8fb4ff;
  border-color: rgb(143 180 255 / 0.3);
  background: rgb(143 180 255 / 0.08);
}
.notify-icon.warning {
  color: #fbbf24;
  border-color: rgb(251 191 36 / 0.3);
  background: rgb(251 191 36 / 0.08);
}
.notify-icon.muted {
  color: rgb(var(--paper-rgb) / 0.55);
}
.notify-body {
  min-width: 0;
  flex: 1;
}
.notify-title {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: 10px;
  font-size: 13px;
  font-weight: 600;
}
.notify-time {
  flex: none;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  font-weight: 400;
  letter-spacing: 0.08em;
  color: rgb(var(--paper-rgb) / 0.3);
}
.notify-content {
  margin: 5px 0 0;
  font-size: 12px;
  line-height: 1.6;
  color: rgb(var(--paper-rgb) / 0.5);
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.notify-link {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  margin-top: 8px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.1em;
  color: rgb(var(--acid-rgb) / 0.8);
}
.invite-actions {
  display: flex;
  gap: 8px;
  margin-top: 10px;
}
.invite-actions button {
  padding: 5px 10px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.08em;
  border: 1px solid rgb(var(--paper-rgb) / 0.15);
  transition: all 0.2s;
}
.invite-actions .accept {
  background: rgb(var(--acid-rgb));
  color: rgb(var(--on-acid-rgb));
  border-color: transparent;
}
.invite-actions .accept:hover {
  background: rgb(var(--acid-rgb) / 0.85);
}
.invite-actions .reject:hover {
  border-color: rgb(var(--ember-rgb) / 0.5);
  color: rgb(var(--ember-rgb));
}
.notify-footer {
  padding: 16px 26px;
  border-top: 1px solid rgb(var(--paper-rgb) / 0.1);
}
.notify-footer button {
  width: 100%;
  padding: 10px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  letter-spacing: 0.16em;
  text-transform: uppercase;
  color: rgb(var(--paper-rgb) / 0.55);
  border: 1px solid rgb(var(--paper-rgb) / 0.14);
  transition: all 0.2s;
}
.notify-footer button:hover {
  color: rgb(var(--acid-rgb));
  border-color: rgb(var(--acid-rgb) / 0.45);
}
.notify-enter-active,
.notify-leave-active {
  transition: opacity 0.25s ease;
}
.notify-enter-active .notify-panel,
.notify-leave-active .notify-panel {
  transition: transform 0.3s cubic-bezier(0.16, 1, 0.3, 1);
}
.notify-enter-from,
.notify-leave-to {
  opacity: 0;
}
.notify-enter-from .notify-panel,
.notify-leave-to .notify-panel {
  transform: translateX(40px);
}
</style>
