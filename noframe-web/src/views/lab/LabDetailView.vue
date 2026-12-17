<template>
  <div>
    <ReadingProgress />
    <div v-if="loading" class="container-nf loading">
      <div class="skeleton skeleton-title" />
      <div class="skeleton skeleton-cover" />
    </div>

    <div v-else-if="error" class="container-nf error-state">
      <p class="eyebrow mb-5">EXPERIMENT NOT FOUND</p>
      <h1 class="display-title text-5xl">实验不存在</h1>
      <p class="mt-5 text-fog">{{ error }}</p>
      <RouterLink to="/lab" class="mt-10 inline-block border border-paper/20 px-6 py-3 font-mono text-[10px] uppercase tracking-[0.2em] hover:border-acid hover:text-acid">
        返回 Lab
      </RouterLink>
    </div>

    <article v-else-if="lab">
      <header class="container-nf lab-hero">
        <div class="breadcrumb">
          <RouterLink to="/lab">Lab</RouterLink>
          <span>/</span>
          <span>{{ lab.category || 'Experiment' }}</span>
        </div>
        <div class="hero-grid">
          <div>
            <div class="lab-meta">
              <span>{{ lab.category || 'EXPERIMENT' }}</span>
              <span>{{ lab.viewCount }} VIEWS</span>
            </div>
            <h1>{{ lab.title }}</h1>
            <p class="summary">{{ lab.summary }}</p>
            <div class="tech">
              <span v-for="tech in lab.techStack" :key="tech">{{ tech }}</span>
            </div>
            <a v-if="lab.demoUrl" :href="lab.demoUrl" target="_blank" rel="noopener noreferrer" class="demo-link">
              打开外部演示
              <ArrowUpRight :size="16" />
            </a>
            <p v-else-if="lab.runtime === 'EXTERNAL'" class="no-demo">该实验暂未开放在线演示</p>
          </div>
          <div class="hero-cover">
            <img v-if="lab.cover" :src="lab.cover" :alt="lab.title" />
            <div v-else class="fallback"><span>LAB</span></div>
            <span class="cover-index">EXPERIMENT / {{ String(lab.id).padStart(3, '0') }}</span>
          </div>
        </div>
      </header>

      <section v-if="lab.runtime !== 'EXTERNAL' && lab.demo" class="container-nf playground-section">
        <LabPlayground
          :slug="lab.slug"
          :title="lab.title"
          :summary="lab.summary"
          :runtime="lab.runtime"
          :demo="lab.demo"
        />
      </section>

      <div class="container-nf content-layout">
        <div class="lab-content prose-noframe" v-html="html" />
        <aside class="lab-aside">
          <p class="aside-title">EXPERIMENT INFO</p>
          <div class="aside-row"><span>分类</span><span>{{ lab.category || '—' }}</span></div>
          <div class="aside-row"><span>技术</span><span>{{ lab.techStack.join(' / ') || '—' }}</span></div>
          <div class="aside-row"><span>更新时间</span><span>{{ formatDate(lab.updateTime) }}</span></div>
          <RouterLink to="/lab" class="back-link">
            <ArrowLeft :size="14" /> 返回实验室
          </RouterLink>
        </aside>
      </div>
    </article>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import { ArrowLeft, ArrowUpRight } from 'lucide-vue-next'
import ReadingProgress from '@/components/ReadingProgress.vue'
import { getLabBySlug, type LabVO } from '@/api/content'
import LabPlayground from '@/components/lab/LabPlayground.vue'
import { useMarkdown } from '@/composables/useMarkdown'
import { useSeo } from '@/composables/useSeo'
import { formatDate } from '@/lib/utils'

const route = useRoute()
const lab = ref<LabVO | null>(null)
const loading = ref(true)
const error = ref('')

const contentRef = computed(() => lab.value?.content)
const { html } = useMarkdown(contentRef)

useSeo(() => {
  const data = lab.value
  return {
    title: data ? data.title : '实验室',
    description: data?.summary,
    keywords: data?.techStack?.join(',') || '',
    image: data?.cover,
    type: 'article',
    canonical: data ? `/lab/${data.slug}` : undefined,
    jsonLd: data
      ? {
          '@context': 'https://schema.org',
          '@type': 'CreativeWork',
          name: data.title,
          description: data.summary,
          image: data.cover,
          dateModified: data.updateTime,
          author: { '@type': 'Person', name: 'NOFRAME' },
        }
      : undefined,
  }
})

onMounted(async () => {
  try {
    lab.value = await getLabBySlug(String(route.params.slug))
  } catch (e) {
    error.value = (e as Error).message
  } finally {
    loading.value = false
  }
})
</script>

<style scoped>
.playground-section {
  padding-bottom: 40px;
}
.loading {
  padding-top: 80px;
}
.skeleton {
  background: linear-gradient(90deg, rgb(var(--paper-rgb) / 0.04), rgb(var(--paper-rgb) / 0.08), rgb(var(--paper-rgb) / 0.04));
  background-size: 200% 100%;
  animation: shimmer 1.6s infinite;
}
.skeleton-title {
  height: 120px;
  width: 60%;
}
.skeleton-cover {
  height: 400px;
  margin-top: 40px;
}
@keyframes shimmer {
  0% { background-position: 200% 0; }
  100% { background-position: -200% 0; }
}
.error-state {
  padding: 120px 20px;
  min-height: 60vh;
}
.lab-hero {
  padding-top: 64px;
  padding-bottom: 56px;
}
.breadcrumb {
  display: flex;
  gap: 10px;
  margin-bottom: 36px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  letter-spacing: 0.18em;
  text-transform: uppercase;
  color: rgb(var(--paper-rgb) / 0.3);
}
.breadcrumb a {
  color: rgb(var(--paper-rgb) / 0.5);
}
.breadcrumb a:hover {
  color: rgb(var(--acid-rgb));
}
.hero-grid {
  display: grid;
  grid-template-columns: minmax(0, 1fr) minmax(0, 1fr);
  gap: 64px;
  align-items: center;
}
.lab-meta {
  display: flex;
  gap: 18px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.2em;
  color: rgb(var(--paper-rgb) / 0.35);
}
.lab-meta span:first-child {
  color: rgb(var(--acid-rgb));
}
.hero-grid h1 {
  margin: 20px 0 16px;
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: clamp(38px, 5vw, 68px);
  font-weight: 600;
  line-height: 1.04;
  letter-spacing: -0.04em;
}
.summary {
  margin: 0 0 26px;
  max-width: 500px;
  font-size: 15px;
  line-height: 1.8;
  color: rgb(var(--paper-rgb) / 0.45);
}
.tech {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  margin-bottom: 30px;
}
.tech span {
  padding: 4px 10px;
  border: 1px solid rgb(var(--paper-rgb) / 0.12);
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  color: rgb(var(--paper-rgb) / 0.5);
}
.demo-link {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 12px 24px;
  background: rgb(var(--acid-rgb));
  color: rgb(var(--on-acid-rgb));
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  letter-spacing: 0.18em;
  text-transform: uppercase;
  transition: background 0.2s;
}
.demo-link:hover {
  background: rgb(var(--paper-rgb));
  color: rgb(var(--ink-rgb));
}
.no-demo {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  color: rgb(var(--paper-rgb) / 0.25);
}
.hero-cover {
  position: relative;
}
.hero-cover img {
  width: 100%;
  aspect-ratio: 1 / 1;
  object-fit: cover;
  border: 1px solid rgb(var(--paper-rgb) / 0.1);
}
.fallback {
  display: grid;
  place-items: center;
  aspect-ratio: 1 / 1;
  border: 1px solid rgb(var(--paper-rgb) / 0.1);
  background: radial-gradient(circle at 65% 35%, rgb(var(--ember-rgb) / 0.16), transparent 55%), rgb(var(--surface-rgb));
}
.fallback span {
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 80px;
  letter-spacing: 0.2em;
  color: rgb(var(--paper-rgb) / 0.08);
}
.cover-index {
  position: absolute;
  bottom: 16px;
  right: 16px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.2em;
  color: rgb(var(--scrim-text-rgb) / 0.6);
}
.content-layout {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 260px;
  gap: 72px;
  align-items: start;
  padding-top: 24px;
  border-top: 1px solid rgb(var(--paper-rgb) / 0.1);
}
.lab-content {
  max-width: 780px;
}
.lab-aside {
  position: sticky;
  top: 108px;
}
.aside-title {
  margin: 0 0 20px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.26em;
  color: rgb(var(--paper-rgb) / 0.3);
}
.aside-row {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  padding: 12px 0;
  border-top: 1px solid rgb(var(--paper-rgb) / 0.08);
  font-size: 11px;
  color: rgb(var(--paper-rgb) / 0.4);
}
.aside-row span:last-child {
  color: rgb(var(--paper-rgb) / 0.65);
  text-align: right;
}
.back-link {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  margin-top: 24px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.16em;
  color: rgb(var(--paper-rgb) / 0.4);
}
.back-link:hover {
  color: rgb(var(--acid-rgb));
}
@media (max-width: 960px) {
  .hero-grid,
  .content-layout {
    grid-template-columns: 1fr;
    gap: 36px;
  }
  .lab-aside {
    position: static;
  }
}
</style>
