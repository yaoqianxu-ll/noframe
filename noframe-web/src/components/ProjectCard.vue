<template>
  <RouterLink :to="`/works/${project.slug}`" class="project-card group" :class="`project-card--${variant}`">
    <div class="cover">
      <img v-if="project.cover" :src="project.cover" :alt="project.title" loading="lazy" />
      <div v-else class="cover-fallback">
        <span>{{ String(index + 1).padStart(2, '0') }}</span>
      </div>
      <div class="cover-overlay">
        <span>查看项目</span>
        <ArrowUpRight :size="20" />
      </div>
      <span v-if="project.isFeatured && variant !== 'compact'" class="featured">FEATURED</span>
    </div>
    <div class="body">
      <div class="meta">
        <span>{{ project.tags?.[0]?.name || 'PROJECT' }}</span>
        <span>{{ project.viewCount }} views</span>
      </div>
      <h3>{{ project.title }}</h3>
      <p>{{ project.summary }}</p>
      <div class="tech">
        <span v-for="tech in project.techStack" :key="tech">{{ tech }}</span>
      </div>
    </div>
  </RouterLink>
</template>

<script setup lang="ts">
import { RouterLink } from 'vue-router'
import { ArrowUpRight } from 'lucide-vue-next'
import type { ProjectVO } from '@/api/content'

withDefaults(defineProps<{
  project: ProjectVO
  index: number
  variant?: 'default' | 'featured' | 'compact'
}>(), {
  variant: 'default',
})
</script>

<style scoped>
.project-card {
  display: flex;
  flex-direction: column;
  border: 1px solid rgb(var(--paper-rgb) / 0.1);
  background: rgb(var(--paper-rgb) / 0.015);
  transition: border-color 0.3s, transform 0.3s;
}
.project-card:hover {
  border-color: rgb(var(--acid-rgb) / 0.4);
  transform: translateY(-4px);
}
[data-theme='light'] .project-card {
  background: rgb(var(--surface-rgb));
  border-color: rgb(var(--paper-rgb) / 0.12);
  box-shadow: 0 20px 44px -36px rgb(52 43 24 / 0.35);
  transition: border-color 0.3s, transform 0.3s, box-shadow 0.3s;
}
[data-theme='light'] .project-card:hover {
  border-color: rgb(var(--acid-rgb) / 0.5);
  box-shadow:
    9px 9px 0 rgb(var(--fx-acid-rgb) / 0.32),
    var(--fx-card-shadow);
}
[data-theme='light'] .cover img {
  filter: grayscale(0.15) contrast(1.02);
}
.cover {
  position: relative;
  aspect-ratio: 16 / 10;
  overflow: hidden;
  background: rgb(var(--surface-rgb));
}
.cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  filter: grayscale(0.35);
  transition: transform 0.6s cubic-bezier(0.16, 1, 0.3, 1), filter 0.4s;
}
.project-card:hover .cover img {
  transform: scale(1.05);
  filter: grayscale(0);
}
.cover-fallback {
  width: 100%;
  height: 100%;
  display: grid;
  place-items: center;
  background:
    radial-gradient(circle at 30% 70%, rgb(var(--acid-rgb) / 0.14), transparent 55%),
    rgb(var(--surface-rgb));
}
.cover-fallback span {
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 72px;
  font-weight: 700;
  color: rgb(var(--paper-rgb) / 0.08);
}
.cover-overlay {
  position: absolute;
  inset: 0;
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  padding: 18px;
  background: linear-gradient(180deg, transparent 40%, rgb(var(--scrim-rgb) / 0.75));
  opacity: 0;
  transition: opacity 0.3s;
}
.cover-overlay span {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  letter-spacing: 0.22em;
  text-transform: uppercase;
  color: rgb(var(--accent-on-dark-rgb));
  transform: translateY(6px);
  transition: transform 0.3s;
}
.cover-overlay svg {
  color: rgb(var(--accent-on-dark-rgb));
}
.project-card:hover .cover-overlay {
  opacity: 1;
}
.project-card:hover .cover-overlay span {
  transform: translateY(0);
}
.featured {
  position: absolute;
  top: 14px;
  left: 14px;
  padding: 4px 8px;
  background: rgb(var(--acid-rgb));
  color: rgb(var(--on-acid-rgb));
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.18em;
}
.body {
  display: flex;
  flex: 1;
  flex-direction: column;
  padding: 22px;
}
.meta {
  display: flex;
  justify-content: space-between;
  gap: 16px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10.5px;
  letter-spacing: 0.14em;
  text-transform: uppercase;
  color: rgb(var(--paper-rgb) / 0.42);
}
.meta span:first-child {
  color: rgb(var(--acid-rgb) / 0.85);
}
.body h3 {
  margin: 12px 0 8px;
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 22px;
  font-weight: 600;
  line-height: 1.28;
  letter-spacing: -0.02em;
  color: rgb(var(--paper-rgb) / 0.94);
  transition: color 0.2s;
}
.project-card:hover h3 {
  color: rgb(var(--acid-rgb));
}
.body p {
  margin: 0 0 16px;
  color: rgb(var(--paper-rgb) / 0.54);
  font-size: 14px;
  line-height: 1.7;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
[data-theme='light'] .body p {
  color: rgb(var(--paper-rgb) / 0.6);
}
.tech {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  margin-top: auto;
}
.tech span {
  padding: 3px 8px;
  border: 1px solid rgb(var(--paper-rgb) / 0.12);
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  color: rgb(var(--paper-rgb) / 0.55);
}

/* 精选：横向主视觉，占据整行，作为作品区的视觉锚点 */
.project-card--featured {
  display: grid;
  grid-template-columns: minmax(0, 1.4fr) minmax(0, 0.9fr);
}
.project-card--featured .cover {
  aspect-ratio: auto;
  height: 100%;
  min-height: 380px;
}
.project-card--featured .body {
  justify-content: center;
  padding: clamp(24px, 3vw, 40px);
}
.project-card--featured .body h3 {
  margin-top: 16px;
  font-size: clamp(26px, 2.2vw, 32px);
}
.project-card--featured .body p {
  max-width: 60ch;
  font-size: 14.5px;
  line-height: 1.75;
}
.project-card--featured .tech {
  margin-top: 24px;
}
.project-card--featured .tech span {
  font-size: 10.5px;
  padding: 4px 9px;
}

/* 次级作品：标准纵向卡片，两列排布 */
.project-card--compact {
  display: flex;
  flex-direction: column;
}
.project-card--compact .cover {
  aspect-ratio: 16 / 9.5;
  height: auto;
  min-height: 0;
}
.project-card--compact .body {
  padding: 20px 22px 22px;
}
.project-card--compact .body h3 {
  margin: 10px 0 6px;
  font-size: 21px;
}
.project-card--compact .body p {
  margin-bottom: 14px;
  font-size: 13.5px;
  -webkit-line-clamp: 2;
}
.project-card--compact .tech {
  display: flex;
}
@media (max-width: 1080px) {
  .project-card--featured {
    grid-template-columns: minmax(0, 1fr);
  }
  .project-card--featured .cover {
    aspect-ratio: 16 / 9.5;
    min-height: 0;
  }
}
@media (max-width: 720px) {
  .project-card--compact .body h3 {
    font-size: 20px;
  }
}
</style>
