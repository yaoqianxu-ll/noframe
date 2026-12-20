<template>
  <div>
    <section v-reveal class="container-nf page-hero">
      <LightRays />
      <p class="eyebrow mb-6">COLLECTIONS / SERIES / LONG READS</p>
      <div class="hero-row">
        <h1 class="display-title text-[clamp(56px,10vw,140px)]">
          SERIES<span class="text-acid">.</span>
        </h1>
        <div class="hero-side">
          <p>把一个主题写透。这里按专栏整理成系列的文章，适合从头读到尾。</p>
          <span class="count">{{ seriesList.length }} SERIES</span>
        </div>
      </div>
    </section>

    <section v-reveal class="container-nf series-body">
      <div v-if="loading && seriesList.length === 0" class="loading-grid">
        <div v-for="i in 3" :key="i" class="skeleton-card" />
      </div>

      <div v-else-if="seriesList.length" class="series-grid">
        <RouterLink
          v-for="series in seriesList"
          :key="series.id"
          :to="`/series/${series.slug}`"
          class="series-card group"
        >
          <div class="series-cover">
            <img v-if="series.cover" :src="series.cover" :alt="series.title" loading="lazy" decoding="async" />
            <span v-else class="series-initial">{{ (series.title || 'S').slice(0, 1) }}</span>
          </div>
          <div class="series-info">
            <h2>{{ series.title }}</h2>
            <p v-if="series.description" class="series-desc">{{ series.description }}</p>
            <div class="series-foot">
              <span class="series-count">{{ series.articleCount }} 篇</span>
              <span class="series-link">进入专栏 <ArrowUpRight :size="13" /></span>
            </div>
          </div>
        </RouterLink>
      </div>

      <div v-else class="empty">
        <p class="eyebrow mb-4">NOTHING HERE YET</p>
        <h2 class="display-title text-4xl">还没有专栏</h2>
        <p class="mt-4 text-sm text-fog">专栏还在整理中，先去 Journal 看看文章吧。</p>
        <RouterLink
          to="/journal"
          class="mt-8 inline-block border border-paper/20 px-6 py-3 font-mono text-[10px] uppercase tracking-[0.2em] hover:border-acid hover:text-acid"
        >
          前往 Journal
        </RouterLink>
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { RouterLink } from 'vue-router'
import { ArrowUpRight } from 'lucide-vue-next'
import LightRays from '@/components/bits/LightRays.vue'
import { getSeriesList, type SeriesVO } from '@/api/series'
import { useSeo } from '@/composables/useSeo'
import { useSiteStore } from '@/stores/site'

const site = useSiteStore()
const seriesList = ref<SeriesVO[]>([])
const loading = ref(false)

useSeo(() => ({
  title: 'Series · 专栏',
  description: site.siteDescription || 'NOFRAME 的文章专栏与系列。',
  keywords: site.siteKeywords,
  canonical: '/series',
}))

async function load() {
  loading.value = true
  try {
    seriesList.value = await getSeriesList()
  } catch {
    // 加载失败保持空状态
  } finally {
    loading.value = false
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
  max-width: 300px;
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
.series-body {
  min-height: 400px;
  padding-top: 24px;
  padding-bottom: 80px;
  border-top: 1px solid rgb(var(--paper-rgb) / 0.1);
}
.series-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(320px, 1fr));
  gap: 24px;
}
.series-card {
  display: flex;
  flex-direction: column;
  overflow: hidden;
  border: 1px solid rgb(var(--paper-rgb) / 0.1);
  transition: border-color 0.25s, background 0.25s, transform 0.25s;
}
.series-card:hover {
  border-color: rgb(var(--acid-rgb) / 0.45);
  background: rgb(var(--paper-rgb) / 0.02);
  transform: translateY(-2px);
}
.series-cover {
  position: relative;
  display: grid;
  place-items: center;
  aspect-ratio: 16 / 8;
  overflow: hidden;
  background: linear-gradient(135deg, rgb(var(--acid-rgb) / 0.14), rgb(var(--paper-rgb) / 0.04));
  border-bottom: 1px solid rgb(var(--paper-rgb) / 0.08);
}
.series-cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 0.4s;
}
.series-card:hover .series-cover img {
  transform: scale(1.04);
}
.series-initial {
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 64px;
  font-weight: 600;
  color: rgb(var(--acid-rgb) / 0.55);
}
.series-info {
  display: flex;
  flex-direction: column;
  flex: 1;
  padding: 22px 24px 24px;
}
.series-info h2 {
  margin: 0;
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 22px;
  font-weight: 600;
  line-height: 1.3;
  letter-spacing: -0.02em;
  transition: color 0.2s;
}
.series-card:hover .series-info h2 {
  color: rgb(var(--acid-rgb));
}
.series-desc {
  margin: 12px 0 0;
  font-size: 13px;
  line-height: 1.75;
  color: rgb(var(--paper-rgb) / 0.45);
  display: -webkit-box;
  -webkit-line-clamp: 3;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.series-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 20px;
  padding-top: 16px;
  border-top: 1px solid rgb(var(--paper-rgb) / 0.08);
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  letter-spacing: 0.12em;
  color: rgb(var(--paper-rgb) / 0.4);
}
.series-link {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  color: rgb(var(--paper-rgb) / 0.5);
  transition: color 0.2s;
}
.series-card:hover .series-link {
  color: rgb(var(--acid-rgb));
}
.loading-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(320px, 1fr));
  gap: 24px;
}
.skeleton-card {
  height: 300px;
  background: linear-gradient(90deg, rgb(var(--paper-rgb) / 0.04), rgb(var(--paper-rgb) / 0.08), rgb(var(--paper-rgb) / 0.04));
  background-size: 200% 100%;
  animation: shimmer 1.6s infinite;
}
@keyframes shimmer {
  0% { background-position: 200% 0; }
  100% { background-position: -200% 0; }
}
.empty {
  padding: 90px 0;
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
}
</style>
