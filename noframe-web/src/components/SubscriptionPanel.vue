<template>
  <div v-if="visible" class="subscription-panel" :class="{ compact }">
    <div v-if="newsletterEnabled" class="sub-block">
      <div class="sub-head">
        <span class="sub-eyebrow">NEWSLETTER</span>
        <strong>订阅周报</strong>
      </div>
      <p class="sub-desc">
        {{ newsletterSubscribed ? `已订阅周报：${newsletterEmail}` : '每周精选近期文章，发送到你的邮箱。' }}
      </p>
      <div v-if="newsletterSubscribed" class="sub-actions">
        <BaseButton variant="outline" size="sm" :loading="busy === 'newsletter'" @click="doUnsubscribe">
          退订周报
        </BaseButton>
      </div>
      <form v-else class="sub-form" @submit.prevent="doSubscribe">
        <BaseInput v-model="email" type="email" placeholder="you@example.com" maxlength="128" />
        <BaseButton size="sm" type="submit" :loading="busy === 'newsletter'">订阅</BaseButton>
      </form>
      <p v-if="newsletterMessage" class="sub-message" :class="{ error: newsletterError }">
        {{ newsletterMessage }}
      </p>
    </div>

    <div v-if="showPush" class="sub-block">
      <div class="sub-head">
        <span class="sub-eyebrow">WEB PUSH</span>
        <strong>浏览器推送</strong>
      </div>
      <template v-if="pushState === 'unsupported'">
        <p class="sub-desc">当前浏览器不支持 Web Push。</p>
      </template>
      <template v-else-if="!pushConfig.enabled">
        <p class="sub-desc">站长尚未开启浏览器推送。</p>
      </template>
      <template v-else-if="pushState === 'denied'">
        <p class="sub-desc">通知权限已被浏览器拒绝，请在浏览器设置中允许本站通知。</p>
      </template>
      <template v-else>
        <p class="sub-desc">
          {{ pushState === 'subscribed'
            ? '已开启：新文章发布时会通过浏览器通知提醒你。'
            : '开启后，新文章发布时会通过浏览器通知提醒你（需 HTTPS）。' }}
        </p>
        <div class="sub-actions">
          <BaseButton
            v-if="pushState === 'subscribed'"
            variant="outline"
            size="sm"
            :loading="busy === 'push'"
            @click="doDisablePush"
          >
            关闭浏览器推送
          </BaseButton>
          <BaseButton v-else size="sm" :loading="busy === 'push'" @click="doEnablePush">
            开启浏览器推送
          </BaseButton>
        </div>
      </template>
      <p v-if="pushMessage" class="sub-message" :class="{ error: pushError }">{{ pushMessage }}</p>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import BaseButton from '@/components/ui/BaseButton.vue'
import BaseInput from '@/components/ui/BaseInput.vue'
import {
  getNewsletterStatus,
  getPushConfig,
  subscribeNewsletter,
  unsubscribeNewsletter,
  type PushPublicConfigVO,
} from '@/api/newsletter'
import { useAuthStore } from '@/stores/auth'
import {
  disableWebPush,
  enableWebPush,
  getPushState,
  pushSupported,
  type PushState,
} from '@/utils/webPush'

const props = withDefaults(defineProps<{
  compact?: boolean
  showPush?: boolean
}>(), {
  compact: false,
  showPush: true,
})

const auth = useAuthStore()
const newsletterEnabled = ref(false)
const newsletterSubscribed = ref(false)
const newsletterEmail = ref('')
const email = ref(auth.user?.email || '')
const newsletterMessage = ref('')
const newsletterError = ref(false)
const pushConfig = ref<PushPublicConfigVO>({ enabled: false, publicKey: '' })
const pushState = ref<PushState>('default')
const pushMessage = ref('')
const pushError = ref(false)
const busy = ref<'' | 'newsletter' | 'push'>('')

const visible = computed(() =>
  newsletterEnabled.value || (props.showPush && pushSupported() && pushConfig.value.enabled))

async function loadNewsletterStatus() {
  try {
    const status = await getNewsletterStatus()
    newsletterEnabled.value = status.enabled
    newsletterSubscribed.value = status.subscribed
    newsletterEmail.value = status.email || ''
    if (!email.value && status.email) email.value = status.email
  } catch {
    newsletterEnabled.value = false
  }
}

async function loadPushState() {
  if (!props.showPush || !pushSupported()) {
    pushState.value = 'unsupported'
    return
  }
  try {
    pushConfig.value = await getPushConfig()
    pushState.value = await getPushState()
  } catch {
    pushConfig.value = { enabled: false, publicKey: '' }
  }
}

async function doSubscribe() {
  newsletterMessage.value = ''
  newsletterError.value = false
  if (!email.value.trim()) {
    newsletterMessage.value = '请输入邮箱'
    newsletterError.value = true
    return
  }
  busy.value = 'newsletter'
  try {
    const status = await subscribeNewsletter(email.value.trim())
    newsletterSubscribed.value = status.subscribed
    newsletterEmail.value = status.email || email.value.trim()
    newsletterMessage.value = '订阅成功，下次周报会发送到你的邮箱'
  } catch (error) {
    newsletterMessage.value = (error as Error).message
    newsletterError.value = true
  } finally {
    busy.value = ''
  }
}

async function doUnsubscribe() {
  newsletterMessage.value = ''
  newsletterError.value = false
  busy.value = 'newsletter'
  try {
    await unsubscribeNewsletter({ email: newsletterEmail.value || email.value })
    newsletterSubscribed.value = false
    newsletterMessage.value = '已退订周报'
  } catch (error) {
    newsletterMessage.value = (error as Error).message
    newsletterError.value = true
  } finally {
    busy.value = ''
  }
}

async function doEnablePush() {
  pushMessage.value = ''
  pushError.value = false
  busy.value = 'push'
  try {
    await enableWebPush(pushConfig.value.publicKey)
    pushState.value = 'subscribed'
    pushMessage.value = '已开启浏览器推送'
  } catch (error) {
    pushMessage.value = (error as Error).message
    pushError.value = true
  } finally {
    busy.value = ''
  }
}

async function doDisablePush() {
  pushMessage.value = ''
  pushError.value = false
  busy.value = 'push'
  try {
    await disableWebPush()
    pushState.value = 'default'
    pushMessage.value = '已关闭浏览器推送'
  } catch (error) {
    pushMessage.value = (error as Error).message
    pushError.value = true
  } finally {
    busy.value = ''
  }
}

onMounted(async () => {
  await Promise.all([
    loadNewsletterStatus(),
    props.showPush ? loadPushState() : Promise.resolve(),
  ])
})
</script>

<style scoped>
.subscription-panel {
  display: flex;
  flex-direction: column;
  gap: 22px;
}
.subscription-panel:not(.compact) {
  border: 1px solid rgb(var(--paper-rgb) / 0.1);
  padding: 22px;
  background: rgb(var(--surface-rgb) / 0.5);
}
.sub-block {
  display: flex;
  flex-direction: column;
  gap: 10px;
}
.sub-head {
  display: flex;
  align-items: baseline;
  gap: 10px;
}
.sub-head strong {
  font-family: var(--font-display, 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif);
  font-size: 15px;
  font-weight: 600;
  color: rgb(var(--paper-rgb));
}
.sub-eyebrow {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.22em;
  color: rgb(var(--acid-rgb));
}
.sub-desc {
  margin: 0;
  font-size: 12px;
  line-height: 1.7;
  color: rgb(var(--paper-rgb) / 0.45);
}
.sub-form {
  display: flex;
  gap: 8px;
  align-items: center;
  max-width: 360px;
}
.sub-form :deep(input) {
  height: 40px;
}
.sub-actions {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
}
.sub-message {
  margin: 0;
  font-size: 11px;
  color: rgb(var(--acid-rgb));
}
.sub-message.error {
  color: rgb(var(--ember-rgb));
}
.compact {
  gap: 14px;
  margin-top: 28px;
  max-width: 380px;
}
.compact .sub-head strong {
  font-size: 13px;
}
</style>
