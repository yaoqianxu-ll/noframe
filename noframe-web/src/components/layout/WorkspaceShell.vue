<template>
  <div class="flex min-h-screen flex-col bg-ink">
    <SiteHeader />
    <main class="flex-1">
      <RouterView />
    </main>
  </div>
</template>

<script setup lang="ts">
import { onMounted, watch } from 'vue'
import { RouterView, useRouter } from 'vue-router'
import SiteHeader from './SiteHeader.vue'
import { useSiteStore } from '@/stores/site'
import { useAuthStore } from '@/stores/auth'
import { useRealtimeStore } from '@/stores/realtime'
import { useChatStore } from '@/stores/chat'

const router = useRouter()
const site = useSiteStore()
const auth = useAuthStore()
const realtime = useRealtimeStore()
const chat = useChatStore()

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
      void router.push({ path: '/login', query: { redirect: router.currentRoute.value.fullPath } })
    }
  },
)

onMounted(async () => {
  await site.ensureLoaded()
  if (!auth.isLoggedIn) {
    await router.push({ path: '/login', query: { redirect: router.currentRoute.value.fullPath } })
    return
  }
  await auth.fetchMe()
  startRealtime()
})
</script>
