<template>
  <div>
    <ReadingProgress />
    <div v-if="loading" class="container-nf loading">
      <div class="skeleton skeleton-title" />
      <div class="skeleton skeleton-cover" />
    </div>

    <div v-else-if="error" class="container-nf error-state">
      <p class="eyebrow mb-5">PROJECT NOT FOUND</p>
      <h1 class="display-title text-5xl">作品不存在</h1>
      <p class="mt-5 text-fog">{{ error }}</p>
      <RouterLink to="/works" class="mt-10 inline-block border border-paper/20 px-6 py-3 font-mono text-[10px] uppercase tracking-[0.2em] hover:border-acid hover:text-acid">
        返回 Works
      </RouterLink>
    </div>

    <article v-else-if="project">
      <header class="container-nf project-hero">
        <div class="breadcrumb">
          <RouterLink to="/works">Works</RouterLink>
          <span>/</span>
          <span>{{ project.title }}</span>
        </div>
        <div class="hero-grid">
          <div>
            <div class="project-meta">
              <span v-if="project.isFeatured">FEATURED</span>
              <span>SORT {{ String(project.sort).padStart(2, '0') }}</span>
              <span>{{ project.viewCount }} VIEWS</span>
            </div>
            <h1>{{ project.title }}</h1>
            <p class="summary">{{ project.summary }}</p>
            <div class="tech">
              <span v-for="tech in project.techStack" :key="tech">{{ tech }}</span>
            </div>
            <div class="links">
              <a v-if="project.demoUrl" :href="project.demoUrl" target="_blank" rel="noopener noreferrer" class="link-primary">
                在线演示 <ArrowUpRight :size="15" />
              </a>
              <a v-if="project.githubUrl" :href="project.githubUrl" target="_blank" rel="noopener noreferrer" class="link-ghost">
                GitHub
              </a>
            </div>
          </div>
          <div class="hero-cover">
            <img v-if="project.cover" :src="project.cover" :alt="project.title" />
            <div v-else class="fallback"><span>N</span></div>
          </div>
        </div>
      </header>

      <div class="container-nf content-layout">
        <div class="project-content prose-noframe" v-html="html" />
        <aside class="project-aside">
          <p class="aside-title">PROJECT INFO</p>
          <div class="aside-row"><span>项目标签</span><span>{{ project.tags?.map((t) => t.name).join(' / ') || '—' }}</span></div>
          <div class="aside-row"><span>最近更新</span><span>{{ formatDate(project.updateTime) }}</span></div>
          <div class="aside-row"><span>浏览</span><span>{{ project.viewCount }}</span></div>
          <RouterLink to="/works" class="back-link">
            <ArrowLeft :size="14" /> 返回作品列表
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
import { getProjectBySlug, type ProjectVO } from '@/api/content'
import { useMarkdown } from '@/composables/useMarkdown'
import { useSeo } from '@/composables/useSeo'
import { formatDate } from '@/lib/utils'

const route = useRoute()
const project = ref<ProjectVO | null>(null)
const loading = ref(true)
const error = ref('')

const contentRef = computed(() => project.value?.content)
const { html } = useMarkdown(contentRef)

useSeo(() => {
  const data = project.value
  return {
    title: data ? data.title : '作品',
    description: data?.summary,
    keywords: data?.techStack?.join(',') || '',
    image: data?.cover,
    type: 'article',
    canonical: data ? `/works/${data.slug}` : undefined,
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
    project.value = await getProjectBySlug(String(route.params.slug))
  } catch (e) {
    error.value = (e as Error).message
  } finally {
    loading.value = false
  }
})
</script>

<style scoped>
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
  height: 420px;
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
.project-hero {
  padding-top: 64px;
  padding-bottom: 64px;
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
  grid-template-columns: minmax(0, 1fr) minmax(0, 0.9fr);
  gap: 64px;
  align-items: center;
}
.project-meta {
  display: flex;
  gap: 18px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.2em;
  color: rgb(var(--paper-rgb) / 0.35);
}
.project-meta span:first-child {
  color: rgb(var(--acid-rgb));
}
.hero-grid h1 {
  margin: 20px 0 16px;
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: clamp(40px, 5.5vw, 76px);
  font-weight: 600;
  line-height: 1.02;
  letter-spacing: -0.045em;
}
.summary {
  margin: 0 0 26px;
  max-width: 520px;
  font-size: 15px;
  line-height: 1.8;
  color: rgb(var(--paper-rgb) / 0.45);
}
.tech {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  margin-bottom: 32px;
}
.tech span {
  padding: 4px 10px;
  border: 1px solid rgb(var(--paper-rgb) / 0.12);
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  color: rgb(var(--paper-rgb) / 0.5);
}
.links {
  display: flex;
  gap: 12px;
}
.link-primary,
.link-ghost {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  padding: 12px 22px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  letter-spacing: 0.18em;
  text-transform: uppercase;
  transition: all 0.2s;
}
.link-primary {
  background: rgb(var(--acid-rgb));
  color: rgb(var(--on-acid-rgb));
}
.link-primary:hover {
  background: rgb(var(--paper-rgb));
  color: rgb(var(--ink-rgb));
}
.link-ghost {
  border: 1px solid rgb(var(--paper-rgb) / 0.16);
  color: rgb(var(--paper-rgb) / 0.6);
}
.link-ghost:hover {
  border-color: rgb(var(--acid-rgb));
  color: rgb(var(--acid-rgb));
}
.hero-cover img {
  width: 100%;
  aspect-ratio: 4 / 3;
  object-fit: cover;
  border: 1px solid rgb(var(--paper-rgb) / 0.1);
  filter: grayscale(0.15);
}
.fallback {
  display: grid;
  place-items: center;
  aspect-ratio: 4 / 3;
  border: 1px solid rgb(var(--paper-rgb) / 0.1);
  background: radial-gradient(circle at 30% 70%, rgb(var(--acid-rgb) / 0.14), transparent 55%), rgb(var(--surface-rgb));
}
.fallback span {
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 120px;
  color: rgb(var(--paper-rgb) / 0.08);
}
.content-layout {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 260px;
  gap: 72px;
  align-items: start;
  padding-top: 24px;
  border-top: 1px solid rgb(var(--paper-rgb) / 0.1);
}
.project-content {
  max-width: 780px;
}
.project-aside {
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
  transition: color 0.2s;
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
  .project-aside {
    position: static;
  }
}
</style>
