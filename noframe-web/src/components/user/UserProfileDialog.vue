<template>
  <Teleport to="body">
    <Transition name="fade">
      <div v-if="open" class="mask" @click.self="emit('close')">
        <div class="dialog" role="dialog" aria-label="用户信息">
          <header>
            <p class="eyebrow">USER PROFILE</p>
            <button type="button" aria-label="关闭" @click="emit('close')">✕</button>
          </header>

          <div v-if="loading" class="state">正在读取用户信息…</div>
          <div v-else-if="error" class="state error">{{ error }}</div>
          <template v-else-if="profile">
            <div class="profile">
              <button type="button" class="avatar-btn" title="查看完整主页" @click="openHomepage">
                <ChatAvatar :src="profile.avatar" :name="profile.nickname || profile.username" :size="84" />
              </button>
              <h3>{{ profile.nickname || profile.username }}</h3>
              <p v-if="profile.username" class="username">
                @{{ profile.username }}
                <span v-if="profile.location" class="location">IP {{ profile.location }}</span>
              </p>
              <p v-if="profile.bio" class="bio">{{ profile.bio }}</p>
              <div class="tags">
                <span :class="{ online: profile.online }">{{ profile.online ? '当前在线' : lastOnlineLabel }}</span>
                <span>{{ profile.articleCount || 0 }} 篇文章</span>
              </div>
            </div>

            <div class="meta">
              <div>
                <span>加入时间</span>
                <strong>{{ formatDate(profile.createTime) }}</strong>
              </div>
              <div>
                <span>最后在线</span>
                <strong>{{ profile.online ? '现在' : (profile.lastOnlineTime ? formatDateTime(profile.lastOnlineTime) : '暂无记录') }}</strong>
              </div>
            </div>

            <div class="actions">
              <BaseButton variant="outline" size="sm" @click="openHomepage">访问个人主页</BaseButton>
              <BaseButton
                v-if="auth.isLoggedIn && profile.id !== auth.user?.id"
                size="sm"
                :loading="messaging"
                @click="message"
              >
                发私信
              </BaseButton>
            </div>
            <p v-if="messageError" class="state error">{{ messageError }}</p>
          </template>
        </div>
      </div>
    </Transition>
  </Teleport>
</template>

<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import BaseButton from '@/components/ui/BaseButton.vue'
import ChatAvatar from '@/components/chat/ChatAvatar.vue'
import { useBodyScrollLock } from '@/composables/useBodyScrollLock'
import { getUserProfile, type UserProfileVO } from '@/api/user'
import { useAuthStore } from '@/stores/auth'
import { useChatStore } from '@/stores/chat'
import { formatDate, formatDateTime } from '@/lib/utils'

const props = defineProps<{
  open: boolean
  userId?: number | null
}>()
const emit = defineEmits<{ (e: 'close'): void }>()

const router = useRouter()
const auth = useAuthStore()
const chat = useChatStore()
const profile = ref<UserProfileVO | null>(null)
const loading = ref(false)
const error = ref('')
const messaging = ref(false)
const messageError = ref('')

useBodyScrollLock(() => props.open)

const lastOnlineLabel = computed(() => {
  if (profile.value?.lastOnlineTime) return '已离线'
  return '离线'
})

async function load() {
  if (!props.open || !props.userId) return
  loading.value = true
  error.value = ''
  messageError.value = ''
  profile.value = null
  try {
    profile.value = await getUserProfile(props.userId)
  } catch (e) {
    error.value = (e as Error).message
  } finally {
    loading.value = false
  }
}

watch(
  () => [props.open, props.userId],
  () => {
    if (props.open) void load()
  },
  { immediate: true },
)

function openHomepage() {
  if (!profile.value) return
  const target = profile.value.id === auth.user?.id ? '/profile' : `/u/${profile.value.id}`
  emit('close')
  void router.push(target)
}

async function message() {
  if (!profile.value) return
  messaging.value = true
  messageError.value = ''
  try {
    await chat.startPrivate(profile.value.id)
    emit('close')
    await router.push('/chat')
  } catch (e) {
    messageError.value = (e as Error).message
  } finally {
    messaging.value = false
  }
}
</script>

<style scoped>
.mask {
  position: fixed;
  inset: 0;
  z-index: 96;
  display: grid;
  place-items: center;
  padding: 20px;
  background: rgb(0 0 0 / 0.58);
  backdrop-filter: blur(5px);
}
.dialog {
  width: min(400px, 100%);
  background: rgb(var(--ink-rgb));
  border: 1px solid rgb(var(--paper-rgb) / 0.16);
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
.state {
  padding: 40px 20px;
  text-align: center;
  font-size: 12px;
  color: rgb(var(--paper-rgb) / 0.45);
}
.state.error {
  color: rgb(var(--ember-rgb));
}
.profile {
  padding: 30px 22px 22px;
  text-align: center;
  border-bottom: 1px solid rgb(var(--paper-rgb) / 0.1);
}
.avatar-btn {
  display: inline-block;
  margin-bottom: 14px;
  border-radius: 999px;
  transition: transform 0.2s;
}
.avatar-btn:hover {
  transform: translateY(-2px);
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
  letter-spacing: 0.08em;
  color: rgb(var(--paper-rgb) / 0.35);
}
.username .location {
  margin-left: 10px;
  color: rgb(var(--paper-rgb) / 0.5);
}
.bio {
  max-width: 300px;
  margin: 14px auto 0;
  font-size: 12px;
  line-height: 1.75;
  color: rgb(var(--paper-rgb) / 0.55);
}
.tags {
  display: flex;
  flex-wrap: wrap;
  justify-content: center;
  gap: 8px;
  margin-top: 16px;
}
.tags span {
  padding: 4px 9px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 8px;
  letter-spacing: 0.1em;
  color: rgb(var(--paper-rgb) / 0.4);
  border: 1px solid rgb(var(--paper-rgb) / 0.12);
}
.tags span.online {
  color: rgb(var(--acid-rgb));
  border-color: rgb(var(--acid-rgb) / 0.4);
}
.meta {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 1px;
  border-bottom: 1px solid rgb(var(--paper-rgb) / 0.1);
  background: rgb(var(--paper-rgb) / 0.08);
}
.meta > div {
  padding: 16px 20px;
  background: rgb(var(--ink-rgb));
}
.meta span {
  display: block;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 8px;
  letter-spacing: 0.12em;
  color: rgb(var(--paper-rgb) / 0.3);
}
.meta strong {
  display: block;
  margin-top: 6px;
  font-size: 11px;
  font-weight: 500;
  color: rgb(var(--paper-rgb) / 0.7);
}
.actions {
  display: flex;
  flex-wrap: wrap;
  justify-content: center;
  gap: 10px;
  padding: 20px 22px 24px;
}
</style>
