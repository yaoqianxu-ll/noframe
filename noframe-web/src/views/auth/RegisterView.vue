<template>
  <AuthShell>
    <p class="eyebrow mb-3">{{ isResetMode ? 'RESET PASSWORD' : 'JOIN THE LAB' }}</p>
    <h2 class="display-title text-4xl md:text-5xl">{{ isResetMode ? '重置密码' : '注册' }}</h2>
    <p class="mt-3 text-sm text-fog">
      {{ isResetMode ? '通过邮箱验证码重新设置密码。' : '创建账号，开始记录你的数字世界。' }}
    </p>

    <form class="mt-8 space-y-5" @submit.prevent="submit">
      <div>
        <label class="mb-2 block font-mono text-[10px] uppercase tracking-[0.22em] text-paper/45">邮箱</label>
        <BaseInput v-model="email" type="email" placeholder="you@example.com" autocomplete="email" />
      </div>

      <div>
        <label class="mb-2 block font-mono text-[10px] uppercase tracking-[0.22em] text-paper/45">邮箱验证码</label>
        <div class="flex gap-3">
          <BaseInput v-model="code" placeholder="6 位验证码" inputmode="numeric" maxlength="6" />
          <button
            type="button"
            class="h-12 shrink-0 whitespace-nowrap border border-paper/15 px-4 font-mono text-[10px] uppercase tracking-[0.16em] transition-colors hover:border-acid hover:text-acid disabled:opacity-40"
            :disabled="countdown > 0"
            @click="sendCode"
          >
            {{ countdown > 0 ? `${countdown}s` : '获取验证码' }}
          </button>
        </div>
      </div>

      <Transition name="auth-swap">
        <div v-if="!isResetMode" key="profile" class="space-y-5">
          <div>
            <label class="mb-2 block font-mono text-[10px] uppercase tracking-[0.22em] text-paper/45">用户名</label>
            <BaseInput v-model="username" placeholder="用于登录，如 noframe_lab" maxlength="20" autocomplete="username" />
            <p class="mt-2 text-[11px] text-paper/35">4-20 位，字母开头，仅支持字母、数字和下划线</p>
          </div>
          <div>
            <label class="mb-2 block font-mono text-[10px] uppercase tracking-[0.22em] text-paper/45">昵称（可选）</label>
            <BaseInput v-model="nickname" placeholder="你的昵称，默认使用用户名" maxlength="32" />
          </div>
        </div>
      </Transition>

      <div>
        <label class="mb-2 block font-mono text-[10px] uppercase tracking-[0.22em] text-paper/45">
          {{ isResetMode ? '新密码' : '密码' }}
        </label>
        <BaseInput v-model="password" type="password" placeholder="至少 8 位" autocomplete="new-password" />
      </div>

      <div>
        <label class="mb-2 block font-mono text-[10px] uppercase tracking-[0.22em] text-paper/45">确认密码</label>
        <BaseInput v-model="confirmPassword" type="password" placeholder="再次输入密码" autocomplete="new-password" />
      </div>

      <p v-if="error" class="border-l-2 border-ember pl-3 text-sm text-ember">{{ error }}</p>
      <p v-if="notice" class="border-l-2 border-acid pl-3 text-sm text-acid">{{ notice }}</p>

      <BaseButton class="w-full" size="lg" type="submit" :loading="submitting">
        {{ isResetMode ? '重置密码' : '创建账号' }}
      </BaseButton>
    </form>

    <OAuthButtons v-if="!isResetMode" redirect="/" />

    <p class="mt-6 text-xs text-paper/40">
      已有账号？
      <RouterLink to="/login" class="link-underline text-paper/70 hover:text-acid">返回登录</RouterLink>
    </p>
  </AuthShell>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, ref } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import AuthShell from '@/components/layout/AuthShell.vue'
import BaseInput from '@/components/ui/BaseInput.vue'
import BaseButton from '@/components/ui/BaseButton.vue'
import OAuthButtons from '@/components/auth/OAuthButtons.vue'
import { resetPassword, sendEmailCode } from '@/api/auth'
import { useAuthStore } from '@/stores/auth'
import { useToast } from '@/composables/useToast'

const auth = useAuthStore()
const toast = useToast()
const TOAST_DURATION = 1500
const route = useRoute()
const router = useRouter()
const isResetMode = computed(() => route.query.mode === 'reset')

const email = ref('')
const code = ref('')
const username = ref('')
const nickname = ref('')
const password = ref('')
const confirmPassword = ref('')
const error = ref('')
const notice = ref('')
const submitting = ref(false)
const countdown = ref(0)
let timer: ReturnType<typeof setInterval> | undefined

function startCountdown(seconds = 60) {
  countdown.value = seconds
  timer = setInterval(() => {
    countdown.value -= 1
    if (countdown.value <= 0 && timer) clearInterval(timer)
  }, 1000)
}

async function sendCode() {
  error.value = ''
  notice.value = ''
  if (!email.value) {
    toast.error('请先输入邮箱', TOAST_DURATION)
    return
  }
  try {
    await sendEmailCode(email.value, isResetMode.value ? 'RESET' : 'REGISTER')
    toast.success('验证码已发送，请查收邮箱', TOAST_DURATION)
    startCountdown()
  } catch (e) {
    toast.error((e as Error).message, TOAST_DURATION)
  }
}

async function submit() {
  error.value = ''
  notice.value = ''
  if (!email.value || !code.value || !password.value) {
    error.value = '请完整填写邮箱、验证码与密码'
    return
  }
  if (!isResetMode.value && !username.value) {
    error.value = '请输入用户名'
    return
  }
  if (!isResetMode.value && !/^[a-zA-Z][a-zA-Z0-9_]{3,19}$/.test(username.value.trim())) {
    error.value = '用户名需以字母开头，长度 4-20 位，仅支持字母、数字和下划线'
    return
  }
  if (password.value !== confirmPassword.value) {
    error.value = '两次输入的密码不一致'
    return
  }
  if (password.value.length < 8) {
    error.value = '密码长度至少 8 位'
    return
  }
  submitting.value = true
  try {
    if (isResetMode.value) {
      await resetPassword({ email: email.value, code: code.value, newPassword: password.value })
      notice.value = '密码已重置，即将跳转到登录页'
      setTimeout(() => router.push('/login'), 1200)
    } else {
      await auth.register({
        email: email.value,
        username: username.value.trim(),
        code: code.value,
        password: password.value,
        nickname: nickname.value || undefined,
      })
      await router.push('/')
    }
  } catch (e) {
    error.value = (e as Error).message
  } finally {
    submitting.value = false
  }
}

onBeforeUnmount(() => {
  if (timer) clearInterval(timer)
})
</script>

<style scoped>
.auth-swap-enter-active,
.auth-swap-leave-active {
  transition:
    opacity 0.24s ease,
    transform 0.24s ease;
}
.auth-swap-enter-from {
  opacity: 0;
  transform: translateY(10px);
}
.auth-swap-leave-to {
  opacity: 0;
  transform: translateY(-8px);
}
@media (prefers-reduced-motion: reduce) {
  .auth-swap-enter-active,
  .auth-swap-leave-active {
    transition: none;
  }
}
</style>
