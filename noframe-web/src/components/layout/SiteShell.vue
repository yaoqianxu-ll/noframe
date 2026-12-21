<template>
  <div class="site-shell grain flex min-h-screen flex-col bg-ink" :class="{ 'site-shell--film': isHome, 'has-announcement': announcementVisible }">
    <ClickSpark />
    <div v-if="announcementVisible" class="announcement">
      <div class="container-nf announcement-inner">
        <span class="announcement-dot" />
        <p>{{ site.announcement }}</p>
        <button aria-label="关闭公告" @click="dismissAnnouncement">
          <X :size="13" />
        </button>
      </div>
    </div>

    <SiteHeader />

    <main class="flex-1">
      <div v-if="site.maintenanceMode" class="maintenance">
        <p class="eyebrow mb-6">SYSTEM MAINTENANCE</p>
        <h1 class="display-title text-6xl md:text-8xl">维护中</h1>
        <p class="mt-8 max-w-md text-center text-sm leading-relaxed text-fog">
          {{ site.maintenanceTip || '站点正在进行维护，请稍后访问。' }}
        </p>
        <a v-if="site.contactEmail" :href="`mailto:${site.contactEmail}`" class="mt-10 border border-paper/20 px-6 py-3 font-mono text-xs uppercase tracking-widest hover:border-acid hover:text-acid">
          {{ site.contactEmail }}
        </a>
      </div>
      <RouterView v-else v-slot="{ Component }">
        <Transition name="page" mode="out-in">
          <component :is="Component" :key="route.fullPath" />
        </Transition>
      </RouterView>
    </main>

    <SiteFooter />
    <AiMascotButton />
    <InspirationQuickCapture v-if="auth.isLoggedIn" />
    <PwaInstallPrompt />
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { RouterView, useRoute } from 'vue-router'
import { X } from 'lucide-vue-next'
import SiteHeader from './SiteHeader.vue'
import SiteFooter from './SiteFooter.vue'
import AiMascotButton from '@/components/AiMascotButton.vue'
import InspirationQuickCapture from '@/components/inspiration/InspirationQuickCapture.vue'
import PwaInstallPrompt from '@/components/PwaInstallPrompt.vue'
import ClickSpark from '@/components/bits/ClickSpark.vue'
import { useSiteStore } from '@/stores/site'
import { useAuthStore } from '@/stores/auth'
import { useRealtimeStore } from '@/stores/realtime'
import { useChatStore } from '@/stores/chat'

const site = useSiteStore()
const auth = useAuthStore()
const realtime = useRealtimeStore()
const chat = useChatStore()
const route = useRoute()
const isHome = computed(() => route.name === 'home')
const dismissed = ref(sessionStorage.getItem('noframe_announcement_dismissed') === '1')

const announcementVisible = computed(() => !!site.announcement && !dismissed.value)

function dismissAnnouncement() {
  dismissed.value = true
  sessionStorage.setItem('noframe_announcement_dismissed', '1')
}

function startRealtime() {
  if (!auth.isLoggedIn) return
  realtime.connect()
  chat.init()
}

watch(
  () => auth.isLoggedIn,
  (loggedIn) => {
    if (loggedIn) {
      startRealtime()
    } else {
      realtime.disconnect()
      chat.reset()
    }
  },
)

onMounted(async () => {
  await site.ensureLoaded()
  if (auth.isLoggedIn) {
    await auth.fetchMe()
    startRealtime()
  }
})
</script>

<style scoped>
/* 日间模式：暖纸底上铺一层固定的日光/海雾渐变，让长页面不再是一条白带 */
[data-theme='light'] .site-shell {
  background-image:
    radial-gradient(82rem 46rem at 88% -10%, rgb(var(--fx-acid-rgb) / 0.13), transparent 62%),
    radial-gradient(54rem 42rem at -10% 24%, rgb(var(--fx-teal-rgb) / 0.06), transparent 64%),
    linear-gradient(180deg, rgb(var(--fx-amber-rgb) / 0.05), transparent 22%);
  background-attachment: fixed;
}
.announcement {
  border-bottom: 1px solid rgb(var(--acid-rgb) / 0.18);
  background: rgb(var(--acid-rgb) / 0.06);
}
.announcement-inner {
  display: flex;
  align-items: center;
  gap: 12px;
  min-height: 34px;
  padding-top: 6px;
  padding-bottom: 6px;
}
.announcement-dot {
  width: 6px;
  height: 6px;
  flex: none;
  border-radius: 999px;
  background: rgb(var(--acid-rgb));
  box-shadow: 0 0 10px rgb(var(--acid-rgb) / 0.8);
}
.announcement-inner p {
  flex: 1;
  margin: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: 12px;
  color: rgb(var(--paper-rgb) / 0.7);
}
.announcement-inner button {
  color: rgb(var(--paper-rgb) / 0.4);
  transition: color 0.2s;
}
.announcement-inner button:hover {
  color: rgb(var(--acid-rgb));
}
.maintenance {
  display: flex;
  min-height: 70vh;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 80px 24px;
}
.page-enter-active,
.page-leave-active {
  transition: opacity 0.3s ease, transform 0.3s ease;
}
.page-enter-from {
  opacity: 0;
  transform: translateY(12px);
}
.page-leave-to {
  opacity: 0;
  transform: translateY(-6px);
}
@media (prefers-reduced-motion: reduce) {
  .page-enter-active,
  .page-leave-active {
    transition: none;
  }
}

/* 首页首屏：让视频从导航下方一直铺到页顶，导航浮在画面上 */
.site-shell--film { --film-top: 76px; }
.site-shell--film.has-announcement { --film-top: 110px; }
.site-shell--film :deep(.site-header) {
  --paper-rgb: 242 239 233;
  --ink-rgb: 11 11 12;
  --acid-rgb: 200 255 46;
  background: linear-gradient(to bottom, rgb(9 10 8 / 0.58), rgb(9 10 8 / 0.12) 62%, transparent);
  backdrop-filter: none;
  border-bottom-color: transparent;
}
.site-shell--film :deep(.site-header.scrolled) {
  background: rgb(11 11 12 / 0.86);
  backdrop-filter: blur(18px);
  border-bottom-color: rgb(242 239 233 / 0.1);
}
.site-shell--film .announcement {
  position: relative;
  z-index: 55;
  --paper-rgb: 242 239 233;
  --ink-rgb: 11 11 12;
  --acid-rgb: 200 255 46;
  background: transparent;
  border-bottom-color: transparent;
  backdrop-filter: none;
  text-shadow: 0 1px 10px rgb(0 0 0 / 0.34);
}
</style>
