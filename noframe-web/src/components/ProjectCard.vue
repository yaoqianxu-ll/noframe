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
  border: 1px solid rgba(242, 239, 233, 0.1);
  background: rgba(242, 239, 233, 0.015);
  transition: border-color 0.3s, transform 0.3s;
}
.project-card:hover {
  border-color: rgba(200, 255, 46, 0.4);
  transform: translateY(-4px);
}
.cover {
  position: relative;
  aspect-ratio: 16 / 10;
  overflow: hidden;
  background: #131315;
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
    radial-gradient(circle at 30% 70%, rgba(200, 255, 46, 0.14), transparent 55%),
    #131315;
}
.cover-fallback span {
  font-family: 'Space Grotesk', sans-serif;
  font-size: 72px;
  font-weight: 700;
  color: rgba(242, 239, 233, 0.08);
}
.cover-overlay {
  position: absolute;
  inset: 0;
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  padding: 18px;
  background: linear-gradient(180deg, transparent 40%, rgba(11, 11, 12, 0.75));
  opacity: 0;
  transition: opacity 0.3s;
}
.cover-overlay span {
  font-family: 'JetBrains Mono', monospace;
  font-size: 10px;
  letter-spacing: 0.22em;
  text-transform: uppercase;
  color: #c8ff2e;
  transform: translateY(6px);
  transition: transform 0.3s;
}
.cover-overlay svg {
  color: #c8ff2e;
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
  background: #c8ff2e;
  color: #0b0b0c;
  font-family: 'JetBrains Mono', monospace;
  font-size: 8px;
  letter-spacing: 0.2em;
}
.body {
  padding: 22px;
}
.meta {
  display: flex;
  justify-content: space-between;
  font-family: 'JetBrains Mono', monospace;
  font-size: 9px;
  letter-spacing: 0.16em;
  text-transform: uppercase;
  color: rgba(242, 239, 233, 0.35);
}
.body h3 {
  margin: 12px 0 8px;
  font-family: 'Space Grotesk', 'PingFang SC', sans-serif;
  font-size: 22px;
  font-weight: 600;
  letter-spacing: -0.02em;
  transition: color 0.2s;
}
.project-card:hover h3 {
  color: #c8ff2e;
}
.body p {
  margin: 0 0 16px;
  color: rgba(242, 239, 233, 0.45);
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
  border: 1px solid rgba(242, 239, 233, 0.12);
  font-family: 'JetBrains Mono', monospace;
  font-size: 9px;
  color: rgba(242, 239, 233, 0.5);
}
</style>
