<template>
  <AuthShell>
    <p class="eyebrow mb-3">NEWSLETTER</p>
    <h2 class="display-title text-4xl md:text-5xl">退订周报</h2>
    <p class="mt-4 text-sm text-fog">
      {{ loading ? '正在处理退订请求…' : message }}
    </p>
    <p v-if="error" class="mt-4 border-l-2 border-ember pl-3 text-sm text-ember">{{ error }}</p>
    <div class="mt-8 flex gap-4">
      <RouterLink to="/" class="link-underline text-xs text-paper/50 hover:text-acid">返回首页</RouterLink>
      <RouterLink to="/profile" class="link-underline text-xs text-paper/50 hover:text-acid">个人中心</RouterLink>
    </div>
  </AuthShell>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import AuthShell from '@/components/layout/AuthShell.vue'
import { unsubscribeNewsletter } from '@/api/newsletter'

const route = useRoute()
const loading = ref(true)
const message = ref('')
const error = ref('')

onMounted(async () => {
  const token = typeof route.query.token === 'string' ? route.query.token : ''
  if (!token) {
    error.value = '退订链接缺少令牌'
    message.value = '退订未完成'
    loading.value = false
    return
  }
  try {
    await unsubscribeNewsletter({ token })
    message.value = '你已成功退订 NOFRAME 周报，不会再收到后续邮件。'
  } catch (e) {
    error.value = (e as Error).message
    message.value = '退订失败'
  } finally {
    loading.value = false
  }
})
</script>
