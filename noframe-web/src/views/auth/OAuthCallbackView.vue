<template>
  <AuthShell>
    <p class="eyebrow mb-3">OAUTH CALLBACK</p>
    <h2 class="display-title text-4xl md:text-5xl">{{ loading ? '正在登录' : (error ? '登录未完成' : '登录成功') }}</h2>
    <p class="mt-4 text-sm text-fog">
      {{ loading ? '正在验证第三方账号信息…' : (error || '正在进入 NOFRAME…') }}
    </p>
    <p v-if="error" class="mt-6 border-l-2 border-ember pl-3 text-sm text-ember">{{ error }}</p>
    <div class="mt-8 flex gap-4">
      <RouterLink to="/login" class="link-underline text-xs text-paper/70 hover:text-acid">返回登录</RouterLink>
      <RouterLink to="/" class="link-underline text-xs text-paper/50 hover:text-acid">返回首页</RouterLink>
    </div>
  </AuthShell>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import AuthShell from '@/components/layout/AuthShell.vue'
import { exchangeOAuthCode } from '@/api/auth'
import { useAuthStore } from '@/stores/auth'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const loading = ref(true)
const error = ref('')

onMounted(async () => {
  const queryError = typeof route.query.error === 'string' ? route.query.error : ''
  const code = typeof route.query.code === 'string' ? route.query.code : ''
  if (queryError) {
    error.value = queryError
    loading.value = false
    return
  }
  if (!code) {
    error.value = '缺少登录交换码'
    loading.value = false
    return
  }
  try {
    const data = await exchangeOAuthCode(code)
    auth.setSession(data.session)
    await router.replace(data.redirect || '/')
  } catch (e) {
    error.value = (e as Error).message
  } finally {
    loading.value = false
  }
})
</script>
