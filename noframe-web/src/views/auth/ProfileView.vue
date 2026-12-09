<template>
  <div class="min-h-screen bg-ink pb-24">
    <header class="border-b border-paper/10">
      <div class="container-nf flex items-center justify-between py-5">
        <RouterLink to="/" class="flex items-center gap-3">
          <span class="grid h-9 w-9 place-items-center bg-acid font-display text-lg font-bold text-ink">N</span>
          <span class="font-display text-sm font-semibold tracking-[0.3em]">NOFRAME</span>
        </RouterLink>
        <div class="flex items-center gap-4">
          <ThemeToggle />
          <RouterLink to="/" class="font-mono text-[10px] uppercase tracking-[0.22em] text-paper/50 hover:text-acid">返回首页 ↗</RouterLink>
        </div>
      </div>
    </header>

    <main v-if="auth.user" class="container-nf pt-16">
      <p class="eyebrow mb-4">PROFILE / 个人中心</p>
      <div class="flex flex-col justify-between gap-8 border-b border-paper/10 pb-10 md:flex-row md:items-end">
        <div class="flex items-center gap-6">
          <div class="avatar-wrap">
            <button
              type="button"
              class="avatar-upload"
              :disabled="uploadingAvatar"
              title="点击更换头像（需管理员审核）"
              @click="pickAvatar"
            >
              <img v-if="auth.user.avatar" :src="auth.user.avatar" :alt="auth.user.nickname" />
              <span v-else>{{ auth.displayName.slice(0, 1).toUpperCase() }}</span>
              <span class="avatar-overlay">
                <Camera :size="18" />
                {{ uploadingAvatar ? '上传中…' : '更换头像' }}
              </span>
            </button>
            <input ref="avatarInput" type="file" accept="image/*" class="avatar-input" @change="onAvatarChange" />
          </div>
          <div>
            <h1 class="display-title text-5xl">{{ auth.user.nickname }}</h1>
            <p class="mt-2 text-sm text-fog">{{ auth.user.email }}</p>
            <div class="mt-3 flex gap-2">
              <span v-for="role in auth.user.roles" :key="role" class="border border-acid/30 px-2 py-1 font-mono text-[10px] uppercase tracking-widest text-acid">
                {{ role }}
              </span>
            </div>
            <p v-if="auth.user.avatarReviewStatus === 1" class="avatar-status pending">新头像审核中，通过后自动展示</p>
            <p v-else-if="auth.user.avatarReviewStatus === 2" class="avatar-status rejected">上次头像未通过审核，请重新上传</p>
            <p v-if="avatarMessage && (avatarError || auth.user.avatarReviewStatus !== 1)" class="avatar-status" :class="avatarError ? 'rejected' : 'pending'">{{ avatarMessage }}</p>
          </div>
        </div>
        <div class="flex gap-3">
          <BaseButton variant="ghost" @click="handleLogoutAll">退出所有设备</BaseButton>
          <BaseButton variant="outline" @click="handleLogout">退出登录</BaseButton>
        </div>
      </div>

      <div class="mt-12 grid gap-10 lg:grid-cols-[1.1fr_0.9fr]">
        <section>
          <h2 class="mb-6 font-display text-2xl font-semibold">个人资料</h2>
          <form class="space-y-5" @submit.prevent="saveProfile">
            <div>
              <label class="mb-2 block font-mono text-[10px] uppercase tracking-[0.22em] text-paper/45">昵称</label>
              <BaseInput v-model="profileForm.nickname" maxlength="32" />
            </div>
            <div>
              <label class="mb-2 block font-mono text-[10px] uppercase tracking-[0.22em] text-paper/45">个人简介</label>
              <BaseTextarea v-model="profileForm.bio" maxlength="500" />
            </div>
            <div class="flex items-center gap-4">
              <BaseButton type="submit" :loading="savingProfile">保存资料</BaseButton>
              <span v-if="profileMessage" class="text-xs" :class="profileError ? 'text-ember' : 'text-acid'">{{ profileMessage }}</span>
            </div>
          </form>

          <h2 class="mb-6 mt-14 font-display text-2xl font-semibold">修改密码</h2>
          <form class="space-y-5" @submit.prevent="savePassword">
            <div>
              <label class="mb-2 block font-mono text-[10px] uppercase tracking-[0.22em] text-paper/45">原密码</label>
              <BaseInput v-model="passwordForm.oldPassword" type="password" autocomplete="current-password" />
            </div>
            <div>
              <label class="mb-2 block font-mono text-[10px] uppercase tracking-[0.22em] text-paper/45">新密码</label>
              <BaseInput v-model="passwordForm.newPassword" type="password" autocomplete="new-password" />
            </div>
            <div class="flex items-center gap-4">
              <BaseButton type="submit" variant="outline" :loading="savingPassword">更新密码</BaseButton>
              <span v-if="passwordMessage" class="text-xs" :class="passwordError ? 'text-ember' : 'text-acid'">{{ passwordMessage }}</span>
            </div>
          </form>

          <h2 class="mb-6 mt-14 font-display text-2xl font-semibold">修改邮箱</h2>
          <form class="space-y-5" @submit.prevent="saveEmail">
            <div>
              <label class="mb-2 block font-mono text-[10px] uppercase tracking-[0.22em] text-paper/45">新邮箱</label>
              <BaseInput v-model="emailForm.newEmail" type="email" placeholder="new@example.com" />
            </div>
            <div>
              <label class="mb-2 block font-mono text-[10px] uppercase tracking-[0.22em] text-paper/45">验证码</label>
              <div class="flex gap-3">
                <BaseInput v-model="emailForm.code" inputmode="numeric" maxlength="6" placeholder="6 位验证码" />
                <button
                  type="button"
                  class="h-12 shrink-0 whitespace-nowrap border border-paper/15 px-4 font-mono text-[10px] uppercase tracking-[0.16em] transition-colors hover:border-acid hover:text-acid disabled:opacity-40"
                  :disabled="emailCountdown > 0"
                  @click="sendChangeEmailCode"
                >
                  {{ emailCountdown > 0 ? `${emailCountdown}s` : '获取验证码' }}
                </button>
              </div>
            </div>
            <div class="flex items-center gap-4">
              <BaseButton type="submit" variant="outline" :loading="savingEmail">更新邮箱</BaseButton>
              <span v-if="emailMessage" class="text-xs" :class="emailError ? 'text-ember' : 'text-acid'">{{ emailMessage }}</span>
            </div>
          </form>
        </section>

        <section>
          <h2 class="mb-6 font-display text-2xl font-semibold">登录记录</h2>
          <div class="border border-paper/10">
            <div v-if="logs.length === 0" class="p-6 text-sm text-fog">暂无登录记录</div>
            <div v-for="log in logs" :key="log.id" class="border-b border-paper/5 p-4 last:border-0">
              <div class="flex items-center justify-between text-xs">
                <span class="font-mono text-paper/60">{{ log.loginType }}</span>
                <span :class="log.success ? 'text-acid' : 'text-ember'">{{ log.success ? '成功' : '失败' }}</span>
              </div>
              <p class="mt-2 text-xs text-paper/40">{{ log.ip }} · {{ formatDate(log.createTime) }}</p>
            </div>
          </div>
        </section>
      </div>

      <section class="mt-20 border-t border-paper/10 pt-12">
        <div class="flex items-end justify-between gap-6">
          <h2 class="font-display text-2xl font-semibold">我的收藏</h2>
          <span class="font-mono text-[10px] uppercase tracking-[0.2em] text-fog">{{ favorites.length }} ARTICLES</span>
        </div>
        <div v-if="favoritesLoading" class="mt-6 border border-paper/10 p-6 text-sm text-fog">加载中…</div>
        <div v-else-if="favorites.length" class="mt-6">
          <RouterLink
            v-for="item in favorites"
            :key="item.id"
            :to="`/journal/${item.slug}`"
            class="group flex items-center justify-between gap-6 border-t border-paper/10 py-5 last:border-b"
          >
            <div>
              <p class="font-mono text-[9px] uppercase tracking-[0.18em] text-fog">
                {{ item.categoryName || 'JOURNAL' }} · {{ formatDate(item.publishTime || item.createTime) }}
              </p>
              <h3 class="mt-2 font-display text-xl font-semibold transition-colors group-hover:text-acid">{{ item.title }}</h3>
            </div>
            <ArrowUpRight :size="18" class="shrink-0 text-paper/30 transition-colors group-hover:text-acid" />
          </RouterLink>
        </div>
        <div v-else class="mt-6 border border-paper/10 p-6 text-sm text-fog">
          还没有收藏文章。阅读时点击「收藏」即可保存到这里。
        </div>
      </section>
    </main>
  </div>
</template>

<style scoped>
.avatar-wrap {
  flex: none;
}
.avatar-upload {
  position: relative;
  display: grid;
  place-items: center;
  width: 96px;
  height: 96px;
  overflow: hidden;
  border-radius: 999px;
  border: 1px solid rgb(var(--acid-rgb) / 0.4);
  background: rgb(var(--acid-rgb) / 0.1);
  color: rgb(var(--acid-rgb));
  font-family: 'Space Grotesk', 'PingFang SC', sans-serif;
  font-size: 36px;
  font-weight: 700;
  cursor: pointer;
}
.avatar-upload img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.avatar-overlay {
  position: absolute;
  inset: 0;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 4px;
  background: rgb(var(--scrim-rgb) / 0.72);
  color: rgb(var(--scrim-text-rgb));
  font-family: 'JetBrains Mono', monospace;
  font-size: 9px;
  letter-spacing: 0.12em;
  opacity: 0;
  transition: opacity 0.2s;
}
.avatar-upload:hover .avatar-overlay,
.avatar-upload:disabled .avatar-overlay {
  opacity: 1;
}
.avatar-input {
  display: none;
}
.avatar-status {
  margin-top: 10px;
  font-size: 11px;
}
.avatar-status.pending {
  color: rgb(var(--acid-rgb));
}
.avatar-status.rejected {
  color: rgb(var(--ember-rgb));
}
</style>

<script setup lang="ts">
import { onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import { RouterLink, useRouter } from 'vue-router'
import { ArrowUpRight, Camera } from 'lucide-vue-next'
import ThemeToggle from '@/components/ThemeToggle.vue'
import BaseButton from '@/components/ui/BaseButton.vue'
import BaseInput from '@/components/ui/BaseInput.vue'
import BaseTextarea from '@/components/ui/BaseTextarea.vue'
import { changeEmail, changePassword, myLoginLogs, sendEmailCode, updateProfile, type LoginLogVO } from '@/api/auth'
import { uploadAvatar } from '@/api/avatar'
import { getMyFavorites } from '@/api/interaction'
import type { ArticleVO } from '@/api/content'
import { useAuthStore } from '@/stores/auth'
import { formatDate } from '@/lib/utils'

const auth = useAuthStore()
const router = useRouter()

const profileForm = reactive({ nickname: auth.user?.nickname || '', bio: auth.user?.bio || '' })
const avatarInput = ref<HTMLInputElement | null>(null)
const uploadingAvatar = ref(false)
const avatarMessage = ref('')
const avatarError = ref(false)
const passwordForm = reactive({ oldPassword: '', newPassword: '' })
const emailForm = reactive({ newEmail: '', code: '' })
const savingEmail = ref(false)
const emailMessage = ref('')
const emailError = ref(false)
const emailCountdown = ref(0)
let emailTimer: ReturnType<typeof setInterval> | undefined
const logs = ref<LoginLogVO[]>([])
const favorites = ref<ArticleVO[]>([])
const favoritesLoading = ref(true)
const savingProfile = ref(false)
const savingPassword = ref(false)
const profileMessage = ref('')
const profileError = ref(false)
const passwordMessage = ref('')
const passwordError = ref(false)

onMounted(async () => {
  await auth.fetchMe()
  if (auth.user) {
    profileForm.nickname = auth.user.nickname
    profileForm.bio = auth.user.bio
  }
  try {
    const result = await myLoginLogs({ page: 1, pageSize: 10 })
    logs.value = result.records
  } catch {
    // 未登录时由路由守卫处理
  }
  try {
    const result = await getMyFavorites(1, 20)
    favorites.value = result.records
  } catch {
    favorites.value = []
  } finally {
    favoritesLoading.value = false
  }
})

function pickAvatar() {
  avatarInput.value?.click()
}

async function onAvatarChange(event: Event) {
  const input = event.target as HTMLInputElement
  const file = input.files?.[0]
  input.value = ''
  if (!file) return
  if (!file.type.startsWith('image/')) {
    avatarError.value = true
    avatarMessage.value = '请选择图片文件'
    return
  }
  if (file.size > 20 * 1024 * 1024) {
    avatarError.value = true
    avatarMessage.value = '头像不能超过 20MB'
    return
  }
  uploadingAvatar.value = true
  avatarMessage.value = ''
  try {
    await uploadAvatar(file)
    await auth.fetchMe()
    avatarError.value = false
    avatarMessage.value = '头像已提交，等待管理员审核'
  } catch (e) {
    avatarError.value = true
    avatarMessage.value = (e as Error).message
  } finally {
    uploadingAvatar.value = false
  }
}

async function saveProfile() {
  profileMessage.value = ''
  profileError.value = false
  savingProfile.value = true
  try {
    await updateProfile({ ...profileForm })
    await auth.fetchMe()
    profileMessage.value = '资料已更新'
  } catch (e) {
    profileError.value = true
    profileMessage.value = (e as Error).message
  } finally {
    savingProfile.value = false
  }
}

async function savePassword() {
  passwordMessage.value = ''
  passwordError.value = false
  savingPassword.value = true
  try {
    await changePassword({ ...passwordForm })
    passwordForm.oldPassword = ''
    passwordForm.newPassword = ''
    passwordMessage.value = '密码已更新'
  } catch (e) {
    passwordError.value = true
    passwordMessage.value = (e as Error).message
  } finally {
    savingPassword.value = false
  }
}

async function sendChangeEmailCode() {
  emailMessage.value = ''
  emailError.value = false
  if (!emailForm.newEmail) {
    emailError.value = true
    emailMessage.value = '请先输入新邮箱'
    return
  }
  try {
    await sendEmailCode(emailForm.newEmail, 'CHANGE')
    emailMessage.value = '验证码已发送，请查收新邮箱'
    emailCountdown.value = 60
    emailTimer = setInterval(() => {
      emailCountdown.value -= 1
      if (emailCountdown.value <= 0 && emailTimer) clearInterval(emailTimer)
    }, 1000)
  } catch (e) {
    emailError.value = true
    emailMessage.value = (e as Error).message
  }
}

async function saveEmail() {
  emailMessage.value = ''
  emailError.value = false
  if (!emailForm.newEmail || !emailForm.code) {
    emailError.value = true
    emailMessage.value = '请完整填写新邮箱与验证码'
    return
  }
  savingEmail.value = true
  try {
    await changeEmail({ ...emailForm })
    await auth.fetchMe()
    emailForm.newEmail = ''
    emailForm.code = ''
    emailMessage.value = '邮箱已更新'
  } catch (e) {
    emailError.value = true
    emailMessage.value = (e as Error).message
  } finally {
    savingEmail.value = false
  }
}

async function handleLogout() {
  await auth.logout()
  router.push('/')
}

async function handleLogoutAll() {
  await auth.logoutAll()
  router.push('/')
}

onBeforeUnmount(() => {
  if (emailTimer) clearInterval(emailTimer)
})
</script>
