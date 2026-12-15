<template>
  <RouterLink :to="`/works/${project.slug}`" class="project-card group">
    <div class="cover">
      <img v-if="project.cover" :src="project.cover" :alt="project.title" loading="lazy" />
      <div v-else class="cover-fallback">
        <span>{{ String(index + 1).padStart(2, '0') }}</span>
      </div>
      <div class="cover-overlay">
        <span>查看项目</span>
        <ArrowUpRight :size="20" />
      </div>
      <span v-if="project.isFeatured" class="featured">FEATURED</span>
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

defineProps<{ project: ProjectVO; index: number }>()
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
  font-size: 8px;
  letter-spacing: 0.2em;
}
.body {
  padding: 22px;
}
.meta {
  display: flex;
  justify-content: space-between;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.16em;
  text-transform: uppercase;
  color: rgb(var(--paper-rgb) / 0.35);
}
.body h3 {
  margin: 12px 0 8px;
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 22px;
  font-weight: 600;
  letter-spacing: -0.02em;
  transition: color 0.2s;
}
.project-card:hover h3 {
  color: rgb(var(--acid-rgb));
}
.body p {
  margin: 0 0 16px;
  color: rgb(var(--paper-rgb) / 0.45);
  font-size: 13px;
  line-height: 1.7;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.tech {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}
.tech span {
  padding: 3px 8px;
  border: 1px solid rgb(var(--paper-rgb) / 0.12);
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  color: rgb(var(--paper-rgb) / 0.5);
}
</style>
