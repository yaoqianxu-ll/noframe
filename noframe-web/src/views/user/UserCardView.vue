<template>
  <div class="card-page container-nf">
    <header class="card-hero">
      <p class="eyebrow">NOFRAME · PERSONAL RECORD</p>
      <h1 class="display-title mt-4 text-5xl md:text-6xl">A card for you.</h1>
      <p class="card-sub">一张名片 · 可保存图片、复制链接，或直接转发给好友。</p>
    </header>

    <div v-if="loading" class="state">正在读取名片…</div>
    <div v-else-if="error" class="state error">
      <p class="eyebrow">NOT FOUND</p>
      <h2 class="display-title mt-4 text-4xl">名片不存在或已删除</h2>
      <RouterLink to="/" class="back-link">返回首页</RouterLink>
    </div>
    <ProfileShareCard
      v-else-if="profile"
      mode="page"
      :open="true"
      :profile="profile"
      :profile-url="cardUrl"
    />
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute, RouterLink } from 'vue-router'
import ProfileShareCard from '@/components/profile/ProfileShareCard.vue'
import { getPublicCard, type UserProfileVO } from '@/api/user'
import { useSeo } from '@/composables/useSeo'
import { useSiteStore } from '@/stores/site'

const route = useRoute()
const site = useSiteStore()

const profile = ref<UserProfileVO | null>(null)
const loading = ref(true)
const error = ref('')

const cardId = computed(() => Number(route.params.id))

const displayName = computed(() => profile.value?.nickname || profile.value?.username || '用户')

// 名片公开页地址：优先站点配置域名，回退当前 origin
const cardUrl = computed(() => {
  const configured = site.basic?.site_domain?.trim()
  const base = (
    configured || (typeof window !== 'undefined' ? window.location.origin : '')
  ).replace(/\/$/, '')
  return `${base}/card/${cardId.value}`
})

useSeo(() => ({
  title: profile.value ? `${displayName.value} 的 NOFRAME 名片` : 'NOFRAME 名片',
  description: profile.value?.bio?.trim() || '一张可以保存、转发给好友的 NOFRAME 个人名片。',
  canonical: `/card/${cardId.value}`,
}))

async function load() {
  loading.value = true
  error.value = ''
  try {
    profile.value = await getPublicCard(cardId.value)
  } catch {
    profile.value = null
    error.value = '名片不存在或已删除'
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  void site.ensureLoaded()
  void load()
})
</script>

<style scoped>
.card-page {
  padding-top: 64px;
  padding-bottom: 100px;
}
.card-hero {
  max-width: 640px;
  margin: 0 auto 40px;
  text-align: center;
}
.card-hero .eyebrow {
  color: rgb(var(--acid-rgb) / 0.85);
}
.card-sub {
  margin: 18px 0 0;
  font-size: 13px;
  line-height: 1.7;
  color: rgb(var(--paper-rgb) / 0.45);
}
.state {
  padding: 90px 20px;
  text-align: center;
  font-size: 13px;
  color: rgb(var(--paper-rgb) / 0.42);
}
.state.error {
  color: rgb(var(--paper-rgb) / 0.55);
}
.back-link {
  display: inline-block;
  margin-top: 24px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  letter-spacing: 0.14em;
  color: rgb(var(--paper-rgb) / 0.5);
}
.back-link:hover {
  color: rgb(var(--acid-rgb));
}
</style>
