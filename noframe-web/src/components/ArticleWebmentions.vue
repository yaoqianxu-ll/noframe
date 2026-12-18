<template>
  <section v-if="webmentions.length" class="webmentions container-nf">
    <header class="webmentions-head">
      <div>
        <p class="eyebrow mb-3">MENTIONS</p>
        <h2 class="display-title text-3xl md:text-4xl">
          提及
          <span class="webmentions-count">({{ webmentions.length }})</span>
        </h2>
      </div>
      <p class="webmentions-hint">IndieWeb Webmention · 外部站点对本文的提及与回复</p>
    </header>

    <ul class="webmentions-list">
      <li v-for="item in webmentions" :key="item.id" class="webmention-item">
        <div class="webmention-meta">
          <a
            class="webmention-author"
            :href="authorHref(item)"
            target="_blank"
            rel="noopener noreferrer"
          >{{ item.authorName || '匿名提及' }}</a>
          <span class="webmention-type">{{ typeLabel(item.mentionType) }}</span>
          <time class="webmention-time">{{ formatDate(item.verifiedAt || item.createTime) }}</time>
        </div>

        <p v-if="item.contentExcerpt" class="webmention-excerpt">{{ item.contentExcerpt }}</p>

        <a
          class="webmention-source"
          :href="item.sourceUrl"
          target="_blank"
          rel="noopener noreferrer"
        >
          查看原文
          <ArrowUpRight :size="12" />
        </a>
      </li>
    </ul>
  </section>
</template>

<script setup lang="ts">
import { ref, watch } from 'vue'
import { ArrowUpRight } from 'lucide-vue-next'
import { getArticleWebmentions, type WebmentionVO } from '@/api/webmention'
import { formatDate } from '@/lib/utils'

const props = defineProps<{
  articleId: number | null
}>()

const webmentions = ref<WebmentionVO[]>([])

const TYPE_LABELS: Record<string, string> = {
  reply: '回复',
  like: '点赞',
  repost: '转发',
  mention: '提及',
}

function typeLabel(type?: string | null) {
  return TYPE_LABELS[(type || 'mention').toLowerCase()] || TYPE_LABELS.mention
}

function authorHref(item: WebmentionVO) {
  return item.authorUrl || item.sourceUrl
}

async function load(articleId: number | null) {
  if (!articleId) {
    webmentions.value = []
    return
  }
  try {
    const data = await getArticleWebmentions(articleId)
    webmentions.value = Array.isArray(data) ? data : []
  } catch {
    // 接口失败静默隐藏整个区块，不影响文章阅读
    webmentions.value = []
  }
}

watch(
  () => props.articleId,
  (articleId) => { void load(articleId) },
  { immediate: true },
)
</script>

<style scoped>
.webmentions {
  margin-top: 80px;
  padding-top: 40px;
  border-top: 1px solid rgb(var(--paper-rgb) / 0.1);
}
.webmentions-head {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 24px;
  margin-bottom: 30px;
  flex-wrap: wrap;
}
.webmentions-count {
  color: rgb(var(--acid-rgb));
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 0.4em;
  vertical-align: super;
}
.webmentions-hint {
  margin: 0;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.16em;
  text-transform: uppercase;
  color: rgb(var(--paper-rgb) / 0.3);
}
.webmentions-list {
  margin: 0;
  padding: 0;
  list-style: none;
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 14px;
}
.webmention-item {
  display: flex;
  flex-direction: column;
  gap: 10px;
  padding: 20px 22px;
  border: 1px solid rgb(var(--paper-rgb) / 0.1);
  background: rgb(var(--paper-rgb) / 0.015);
  transition: border-color 0.25s, background 0.25s;
}
.webmention-item:hover {
  border-color: rgb(var(--acid-rgb) / 0.4);
  background: rgb(var(--paper-rgb) / 0.03);
}
.webmention-meta {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}
.webmention-author {
  max-width: 100%;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 14px;
  font-weight: 600;
  color: rgb(var(--paper-rgb) / 0.85);
  transition: color 0.2s;
}
.webmention-author:hover {
  color: rgb(var(--acid-rgb));
}
.webmention-type {
  flex: none;
  padding: 2px 8px;
  border: 1px solid rgb(var(--acid-rgb) / 0.35);
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.14em;
  color: rgb(var(--acid-rgb));
}
.webmention-time {
  margin-left: auto;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.12em;
  color: rgb(var(--paper-rgb) / 0.3);
}
.webmention-excerpt {
  margin: 0;
  font-size: 13px;
  line-height: 1.75;
  color: rgb(var(--paper-rgb) / 0.5);
  display: -webkit-box;
  -webkit-line-clamp: 4;
  -webkit-box-orient: vertical;
  overflow: hidden;
  word-break: break-word;
}
.webmention-source {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  margin-top: auto;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.18em;
  color: rgb(var(--paper-rgb) / 0.4);
  transition: color 0.2s;
}
.webmention-source:hover {
  color: rgb(var(--acid-rgb));
}
@media (max-width: 768px) {
  .webmentions-list {
    grid-template-columns: 1fr;
  }
  .webmention-time {
    margin-left: 0;
  }
}
</style>
