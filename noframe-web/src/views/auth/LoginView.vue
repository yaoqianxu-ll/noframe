<template>
  <AuthShell>
    <p class="eyebrow mb-3">WELCOME BACK</p>
    <h2 class="display-title text-4xl md:text-5xl">登录</h2>
    <p class="mt-3 text-sm text-fog">回到你的数字实验室。</p>

    <div class="mt-8 flex border-b border-paper/10">
      <button
        v-for="tab in tabs"
        :key="tab.value"
        class="relative mr-8 pb-3 font-mono text-[11px] uppercase tracking-[0.2em] transition-colors"
        :class="mode === tab.value ? 'text-acid' : 'text-paper/40 hover:text-paper'"
        @click="mode = tab.value"
      >
        {{ tab.label }}
        <span v-if="mode === tab.value" class="absolute bottom-[-1px] left-0 h-px w-full bg-acid" />
      </button>
    </div>

    <form class="mt-8 space-y-5" @submit.prevent="submit">
      <div>
        <label class="mb-2 block font-mono text-[10px] uppercase tracking-[0.22em] text-paper/45">
          {{ mode === 'password' ? '邮箱 / 用户名' : '邮箱' }}
        </label>
        <BaseInput
          v-model="account"
          :type="mode === 'password' ? 'text' : 'email'"
          :placeholder="mode === 'password' ? 'you@example.com 或 username' : 'you@example.com'"
          :autocomplete="mode === 'password' ? 'username' : 'email'"
        />
      </div>

      <div v-if="mode === 'password'">
        <label class="mb-2 block font-mono text-[10px] uppercase tracking-[0.22em] text-paper/45">密码</label>
        <BaseInput v-model="password" type="password" placeholder="输入密码" autocomplete="current-password" />
      </div>

      <div v-else>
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

      <p v-if="error" class="border-l-2 border-ember pl-3 text-sm text-ember">{{ error }}</p>
      <p v-if="notice" class="border-l-2 border-acid pl-3 text-sm text-acid">{{ notice }}</p>

      <BaseButton class="w-full" size="lg" type="submit" :loading="auth.loading">
        {{ mode === 'password' ? '密码登录' : '验证码登录' }}
      </BaseButton>
    </form>

    <div class="mt-6 flex items-center justify-between text-xs text-paper/40">
      <RouterLink to="/register" class="link-underline hover:text-acid">注册账号</RouterLink>
      <RouterLink to="/register?mode=reset" class="link-underline hover:text-acid">忘记密码？</RouterLink>
    </div>
  </AuthShell>
</template>

<script setup lang="ts">
import { onBeforeUnmount, ref } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import AuthShell from '@/components/layout/AuthShell.vue'
import BaseInput from '@/components/ui/BaseInput.vue'
import BaseButton from '@/components/ui/BaseButton.vue'
import { sendEmailCode } from '@/api/auth'
import { useAuthStore } from '@/stores/auth'

const auth = useAuthStore()
const router = useRouter()
const route = useRoute()

const mode = ref<'password' | 'code'>('password')
const tabs = [
  { label: '密码登录', value: 'password' as const },
  { label: '验证码登录', value: 'code' as const },
]
const account = ref('')
const password = ref('')
const code = ref('')
const error = ref('')
const notice = ref('')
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
  if (!account.value) {
    error.value = '请先输入邮箱'
    return
  }
  try {
    await sendEmailCode(account.value, 'LOGIN')
    notice.value = '验证码已发送，请查收邮箱'
    startCountdown()
  } catch (e) {
    error.value = (e as Error).message
  }
}

async function submit() {
  error.value = ''
  notice.value = ''
  if (!account.value) {
    error.value = '请输入邮箱或用户名'
    return
  }
  try {
    if (mode.value === 'password') {
      if (!password.value) {
        error.value = '请输入密码'
        return
      }
      await auth.loginWithPassword(account.value, password.value)
    } else {
      if (!code.value) {
        error.value = '请输入验证码'
        return
      }
      await auth.loginWithCode(account.value, code.value)
    }
    const redirect = typeof route.query.redirect === 'string' ? route.query.redirect : '/'
    await router.push(redirect)
  } catch (e) {
    error.value = (e as Error).message
  }
}

onBeforeUnmount(() => {
  if (timer) clearInterval(timer)
})
</script>
