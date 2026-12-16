<template>
  <RouterLink :to="`/journal/${article.slug}`" class="article-row group">
    <span class="row-index">{{ String(index + 1).padStart(2, '0') }}</span>
    <div class="row-main">
      <div class="row-meta">
        <span v-if="article.categoryName" class="category">{{ article.categoryName }}</span>
        <span>{{ formatDate(article.publishTime || article.createTime) }}</span>
        <span v-if="article.location" class="row-location">
          <MapPin :size="11" /> 发布地址 {{ article.location }}
        </span>
        <span>{{ formatNumber(article.viewCount) }} 阅读</span>
      </div>
      <h3 class="row-title">{{ article.title }}</h3>
      <p v-if="article.summary" class="row-summary">{{ article.summary }}</p>
      <div class="row-tags">
        <span v-for="tag in article.tags" :key="tag.id">#{{ tag.name }}</span>
      </div>
    </div>
    <div class="row-side">
      <img v-if="article.cover" :src="article.cover" :alt="article.title" loading="lazy" />
      <span class="row-arrow"><ArrowUpRight :size="22" /></span>
    </div>
  </RouterLink>
</template>

<script setup lang="ts">
import { RouterLink } from 'vue-router'
import { ArrowUpRight, MapPin } from 'lucide-vue-next'
import type { ArticleVO } from '@/api/content'
import { formatDate, formatNumber } from '@/lib/utils'

defineProps<{ article: ArticleVO; index: number }>()
</script>

<style scoped>
.article-row {
  display: grid;
  grid-template-columns: 52px minmax(0, 1fr) 140px;
  gap: 24px;
  align-items: center;
  padding: 30px 0;
  border-top: 1px solid rgb(var(--paper-rgb) / 0.1);
  transition: background 0.25s, padding 0.25s;
}
.article-row:last-child {
  border-bottom: 1px solid rgb(var(--paper-rgb) / 0.1);
}
.article-row:hover {
  background: rgb(var(--paper-rgb) / 0.025);
}
.row-index {
  align-self: flex-start;
  padding-top: 4px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 11px;
  color: rgb(var(--paper-rgb) / 0.3);
  transition: color 0.2s;
}
.article-row:hover .row-index {
  color: rgb(var(--acid-rgb));
}
.row-meta {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 16px;
  row-gap: 6px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  letter-spacing: 0.14em;
  text-transform: uppercase;
  color: rgb(var(--paper-rgb) / 0.44);
}
.row-meta .category {
  color: rgb(var(--acid-rgb));
}
.row-location {
  display: inline-flex;
  align-items: center;
  gap: 4px;
}
.row-title {
  margin: 12px 0 8px;
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: clamp(22px, 2.4vw, 32px);
  font-weight: 600;
  line-height: 1.24;
  letter-spacing: -0.025em;
  color: rgb(var(--paper-rgb) / 0.94);
  transition: color 0.2s;
}
.article-row:hover .row-title {
  color: rgb(var(--acid-rgb));
}
.row-summary {
  max-width: 640px;
  margin: 0;
  color: rgb(var(--paper-rgb) / 0.54);
  font-size: 14px;
  line-height: 1.7;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.row-tags {
  display: flex;
  gap: 12px;
  margin-top: 14px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  color: rgb(var(--paper-rgb) / 0.38);
}
.row-side {
  position: relative;
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: 14px;
}
.row-side img {
  width: 108px;
  height: 72px;
  object-fit: cover;
  border-radius: 4px;
  filter: grayscale(0.4);
  transition: filter 0.3s, transform 0.3s;
}
.article-row:hover .row-side img {
  filter: grayscale(0);
  transform: scale(1.03);
}
.row-arrow {
  width: 38px;
  height: 38px;
  display: grid;
  place-items: center;
  border: 1px solid rgb(var(--paper-rgb) / 0.15);
  border-radius: 999px;
  color: rgb(var(--paper-rgb) / 0.5);
  transition: color 0.2s, border-color 0.2s, transform 0.2s;
}
.article-row:hover .row-arrow {
  color: rgb(var(--acid-rgb));
  border-color: rgb(var(--acid-rgb) / 0.5);
  transform: rotate(45deg);
}
@media (max-width: 768px) {
  .article-row {
    grid-template-columns: 28px minmax(0, 1fr);
    gap: 12px;
    padding: 22px 0;
  }
  .row-side {
    display: none;
  }
}
</style>
