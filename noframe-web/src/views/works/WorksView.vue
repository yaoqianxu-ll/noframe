<template>
  <div>
    <section v-reveal class="container-nf page-hero">
      <LightRays />
      <p class="eyebrow mb-6">PROJECTS / PRODUCTS / PLAYGROUND</p>
      <div class="hero-row">
        <h1 class="display-title text-[clamp(64px,11vw,160px)]">WORKS<span class="text-acid">.</span></h1>
        <div class="hero-side">
          <p>{{ site.siteDescription || '把想法变成可以触摸的东西。' }}</p>
          <span class="count">{{ total }} PROJECTS</span>
        </div>
      </div>
    </section>

    <section v-if="featured" v-reveal class="container-nf featured-wrap">
      <RouterLink :to="`/works/${featured.slug}`" class="featured-project group">
        <div class="featured-cover">
          <img v-if="featured.cover" :src="featured.cover" :alt="featured.title" />
          <div v-else class="featured-fallback"><span>FEATURED</span></div>
          <span class="featured-label">FEATURED PROJECT</span>
        </div>
        <div class="featured-content">
          <div class="meta">
            <span>SORT 01</span>
            <span>{{ featured.viewCount }} VIEWS</span>
          </div>
          <h2>{{ featured.title }}</h2>
          <p>{{ featured.summary }}</p>
          <div class="tech">
            <span v-for="tech in featured.techStack" :key="tech">{{ tech }}</span>
          </div>
          <div class="featured-links">
            <span v-if="featured.demoUrl" class="ext">DEMO ↗</span>
            <span v-if="featured.githubUrl" class="ext">GITHUB ↗</span>
            <span class="view">查看项目 <ArrowUpRight :size="16" /></span>
          </div>
        </div>
      </RouterLink>
    </section>

    <section v-reveal class="container-nf all-works">
      <div class="list-head">
        <span class="eyebrow">ALL PROJECTS</span>
        <span class="eyebrow">{{ projects.length }} ITEMS</span>
      </div>
      <div v-if="loading" class="loading-grid">
        <div v-for="i in 4" :key="i" class="skeleton-card" />
      </div>
      <div v-else-if="projects.length" class="works-grid">
        <ProjectCard v-for="(project, index) in projects" :key="project.id" :project="project" :index="index" />
      </div>
      <div v-else class="empty">
        <p class="eyebrow mb-4">WORK IN PROGRESS</p>
        <h2 class="display-title text-4xl">作品正在路上</h2>
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { RouterLink } from 'vue-router'
import { ArrowUpRight } from 'lucide-vue-next'
import ProjectCard from '@/components/ProjectCard.vue'
import { pageProjects, type ProjectVO } from '@/api/content'
import LightRays from '@/components/bits/LightRays.vue'
import { useSiteStore } from '@/stores/site'
import { useSeo } from '@/composables/useSeo'

const site = useSiteStore()
const loading = ref(true)
const projects = ref<ProjectVO[]>([])
const total = ref(0)

const featured = computed(() => projects.value.find((project) => project.isFeatured === 1) || projects.value[0])

useSeo(() => ({
  title: 'Works · 作品',
  description: 'NOFRAME 的个人项目与作品。',
  keywords: site.siteKeywords,
  canonical: '/works',
}))

onMounted(async () => {
  try {
    const data = await pageProjects({ page: 1, pageSize: 50 })
    projects.value = data.records
    total.value = data.total
  } catch {
    // 保持空状态
  } finally {
    loading.value = false
  }
})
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
.featured-wrap {
  margin-bottom: 96px;
}
.featured-project {
  display: grid;
  grid-template-columns: 1.35fr 0.9fr;
  border: 1px solid rgb(var(--paper-rgb) / 0.12);
  overflow: hidden;
  transition: border-color 0.3s;
}
.featured-project:hover {
  border-color: rgb(var(--acid-rgb) / 0.4);
}
.featured-cover {
  position: relative;
  aspect-ratio: 16 / 10;
  overflow: hidden;
  background: rgb(var(--surface-rgb));
}
.featured-cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  filter: grayscale(0.25);
  transition: transform 0.7s cubic-bezier(0.16, 1, 0.3, 1), filter 0.4s;
}
.featured-project:hover .featured-cover img {
  transform: scale(1.04);
  filter: grayscale(0);
}
.featured-fallback {
  display: grid;
  place-items: center;
  height: 100%;
  background: radial-gradient(circle at 30% 70%, rgb(var(--acid-rgb) / 0.16), transparent 55%), rgb(var(--surface-rgb));
}
.featured-fallback span {
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 40px;
  letter-spacing: 0.2em;
  color: rgb(var(--paper-rgb) / 0.1);
}
.featured-label {
  position: absolute;
  top: 18px;
  left: 18px;
  padding: 5px 10px;
  background: rgb(var(--acid-rgb));
  color: rgb(var(--on-acid-rgb));
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 8px;
  letter-spacing: 0.2em;
}
.featured-content {
  padding: 40px;
  display: flex;
  flex-direction: column;
  justify-content: center;
}
.meta {
  display: flex;
  justify-content: space-between;
  gap: 16px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  letter-spacing: 0.16em;
  color: rgb(var(--paper-rgb) / 0.42);
}
.featured-content h2 {
  margin: 20px 0 14px;
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: clamp(26px, 2.4vw, 34px);
  font-weight: 600;
  line-height: 1.22;
  letter-spacing: -0.025em;
  color: rgb(var(--paper-rgb) / 0.95);
  transition: color 0.2s;
}
.featured-project:hover h2 {
  color: rgb(var(--acid-rgb));
}
.featured-content p {
  margin: 0 0 22px;
  font-size: 14px;
  line-height: 1.8;
  color: rgb(var(--paper-rgb) / 0.56);
}
.tech {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  margin-bottom: 32px;
}
.tech span {
  padding: 4px 9px;
  border: 1px solid rgb(var(--paper-rgb) / 0.12);
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  color: rgb(var(--paper-rgb) / 0.55);
}
.featured-links {
  display: flex;
  align-items: center;
  gap: 20px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  letter-spacing: 0.16em;
}
.ext {
  color: rgb(var(--paper-rgb) / 0.42);
}
.view {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  margin-left: auto;
  color: rgb(var(--acid-rgb));
}
.list-head {
  display: flex;
  justify-content: space-between;
  padding-bottom: 20px;
  border-bottom: 1px solid rgb(var(--paper-rgb) / 0.1);
  margin-bottom: 28px;
}
.works-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 20px;
}
.loading-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 20px;
}
.skeleton-card {
  aspect-ratio: 16 / 10;
  background: linear-gradient(90deg, rgb(var(--paper-rgb) / 0.04), rgb(var(--paper-rgb) / 0.08), rgb(var(--paper-rgb) / 0.04));
  background-size: 200% 100%;
  animation: shimmer 1.6s infinite;
}
@keyframes shimmer {
  0% { background-position: 200% 0; }
  100% { background-position: -200% 0; }
}
.empty {
  padding: 100px 0;
  text-align: center;
  border-top: 1px solid rgb(var(--paper-rgb) / 0.1);
}
@media (max-width: 960px) {
  .featured-project {
    grid-template-columns: 1fr;
  }
  .works-grid,
  .loading-grid {
    grid-template-columns: 1fr;
  }
  .hero-row {
    flex-direction: column;
    align-items: flex-start;
  }
  .page-hero {
    padding-top: 40px;
  }
}
</style>
