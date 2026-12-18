<template>
  <div>
    <div v-if="loading" class="container-nf detail-loading">
      <div class="skeleton skeleton-title" />
      <div class="skeleton skeleton-line" v-for="i in 5" :key="i" />
    </div>

    <div v-else-if="error" class="container-nf detail-error">
      <p class="eyebrow mb-5">NOT FOUND / 404</p>
      <h1 class="display-title text-5xl">专栏不存在</h1>
      <p class="mt-5 text-fog">{{ error }}</p>
      <RouterLink
        to="/series"
        class="mt-10 inline-block border border-paper/20 px-6 py-3 font-mono text-[10px] uppercase tracking-[0.2em] hover:border-acid hover:text-acid"
      >
        返回全部专栏
      </RouterLink>
    </div>

    <template v-else-if="detail">
      <section v-reveal class="container-nf page-hero">
        <LightRays />
        <div class="breadcrumb">
          <RouterLink to="/series">Series</RouterLink>
          <span>/</span>
          <span>{{ detail.series.title }}</span>
        </div>
        <div class="hero-row">
          <h1 class="display-title text-[clamp(44px,8vw,110px)]">{{ detail.series.title }}</h1>
          <div class="hero-side">
            <p v-if="detail.series.description">{{ detail.series.description }}</p>
            <div class="hero-actions">
              <span class="count">{{ detail.articles.length }} ARTICLES</span>
              <button
                class="sub-btn"
                :class="{ active: subscribed }"
                :disabled="subscribing"
                @click="toggleSubscribe"
              >
                {{ subscribed ? '已订阅' : '订阅专栏' }}
              </button>
            </div>
            <small v-if="subscribeFeedback" class="sub-feedback">{{ subscribeFeedback }}</small>
          </div>
        </div>
      </section>

      <section class="container-nf series-body">
        <div v-if="detail.articles.length" class="article-list">
          <RouterLink
            v-for="(item, index) in detail.articles"
            :key="item.id"
            :to="`/journal/${item.slug}`"
            class="article-item group"
          >
            <span class="article-index">{{ String(index + 1).padStart(2, '0') }}</span>
            <div class="article-main">
              <h2>{{ item.title }}</h2>
              <p v-if="item.summary" class="article-summary">{{ item.summary }}</p>
              <div class="article-meta">
                <time>{{ formatDate(item.publishTime) }}</time>
                <span class="dot">·</span>
                <span>{{ formatNumber(item.viewCount) }} 阅读</span>
              </div>
            </div>
            <span class="article-arrow"><ArrowUpRight :size="16" /></span>
          </RouterLink>
        </div>
        <div v-else class="empty">
          <p class="eyebrow mb-4">EMPTY SERIES</p>
          <h2 class="display-title text-4xl">专栏还没有文章</h2>
          <p class="mt-4 text-sm text-fog">文章正在整理中，敬请期待。</p>
          <RouterLink
            to="/series"
            class="mt-8 inline-block border border-paper/20 px-6 py-3 font-mono text-[10px] uppercase tracking-[0.2em] hover:border-acid hover:text-acid"
          >
            返回全部专栏
          </RouterLink>
        </div>
      </section>
    </template>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { ArrowUpRight } from 'lucide-vue-next'
import LightRays from '@/components/bits/LightRays.vue'
import { getSeriesDetail, type SeriesDetailVO } from '@/api/series'
import { getSubscriptionStatus, subscribeTarget, unsubscribeTarget } from '@/api/subscription'
import { useAuthStore } from '@/stores/auth'
import { useSeo } from '@/composables/useSeo'
import { formatDate, formatNumber } from '@/lib/utils'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const detail = ref<SeriesDetailVO | null>(null)
const loading = ref(true)
const error = ref('')
const subscribed = ref(false)
const subscribing = ref(false)
const subscribeFeedback = ref('')
let feedbackTimer = 0

const slug = computed(() => String(route.params.slug ?? ''))

useSeo(() => {
  const data = detail.value
  return {
    title: data ? `${data.series.title} · 专栏` : '专栏',
    description: data?.series.description || 'NOFRAME 的文章专栏。',
    image: data?.series.cover,
    canonical: data ? `/series/${data.series.slug}` : '/series',
  }
})

async function load() {
  loading.value = true
  error.value = ''
  subscribed.value = false
  subscribeFeedback.value = ''
  try {
    detail.value = await getSeriesDetail(slug.value)
    await loadSubscription()
  } catch (e) {
    detail.value = null
    error.value = (e as Error).message || '专栏不存在或已隐藏'
  } finally {
    loading.value = false
  }
}

/** 已登录时读取当前用户对该专栏的订阅状态 */
async function loadSubscription() {
  const seriesId = detail.value?.series.id
  if (!auth.isLoggedIn || !seriesId) return
  try {
    const status = await getSubscriptionStatus('SERIES', seriesId)
    subscribed.value = status.subscribed
  } catch {
    subscribed.value = false
  }
}

function flashFeedback(message: string) {
  subscribeFeedback.value = message
  window.clearTimeout(feedbackTimer)
  if (message) {
    feedbackTimer = window.setTimeout(() => {
      subscribeFeedback.value = ''
    }, 3200)
  }
}

async function toggleSubscribe() {
  const seriesId = detail.value?.series.id
  if (!seriesId || subscribing.value) return
  if (!auth.isLoggedIn) {
    void router.push({ name: 'login', query: { redirect: route.fullPath } })
    return
  }
  subscribing.value = true
  flashFeedback('')
  try {
    if (subscribed.value) {
      await unsubscribeTarget('SERIES', seriesId)
      subscribed.value = false
      flashFeedback('已取消订阅')
    } else {
      await subscribeTarget('SERIES', seriesId)
      subscribed.value = true
      flashFeedback('订阅成功，专栏更新时会通知你')
    }
  } catch (e) {
    flashFeedback((e as Error).message || '操作失败，请稍后再试')
  } finally {
    subscribing.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.page-hero {
  position: relative;
  isolation: isolate;
  padding-top: 72px;
  padding-bottom: 40px;
}
.breadcrumb {
  display: flex;
  gap: 10px;
  margin-bottom: 28px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  letter-spacing: 0.18em;
  text-transform: uppercase;
  color: rgb(var(--paper-rgb) / 0.3);
}
.breadcrumb a {
  color: rgb(var(--paper-rgb) / 0.5);
  transition: color 0.2s;
}
.breadcrumb a:hover {
  color: rgb(var(--acid-rgb));
}
.hero-row {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 32px;
}
.hero-row h1 {
  margin: 0;
}
.hero-side {
  max-width: 320px;
  padding-bottom: 14px;
}
.hero-side p {
  margin: 0 0 16px;
  font-size: 14px;
  line-height: 1.8;
  color: rgb(var(--paper-rgb) / 0.55);
}
.count {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  letter-spacing: 0.2em;
  color: rgb(var(--acid-rgb));
}
.hero-actions {
  display: flex;
  align-items: center;
  gap: 16px;
  flex-wrap: wrap;
}
.sub-btn {
  padding: 9px 18px;
  border: 1px solid rgb(var(--paper-rgb) / 0.24);
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  letter-spacing: 0.18em;
  text-transform: uppercase;
  color: rgb(var(--paper-rgb) / 0.7);
  transition: all 0.2s;
}
.sub-btn:hover:not(:disabled) {
  border-color: rgb(var(--acid-rgb) / 0.6);
  color: rgb(var(--acid-rgb));
}
.sub-btn.active {
  border-color: rgb(var(--acid-rgb));
  color: rgb(var(--acid-rgb));
  background: rgb(var(--acid-rgb) / 0.06);
}
.sub-btn:disabled {
  opacity: 0.45;
}
.sub-feedback {
  display: block;
  margin-top: 10px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  letter-spacing: 0.1em;
  color: rgb(var(--paper-rgb) / 0.45);
}
.series-body {
  min-height: 400px;
  padding-top: 24px;
  padding-bottom: 80px;
  border-top: 1px solid rgb(var(--paper-rgb) / 0.1);
}
.article-list {
  display: flex;
  flex-direction: column;
}
.article-item {
  display: flex;
  align-items: flex-start;
  gap: 24px;
  padding: 26px 20px;
  border-bottom: 1px solid rgb(var(--paper-rgb) / 0.08);
  transition: border-color 0.2s, background 0.2s;
}
.article-item:hover {
  border-color: rgb(var(--acid-rgb) / 0.35);
  background: rgb(var(--paper-rgb) / 0.02);
}
.article-index {
  flex: none;
  width: 48px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 22px;
  font-weight: 600;
  color: rgb(var(--paper-rgb) / 0.22);
  transition: color 0.2s;
}
.article-item:hover .article-index {
  color: rgb(var(--acid-rgb));
}
.article-main {
  flex: 1;
  min-width: 0;
}
.article-main h2 {
  margin: 0;
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 21px;
  font-weight: 600;
  line-height: 1.35;
  letter-spacing: -0.02em;
  transition: color 0.2s;
}
.article-item:hover .article-main h2 {
  color: rgb(var(--acid-rgb));
}
.article-summary {
  margin: 10px 0 0;
  font-size: 13px;
  line-height: 1.7;
  color: rgb(var(--paper-rgb) / 0.45);
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.article-meta {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-top: 14px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.12em;
  color: rgb(var(--paper-rgb) / 0.32);
}
.dot {
  color: rgb(var(--paper-rgb) / 0.2);
}
.article-arrow {
  flex: none;
  display: grid;
  place-items: center;
  width: 34px;
  height: 34px;
  margin-top: 4px;
  border: 1px solid rgb(var(--paper-rgb) / 0.12);
  color: rgb(var(--paper-rgb) / 0.4);
  transition: all 0.2s;
}
.article-item:hover .article-arrow {
  border-color: rgb(var(--acid-rgb) / 0.6);
  color: rgb(var(--acid-rgb));
}
.detail-loading {
  padding-top: 100px;
  padding-bottom: 80px;
}
.skeleton {
  background: linear-gradient(90deg, rgb(var(--paper-rgb) / 0.04), rgb(var(--paper-rgb) / 0.08), rgb(var(--paper-rgb) / 0.04));
  background-size: 200% 100%;
  animation: shimmer 1.6s infinite;
}
.skeleton-title {
  height: 90px;
  width: 60%;
  margin-bottom: 40px;
}
.skeleton-line {
  height: 16px;
  margin-bottom: 14px;
}
@keyframes shimmer {
  0% { background-position: 200% 0; }
  100% { background-position: -200% 0; }
}
.detail-error {
  padding: 120px 20px;
  min-height: 60vh;
}
.empty {
  padding: 80px 0;
  text-align: center;
}
@media (max-width: 768px) {
  .page-hero {
    padding-top: 40px;
  }
  .hero-row {
    flex-direction: column;
    align-items: flex-start;
  }
  .article-item {
    gap: 14px;
    padding: 20px 8px;
  }
  .article-index {
    width: 34px;
    font-size: 18px;
  }
}
</style>
