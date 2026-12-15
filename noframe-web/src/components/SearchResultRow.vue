<template>
  <RouterLink :to="to" class="search-row group">
    <span class="row-index">{{ String(index + 1).padStart(2, '0') }}</span>
    <div class="row-main">
      <div class="row-meta">
        <span class="type-badge">{{ typeLabel }}</span>
        <span v-if="result.categoryName">{{ result.categoryName }}</span>
        <span v-if="result.publishTime">{{ formatDate(result.publishTime) }}</span>
        <span>{{ formatNumber(result.viewCount) }} 阅读</span>
      </div>
      <h3 class="row-title">
        <template v-for="(part, i) in titleSegments" :key="`t-${i}`">
          <mark v-if="part.hit">{{ part.text }}</mark>
          <template v-else>{{ part.text }}</template>
        </template>
      </h3>
      <p v-if="summarySegments.length" class="row-summary">
        <template v-for="(part, i) in summarySegments" :key="`s-${i}`">
          <mark v-if="part.hit">{{ part.text }}</mark>
          <template v-else>{{ part.text }}</template>
        </template>
      </p>
      <div class="row-tags">
        <span v-if="result.authorName" class="author">BY {{ result.authorName }}</span>
        <span v-for="tag in result.tags" :key="tag">#{{ tag }}</span>
      </div>
    </div>
    <div class="row-side">
      <img v-if="result.cover" :src="result.cover" :alt="result.title" loading="lazy" />
      <span class="row-arrow"><ArrowUpRight :size="22" /></span>
    </div>
  </RouterLink>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { RouterLink } from 'vue-router'
import { ArrowUpRight } from 'lucide-vue-next'
import type { SearchResultVO } from '@/api/content'
import { formatDate, formatNumber } from '@/lib/utils'

const props = defineProps<{ result: SearchResultVO; index: number }>()

const PRE_TAG = '[[H]]'
const POST_TAG = '[[/H]]'

interface Segment {
  text: string
  hit: boolean
}

const to = computed(() => {
  switch (props.result.type) {
    case 'NOTE':
      return `/notes/${props.result.slug}`
    case 'PROJECT':
      return `/works/${props.result.slug}`
    default:
      return `/journal/${props.result.slug}`
  }
})

const typeLabel = computed(() => {
  switch (props.result.type) {
    case 'NOTE':
      return 'NOTE'
    case 'PROJECT':
      return 'WORKS'
    default:
      return 'JOURNAL'
  }
})

const titleSegments = computed(() => segments(props.result.highlightTitle || props.result.title))
const summarySegments = computed(() => {
  // ES 会把未命中的字段也回填到高亮字段里；优先展示真正包含命中词的片段
  const candidates = [
    props.result.highlightSummary,
    props.result.highlightContent,
    props.result.summary,
  ]
  const matched = candidates.find((value) => value?.includes(PRE_TAG))
  return segments(matched || props.result.highlightSummary || props.result.summary)
})

function segments(value?: string): Segment[] {
  if (!value) return []
  const parts: Segment[] = []
  let rest = value
  while (rest.length > 0) {
    const start = rest.indexOf(PRE_TAG)
    if (start < 0) {
      parts.push({ text: rest, hit: false })
      break
    }
    if (start > 0) {
      parts.push({ text: rest.slice(0, start), hit: false })
    }
    const end = rest.indexOf(POST_TAG, start + PRE_TAG.length)
    if (end < 0) {
      parts.push({ text: rest.slice(start), hit: false })
      break
    }
    parts.push({ text: rest.slice(start + PRE_TAG.length, end), hit: true })
    rest = rest.slice(end + POST_TAG.length)
  }
  return parts
}
</script>

<style scoped>
.search-row {
  display: grid;
  grid-template-columns: 48px minmax(0, 1fr) 140px;
  gap: 24px;
  align-items: center;
  padding: 28px 0;
  border-top: 1px solid rgb(var(--paper-rgb) / 0.1);
  transition: background 0.25s;
}
.search-row:last-child {
  border-bottom: 1px solid rgb(var(--paper-rgb) / 0.1);
}
.search-row:hover {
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
.search-row:hover .row-index {
  color: rgb(var(--acid-rgb));
}
.row-meta {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 14px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.18em;
  text-transform: uppercase;
  color: rgb(var(--paper-rgb) / 0.38);
}
.type-badge {
  padding: 3px 8px;
  border: 1px solid rgb(var(--acid-rgb) / 0.5);
  color: rgb(var(--acid-rgb));
  line-height: 1;
}
.row-title {
  margin: 12px 0 8px;
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: clamp(22px, 2.4vw, 32px);
  font-weight: 600;
  line-height: 1.2;
  letter-spacing: -0.03em;
  color: rgb(var(--paper-rgb));
  transition: color 0.2s;
}
.search-row:hover .row-title {
  color: rgb(var(--acid-rgb));
}
.row-title mark,
.row-summary mark {
  background: transparent;
  color: rgb(var(--acid-rgb));
  font-weight: inherit;
}
.row-summary mark {
  border-bottom: 1px solid rgb(var(--acid-rgb) / 0.6);
}
.row-summary {
  max-width: 680px;
  margin: 0;
  color: rgb(var(--paper-rgb) / 0.45);
  font-size: 13px;
  line-height: 1.7;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.row-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  margin-top: 14px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  color: rgb(var(--paper-rgb) / 0.3);
}
.row-tags .author {
  color: rgb(var(--paper-rgb) / 0.45);
  letter-spacing: 0.08em;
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
.search-row:hover .row-side img {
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
.search-row:hover .row-arrow {
  color: rgb(var(--acid-rgb));
  border-color: rgb(var(--acid-rgb) / 0.5);
  transform: rotate(45deg);
}
@media (max-width: 768px) {
  .search-row {
    grid-template-columns: 28px minmax(0, 1fr);
    gap: 12px;
    padding: 22px 0;
  }
  .row-side {
    display: none;
  }
}
</style>
