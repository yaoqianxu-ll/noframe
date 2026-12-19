<template>
  <Transition name="pwa-slide">
    <div v-if="visible" class="pwa-prompt" role="dialog" aria-label="安装 NOFRAME 到桌面">
      <div class="pwa-icon" aria-hidden="true">
        <img src="/icon-192.png" alt="" width="36" height="36" />
      </div>
      <div class="pwa-copy">
        <p class="pwa-title">安装 NOFRAME 到桌面</p>
        <p class="pwa-desc">像 App 一样打开，还能用系统分享把链接和图片直接存进灵感箱。</p>
      </div>
      <div class="pwa-actions">
        <button type="button" class="pwa-ghost" :disabled="installing" @click="dismiss">稍后</button>
        <button type="button" class="pwa-install" :disabled="installing" @click="install">
          {{ installing ? '安装中…' : '安装' }}
        </button>
      </div>
    </div>
  </Transition>
</template>

<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref } from 'vue'

interface BeforeInstallPromptEvent extends Event {
  prompt: () => Promise<void>
  userChoice: Promise<{ outcome: 'accepted' | 'dismissed'; platform: string }>
}

const DISMISS_KEY = 'noframe_pwa_install_dismissed'

const deferredEvent = ref<BeforeInstallPromptEvent | null>(null)
const dismissed = ref(readDismissed())
const installed = ref(false)
const installing = ref(false)
const standalone = ref(isStandalone())

const visible = ref(false)

function readDismissed(): boolean {
  try {
    return localStorage.getItem(DISMISS_KEY) === '1'
  } catch {
    return false
  }
}

function isStandalone(): boolean {
  if (typeof window === 'undefined') return false
  const displayStandalone = window.matchMedia?.('(display-mode: standalone)').matches ?? false
  const iosStandalone = (window.navigator as Navigator & { standalone?: boolean }).standalone === true
  return displayStandalone || iosStandalone
}

function syncVisible() {
  visible.value = !!deferredEvent.value && !dismissed.value && !installed.value && !standalone.value
}

function onBeforeInstallPrompt(event: Event) {
  // 阻止 Chrome 默认的迷你信息条，改为站点自己的提示卡
  event.preventDefault()
  deferredEvent.value = event as BeforeInstallPromptEvent
  syncVisible()
}

function onAppInstalled() {
  installed.value = true
  deferredEvent.value = null
  syncVisible()
}

async function install() {
  const event = deferredEvent.value
  if (!event || installing.value) return
  installing.value = true
  try {
    await event.prompt()
    const choice = await event.userChoice.catch(() => null)
    if (choice && choice.outcome === 'accepted') {
      installed.value = true
    }
    // beforeinstallprompt 事件只能使用一次，用过即作废
    deferredEvent.value = null
    syncVisible()
  } catch {
    // 用户取消或浏览器拒绝时静默失败，不打扰
    deferredEvent.value = null
    syncVisible()
  } finally {
    installing.value = false
  }
}

function dismiss() {
  dismissed.value = true
  try {
    localStorage.setItem(DISMISS_KEY, '1')
  } catch {
    // 隐私模式下忽略
  }
  syncVisible()
}

onMounted(() => {
  if (typeof window === 'undefined') return
  standalone.value = isStandalone()
  window.addEventListener('beforeinstallprompt', onBeforeInstallPrompt)
  window.addEventListener('appinstalled', onAppInstalled)
  syncVisible()
})

onBeforeUnmount(() => {
  window.removeEventListener('beforeinstallprompt', onBeforeInstallPrompt)
  window.removeEventListener('appinstalled', onAppInstalled)
})
</script>

<style scoped>
.pwa-prompt {
  position: fixed;
  left: 20px;
  bottom: 20px;
  z-index: 68;
  display: flex;
  align-items: center;
  gap: 12px;
  width: min(400px, calc(100vw - 32px));
  padding: 12px 14px;
  border: 1px solid rgb(var(--paper-rgb) / 0.16);
  background: rgb(var(--ink-rgb) / 0.94);
  backdrop-filter: blur(14px);
  -webkit-backdrop-filter: blur(14px);
  box-shadow: 0 18px 48px rgb(0 0 0 / 0.4);
}
.pwa-icon {
  flex: none;
  display: grid;
  place-items: center;
  width: 36px;
  height: 36px;
  border: 1px solid rgb(var(--paper-rgb) / 0.14);
  overflow: hidden;
}
.pwa-icon img {
  display: block;
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.pwa-copy {
  min-width: 0;
}
.pwa-title {
  margin: 0;
  font-size: 12px;
  font-weight: 600;
  color: rgb(var(--paper-rgb) / 0.9);
}
.pwa-desc {
  margin: 3px 0 0;
  font-size: 10px;
  line-height: 1.5;
  color: rgb(var(--paper-rgb) / 0.45);
}
.pwa-actions {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-left: auto;
  flex: none;
}
.pwa-ghost {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.1em;
  color: rgb(var(--paper-rgb) / 0.45);
  transition: color 0.2s;
}
.pwa-ghost:hover:not(:disabled) {
  color: rgb(var(--paper-rgb) / 0.8);
}
.pwa-install {
  padding: 6px 14px;
  border: 1px solid rgb(var(--acid-rgb) / 0.5);
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.12em;
  color: rgb(var(--acid-rgb));
  transition: background 0.2s, color 0.2s;
}
.pwa-install:hover:not(:disabled) {
  background: rgb(var(--acid-rgb));
  color: rgb(var(--on-acid-rgb));
}
.pwa-ghost:disabled,
.pwa-install:disabled {
  opacity: 0.5;
}

.pwa-slide-enter-active,
.pwa-slide-leave-active {
  transition: opacity 0.3s ease, transform 0.3s ease;
}
.pwa-slide-enter-from,
.pwa-slide-leave-to {
  opacity: 0;
  transform: translateY(12px);
}
@media (prefers-reduced-motion: reduce) {
  .pwa-slide-enter-active,
  .pwa-slide-leave-active {
    transition: none;
  }
}
@media (max-width: 640px) {
  .pwa-prompt {
    left: 12px;
    right: 12px;
    bottom: 12px;
    width: auto;
  }
  .pwa-desc {
    display: none;
  }
}
</style>
