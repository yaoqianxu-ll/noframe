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
        <svg
          v-else-if="item.provider === 'GITHUB'"
          class="oauth-logo oauth-logo--github"
          viewBox="0 0 24 24"
          fill="currentColor"
          aria-hidden="true"
        >
          <path d="M10.226 17.284c-2.965-.36-5.054-2.493-5.054-5.256 0-1.123.404-2.336 1.078-3.144-.292-.741-.247-2.314.09-2.965.898-.112 2.111.36 2.83 1.01.853-.269 1.752-.404 2.853-.404 1.1 0 1.999.135 2.807.382.696-.629 1.932-1.1 2.83-.988.315.606.36 2.179.067 2.942.72.854 1.101 2 1.101 3.167 0 2.763-2.089 4.852-5.098 5.234.763.494 1.28 1.572 1.28 2.807v2.336c0 .674.561 1.056 1.235.786 4.066-1.55 7.255-5.615 7.255-10.646C23.5 6.188 18.334 1 11.978 1 5.62 1 .5 6.188.5 12.545c0 4.986 3.167 9.12 7.435 10.669.606.225 1.19-.18 1.19-.786V20.63a2.9 2.9 0 0 1-1.078.224c-1.483 0-2.359-.808-2.987-2.313-.247-.607-.517-.966-1.034-1.033-.27-.023-.359-.135-.359-.27 0-.27.45-.471.898-.471.652 0 1.213.404 1.797 1.235.45.651.921.943 1.483.943.561 0 .92-.202 1.437-.719.382-.381.674-.718.944-.943" />
        </svg>
        <svg
          v-else-if="item.provider === 'GITEE'"
          class="oauth-logo oauth-logo--gitee"
          viewBox="0 0 90 90"
          aria-hidden="true"
        >
          <circle cx="44.8544363" cy="44.8544363" r="44.8544363" fill="#C71D23" />
          <path fill="#FFFFFF" d="M67.558546,39.8714292 L42.0857966,39.8714292 C40.8627004,39.8720094 39.8710953,40.8633548 39.8701949,42.0864508 L39.8687448,47.623783 C39.867826,48.8471055 40.8592652,49.8390642 42.0825879,49.8393845 C42.0827874,49.8393846 42.0829869,49.8393846 42.0831864,49.8387862 L57.5909484,49.838657 C58.8142711,49.8386283 59.8059783,50.830319 59.8059885,52.0536417 C59.8059885,52.0536479 59.8059885,52.053654 59.8059701,52.0536602 L59.8059701,52.6073539 L59.8059701,52.6073539 L59.8059701,53.161115 C59.8059701,56.8310831 56.8308731,59.80618 53.160905,59.80618 L32.1165505,59.80618 C30.8934034,59.806119 29.9018373,58.8145802 29.9017425,57.5914331 L29.9011625,36.5491188 C29.9008781,32.8791508 32.8758931,29.9039718 36.5458611,29.9038706 C36.5459222,29.9038706 36.5459833,29.9038706 36.5460443,29.9040538 L67.5523638,29.9040538 C68.77515,29.9026795 69.7666266,28.9118177 69.7687593,27.6890325 L69.7721938,22.1516997 C69.774326,20.928378 68.7832423,19.9360642 67.5599198,19.9353054 C67.5594619,19.9353051 67.5590039,19.935305 67.558546,19.9366784 L36.5479677,19.9366784 C27.3730474,19.9366784 19.935305,27.3744208 19.935305,36.549341 L19.935305,67.558546 C19.935305,68.7818687 20.927004,69.7735676 22.1503267,69.7735676 L54.8224984,69.7735676 C63.079746,69.7735676 69.7735676,63.079746 69.7735676,54.8224984 L69.7735676,42.0864509 C69.7735676,40.8631282 68.7818687,39.8714292 67.558546,39.8714292 Z" />
        </svg>
        <svg
          v-else-if="item.provider === 'GOOGLE'"
          class="oauth-logo oauth-logo--google"
          viewBox="0 0 48 48"
          aria-hidden="true"
        >
          <path fill="#EA4335" d="M24 9.5c3.54 0 6.71 1.22 9.21 3.6l6.85-6.85C35.9 2.38 30.47 0 24 0 14.62 0 6.51 5.38 2.56 13.22l7.98 6.19C12.43 13.72 17.74 9.5 24 9.5z" />
          <path fill="#4285F4" d="M46.98 24.55c0-1.57-.15-3.09-.38-4.55H24v9.02h12.94c-.58 2.96-2.26 5.48-4.78 7.18l7.73 6c4.51-4.18 7.09-10.36 7.09-17.65z" />
          <path fill="#FBBC05" d="M10.53 28.59c-.48-1.45-.76-2.99-.76-4.59s.27-3.14.76-4.59l-7.98-6.19C.92 16.46 0 20.12 0 24c0 3.88.92 7.54 2.56 10.78l7.97-6.19z" />
          <path fill="#34A853" d="M24 48c6.48 0 11.93-2.13 15.89-5.81l-7.73-6c-2.15 1.45-4.92 2.3-8.16 2.3-6.26 0-11.57-4.22-13.47-9.91l-7.98 6.19C6.51 42.62 14.62 48 24 48z" />
        </svg>
        <svg
          v-else
          class="oauth-logo oauth-logo--qq"
          viewBox="0 0 24 24"
          fill="currentColor"
          aria-hidden="true"
        >
          <path d="M21.395 15.035a40 40 0 0 0-.803-2.264l-1.079-2.695c.001-.032.014-.562.014-.836C19.526 4.632 17.351 0 12 0S4.474 4.632 4.474 9.241c0 .274.013.804.014.836l-1.08 2.695a39 39 0 0 0-.802 2.264c-1.021 3.283-.69 4.643-.438 4.673.54.065 2.103-2.472 2.103-2.472 0 1.469.756 3.387 2.394 4.771-.612.188-1.363.479-1.845.835-.434.32-.379.646-.301.778.343.578 5.883.369 7.482.189 1.6.18 7.14.389 7.483-.189.078-.132.132-.458-.301-.778-.483-.356-1.233-.646-1.846-.836 1.637-1.384 2.393-3.302 2.393-4.771 0 0 1.563 2.537 2.103 2.472.251-.03.581-1.39-.438-4.673" />
        </svg>
        {{ loading === item.provider ? '跳转中…' : `使用 ${item.name} 登录` }}
      </button>
    </div>
    <p v-if="error" class="oauth-error">{{ error }}</p>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { Loader2 } from 'lucide-vue-next'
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
  display: flex;
  flex-direction: column;
  gap: 10px;
}
.oauth-btn {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 10px;
  width: 100%;
  height: 48px;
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
.oauth-logo {
  width: 17px;
  height: 17px;
  flex: none;
}
.oauth-logo--gitee,
.oauth-logo--google,
.oauth-logo--qq {
  width: 18px;
  height: 18px;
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
