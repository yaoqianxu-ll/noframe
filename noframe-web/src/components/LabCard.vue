<template>
  <RouterLink :to="`/lab/${lab.slug}`" class="lab-card group">
    <div class="lab-cover">
      <img v-if="lab.cover" :src="lab.cover" :alt="lab.title" loading="lazy" />
      <div v-else class="lab-fallback"><span>LAB</span></div>
      <div class="lab-index">{{ String(index + 1).padStart(2, '0') }}</div>
      <ArrowUpRight :size="20" class="lab-arrow" />
    </div>
    <div class="lab-body">
      <div class="lab-meta">
        <span>{{ lab.category || 'EXPERIMENT' }}</span>
        <span v-if="lab.runtime && lab.runtime !== 'EXTERNAL'" class="lab-live">INTERACTIVE</span>
        <span>{{ lab.viewCount }} views</span>
      </div>
      <h3>{{ lab.title }}</h3>
      <p>{{ lab.summary }}</p>
      <div class="lab-tech">
        <span v-for="tech in lab.techStack" :key="tech">{{ tech }}</span>
      </div>
    </div>
  </RouterLink>
</template>

<script setup lang="ts">
import { RouterLink } from 'vue-router'
import { ArrowUpRight } from 'lucide-vue-next'
import type { LabVO } from '@/api/content'

defineProps<{ lab: LabVO; index: number }>()
</script>

<style scoped>
.lab-card {
  display: block;
  position: relative;
  border: 1px solid rgb(var(--paper-rgb) / 0.1);
  background: rgb(var(--surface-2-rgb));
  overflow: hidden;
  transition: border-color 0.3s;
}
.lab-card:hover {
  border-color: rgb(var(--acid-rgb) / 0.45);
}
[data-theme='light'] .lab-card {
  border-color: rgb(var(--paper-rgb) / 0.12);
  background: rgb(var(--surface-2-rgb));
  box-shadow: 0 20px 44px -36px rgb(52 43 24 / 0.32);
  transition: border-color 0.3s, box-shadow 0.3s;
}
[data-theme='light'] .lab-card:hover {
  border-color: rgb(var(--acid-rgb) / 0.5);
  box-shadow:
    9px 9px 0 rgb(var(--fx-acid-rgb) / 0.3),
    var(--fx-card-shadow);
}
[data-theme='light'] .lab-cover img {
  opacity: 0.92;
  filter: grayscale(0.15) contrast(1.02);
}
.lab-cover {
  position: relative;
  aspect-ratio: 4 / 3;
  overflow: hidden;
  background: rgb(var(--surface-rgb));
}
.lab-cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  opacity: 0.75;
  filter: grayscale(0.4);
  transition: transform 0.6s cubic-bezier(0.16, 1, 0.3, 1), opacity 0.3s, filter 0.3s;
}
.lab-card:hover .lab-cover img {
  transform: scale(1.06);
  opacity: 1;
  filter: grayscale(0);
}
.lab-fallback {
  width: 100%;
  height: 100%;
  display: grid;
  place-items: center;
  background:
    radial-gradient(circle at 70% 30%, rgb(var(--ember-rgb) / 0.18), transparent 55%),
    rgb(var(--surface-rgb));
}
.lab-fallback span {
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 48px;
  letter-spacing: 0.2em;
  color: rgb(var(--paper-rgb) / 0.1);
}
.lab-index {
  position: absolute;
  top: 14px;
  left: 14px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  color: rgb(var(--accent-on-dark-rgb));
}
.lab-arrow {
  position: absolute;
  bottom: 14px;
  right: 14px;
  color: rgb(var(--scrim-text-rgb) / 0.7);
  transition: color 0.2s, transform 0.2s;
}
.lab-card:hover .lab-arrow {
  color: rgb(var(--accent-on-dark-rgb));
  transform: rotate(45deg);
}
.lab-body {
  padding: 22px 22px 24px;
}
.lab-meta {
  display: flex;
  justify-content: space-between;
  gap: 16px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10.5px;
  letter-spacing: 0.14em;
  text-transform: uppercase;
  color: rgb(var(--paper-rgb) / 0.44);
}
.lab-meta span:first-child {
  color: rgb(var(--acid-rgb) / 0.85);
}
.lab-meta .lab-live {
  color: rgb(var(--ember-rgb));
}
.lab-meta span:last-child {
  margin-left: auto;
}
.lab-body h3 {
  margin: 12px 0 8px;
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 22px;
  font-weight: 600;
  line-height: 1.28;
  letter-spacing: -0.02em;
  color: rgb(var(--paper-rgb) / 0.94);
  transition: color 0.2s;
}
.lab-card:hover h3 {
  color: rgb(var(--acid-rgb));
}
.lab-body p {
  margin: 0 0 16px;
  color: rgb(var(--paper-rgb) / 0.54);
  font-size: 14px;
  line-height: 1.7;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
[data-theme='light'] .lab-body p {
  color: rgb(var(--paper-rgb) / 0.6);
}
.lab-tech {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  color: rgb(var(--paper-rgb) / 0.44);
}
</style>
