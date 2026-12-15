<template>
  <div v-if="providers.length" class="oauth-box">
    <div class="oauth-divider">
      <span />
      <em>或使用第三方账号登录</em>
      <span />
    </div>
    <div class="oauth-buttons">
      <button
        v-for="item in providers"
        :key="item.provider"
        type="button"
        class="oauth-btn"
        :disabled="!!loading"
        @click="start(item)"
      >
        <Loader2 v-if="loading === item.provider" :size="16" class="spin" />
        <Github v-else-if="item.provider === 'GITHUB'" :size="17" />
        <span v-else class="gitee-mark">G</span>
        {{ loading === item.provider ? '跳转中…' : `${item.name} 登录` }}
      </button>
    </div>
    <p v-if="error" class="oauth-error">{{ error }}</p>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { Github, Loader2 } from 'lucide-vue-next'
import { getOAuthAuthorizeUrl, getOAuthProviders, type OAuthProviderVO } from '@/api/auth'

const props = withDefaults(defineProps<{
  redirect?: string
}>(), {
  redirect: '/',
})

const providers = ref<OAuthProviderVO[]>([])
const loading = ref('')
const error = ref('')

onMounted(async () => {
  try {
    providers.value = await getOAuthProviders()
  } catch {
    providers.value = []
  }
})

async function start(item: OAuthProviderVO) {
  if (loading.value) return
  error.value = ''
  loading.value = item.provider
  try {
    const data = await getOAuthAuthorizeUrl(item.provider, props.redirect || '/')
    window.location.href = data.authorizeUrl
  } catch (e) {
    error.value = (e as Error).message
    loading.value = ''
  }
}
</script>

<style scoped>
.oauth-box {
  margin-top: 28px;
}
.oauth-divider {
  display: flex;
  align-items: center;
  gap: 14px;
  margin-bottom: 16px;
}
.oauth-divider span {
  flex: 1;
  height: 1px;
  background: rgb(var(--paper-rgb) / 0.12);
}
.oauth-divider em {
  font-style: normal;
  font-family: 'JetBrains Mono', monospace;
  font-size: 9px;
  letter-spacing: 0.16em;
  text-transform: uppercase;
  color: rgb(var(--paper-rgb) / 0.35);
}
.oauth-buttons {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(140px, 1fr));
  gap: 12px;
}
.oauth-btn {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 9px;
  height: 46px;
  border: 1px solid rgb(var(--paper-rgb) / 0.15);
  font-family: 'JetBrains Mono', monospace;
  font-size: 11px;
  letter-spacing: 0.08em;
  color: rgb(var(--paper-rgb) / 0.75);
  transition: border-color 0.2s, color 0.2s, background 0.2s;
}
.oauth-btn:hover:not(:disabled) {
  border-color: rgb(var(--acid-rgb) / 0.55);
  color: rgb(var(--acid-rgb));
  background: rgb(var(--acid-rgb) / 0.05);
}
.oauth-btn:disabled {
  opacity: 0.55;
  cursor: default;
}
.gitee-mark {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 17px;
  height: 17px;
  border-radius: 50%;
  background: #c71d23;
  color: #fff;
  font-family: 'Space Grotesk', sans-serif;
  font-size: 11px;
  font-weight: 700;
  line-height: 1;
}
.oauth-error {
  margin: 10px 0 0;
  font-size: 12px;
  color: rgb(var(--ember-rgb));
}
.spin {
  animation: spin 0.9s linear infinite;
}
@keyframes spin {
  to {
    transform: rotate(360deg);
  }
}
</style>
