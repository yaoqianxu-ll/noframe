<template>
  <Teleport to="body">
    <Transition name="fade">
      <div v-if="open" class="mask" @click.self="emit('close')">
        <div class="dialog">
          <header>
            <p class="eyebrow">MEMBER</p>
            <button aria-label="关闭" @click="emit('close')">✕</button>
          </header>
          <div class="profile">
            <button
              type="button"
              class="avatar-button"
              title="查看用户信息"
              @click="openProfile"
            >
              <ChatAvatar :src="member?.avatar" :name="member?.nickname || member?.username" :size="76" :online="member?.online" />
            </button>
            <h3>{{ member?.nickname || member?.username }}</h3>
            <p class="username">
              @{{ member?.username || 'member' }}
              <span v-if="location" class="location">IP {{ location }}</span>
            </p>
            <div class="tags">
              <span>{{ roleLabel }}</span>
              <span :class="{ online: member?.online }">{{ member?.online ? '在线' : lastOnlineLabel }}</span>
            </div>
          </div>
          <div class="meta">
            <div>
              <span>加入时间</span>
              <strong>{{ member?.joinTime ? formatDateTime(member.joinTime) : '—' }}</strong>
            </div>
            <div>
              <span>上次上线</span>
              <strong>{{ lastOnlineTimeLabel }}</strong>
            </div>
          </div>
          <div class="dialog-actions">
            <BaseButton variant="outline" class="msg-btn" @click="openHomepage">
              访问个人主页
            </BaseButton>
            <BaseButton
              v-if="member && member.userId !== auth.user?.id"
              class="msg-btn"
              :loading="messaging"
              @click="message"
            >
              发私信
            </BaseButton>
          </div>
          <p v-if="error" class="msg-error">{{ error }}</p>
        </div>
      </div>
    </Transition>

    <UserProfileDialog :open="profileOpen" :user-id="member?.userId" @close="profileOpen = false" />
  </Teleport>
</template>

<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { useBodyScrollLock } from '@/composables/useBodyScrollLock'
import { useRouter } from 'vue-router'
import BaseButton from '@/components/ui/BaseButton.vue'
import ChatAvatar from './ChatAvatar.vue'
import UserProfileDialog from '@/components/user/UserProfileDialog.vue'
import { getUserProfile } from '@/api/user'
import type { ChatMemberVO } from '@/api/chat'
import { useAuthStore } from '@/stores/auth'
import { useChatStore } from '@/stores/chat'
import { formatDateTime } from '@/lib/utils'

const props = defineProps<{
  open: boolean
  member?: ChatMemberVO | null
}>()
const emit = defineEmits<{ (e: 'close'): void }>()

const auth = useAuthStore()

useBodyScrollLock(() => props.open)
const chat = useChatStore()
const router = useRouter()
const error = ref('')
const profileOpen = ref(false)
const messaging = ref(false)
const location = ref('')

watch(
  () => [props.open, props.member?.userId] as const,
  async ([open, userId]) => {
    location.value = ''
    if (!open || !userId) return
    try {
      const profile = await getUserProfile(userId)
      if (props.open && props.member?.userId === userId) {
        location.value = profile.location || ''
      }
    } catch {
      location.value = ''
    }
  },
  { immediate: true },
)

const roleLabel = computed(() => {
  if (props.member?.role === 'OWNER') return '群主'
  if (props.member?.role === 'ADMIN') return '管理员'
  return '成员'
})

const lastOnlineLabel = computed(() => (props.member?.online ? '在线' : '离线'))

const lastOnlineTimeLabel = computed(() => {
  if (!props.member) return '—'
  if (props.member.online) return '现在在线'
  return props.member.lastOnlineTime ? formatDateTime(props.member.lastOnlineTime) : '暂无记录'
})

function openProfile() {
  if (props.member) profileOpen.value = true
}

function openHomepage() {
  if (!props.member) return
  const target = props.member.userId === auth.user?.id ? '/profile' : `/u/${props.member.userId}`
  emit('close')
  void router.push(target)
}

async function message() {
  if (!props.member || messaging.value) return
  error.value = ''
  messaging.value = true
  try {
    await chat.startPrivate(props.member.userId)
    emit('close')
    await router.push('/chat')
  } catch (err) {
    error.value = (err as Error).message
  } finally {
    messaging.value = false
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
  padding: 20px;
  background: rgb(0 0 0 / 0.55);
  backdrop-filter: blur(4px);
}
.dialog {
  width: min(380px, 100%);
  background: rgb(var(--ink-rgb));
  border: 1px solid rgb(var(--paper-rgb) / 0.15);
  box-shadow: 0 30px 100px rgb(0 0 0 / 0.5);
}
header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 18px 20px;
  border-bottom: 1px solid rgb(var(--paper-rgb) / 0.1);
}
header button {
  color: rgb(var(--paper-rgb) / 0.4);
  font-size: 14px;
}
header button:hover {
  color: rgb(var(--acid-rgb));
}
.profile {
  padding: 30px 20px 22px;
  text-align: center;
  border-bottom: 1px solid rgb(var(--paper-rgb) / 0.1);
}
.avatar-button {
  display: inline-block;
  border-radius: 999px;
  transition: transform 0.2s;
}
.avatar-button:hover {
  transform: translateY(-2px);
}
.profile :deep(.chat-avatar) {
  margin: 0 auto 14px;
}
.profile h3 {
  margin: 0;
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 22px;
  font-weight: 600;
}
.username {
  margin: 5px 0 0;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  letter-spacing: 0.1em;
  color: rgb(var(--paper-rgb) / 0.35);
}
.username .location {
  margin-left: 12px;
  color: rgb(var(--paper-rgb) / 0.5);
}
.tags {
  display: flex;
  justify-content: center;
  gap: 8px;
  margin-top: 14px;
}
.tags span {
  padding: 3px 8px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.08em;
  border: 1px solid rgb(var(--paper-rgb) / 0.15);
  color: rgb(var(--paper-rgb) / 0.5);
}
.tags span.online {
  color: rgb(var(--acid-rgb));
  border-color: rgb(var(--acid-rgb) / 0.4);
}
.meta {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 1px;
  background: rgb(var(--paper-rgb) / 0.08);
  border-bottom: 1px solid rgb(var(--paper-rgb) / 0.08);
}
.meta div {
  padding: 14px 20px;
  background: rgb(var(--ink-rgb));
}
.meta span {
  display: block;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 8px;
  letter-spacing: 0.14em;
  color: rgb(var(--paper-rgb) / 0.3);
}
.meta strong {
  display: block;
  margin-top: 4px;
  font-size: 12px;
  font-weight: 500;
  color: rgb(var(--paper-rgb) / 0.7);
}
.dialog-actions {
  display: flex;
  gap: 10px;
  padding: 18px 20px 20px;
}
.dialog-actions .msg-btn {
  flex: 1;
}
.msg-error {
  margin: 0 20px 16px;
  font-size: 11px;
  color: rgb(var(--ember-rgb));
  text-align: center;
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
