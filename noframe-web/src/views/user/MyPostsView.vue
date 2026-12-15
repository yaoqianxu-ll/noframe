<template>
  <div class="container-nf my-posts">
    <header class="page-head">
      <div>
        <p class="eyebrow">MY PUBLICATIONS / 我的发布</p>
        <h1 class="display-title mt-4 text-5xl md:text-7xl">Published<span class="text-acid">.</span></h1>
        <p class="mt-5 max-w-xl text-sm leading-relaxed text-fog">
          这里是你已经通过审核并发布到 Journal 的文章。草稿与待审核文章请到创作中心查看。
        </p>
      </div>
      <div class="head-actions">
        <BaseButton variant="outline" size="md" @click="router.push({ name: 'studio' })">创作中心</BaseButton>
        <BaseButton size="md" @click="router.push({ name: 'studio-edit' })">＋ 写文章</BaseButton>
      </div>
    </header>

    <div class="list-meta">
      <span class="count">{{ total }} ARTICLES</span>
      <span class="hint">按发布时间排序</span>
    </div>

    <div v-if="loading && articles.length === 0" class="loading">正在加载你的文章…</div>
    <div v-else-if="articles.length === 0" class="empty">
      <p class="eyebrow">NOTHING PUBLISHED YET</p>
      <h2 class="display-title mt-4 text-4xl">还没有已发布的文章</h2>
      <p class="mt-4 text-sm text-fog">在创作中心完成写作并提交审核，通过后会出现在这里。</p>
      <BaseButton class="mt-8" @click="router.push({ name: 'studio-edit' })">开始写作</BaseButton>
    </div>

    <div v-else class="article-list">
      <ArticleRow v-for="(article, index) in articles" :key="article.id" :article="article" :index="index" />
      <div v-if="articles.length < total" class="load-more">
        <BaseButton variant="outline" size="sm" :loading="loading" @click="loadMore">加载更多</BaseButton>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import BaseButton from '@/components/ui/BaseButton.vue'
import ArticleRow from '@/components/ArticleRow.vue'
import { getMyPublishedArticles } from '@/api/user'
import type { ArticleVO } from '@/api/content'

const router = useRouter()
const articles = ref<ArticleVO[]>([])
const total = ref(0)
const page = ref(1)
const pageSize = 10
const loading = ref(false)

async function load(nextPage = 1) {
  loading.value = true
  try {
    const data = await getMyPublishedArticles({ page: nextPage, pageSize })
    articles.value = nextPage === 1 ? data.records : [...articles.value, ...data.records]
    total.value = data.total
    page.value = nextPage
  } finally {
    loading.value = false
  }
}

function loadMore() {
  void load(page.value + 1)
}

onMounted(() => load(1))
</script>

<style scoped>
.my-posts {
  padding-top: 64px;
  padding-bottom: 100px;
}
.page-head {
  display: flex;
  flex-wrap: wrap;
  align-items: flex-end;
  justify-content: space-between;
  gap: 28px;
  padding-bottom: 36px;
  border-bottom: 1px solid rgb(var(--paper-rgb) / 0.12);
}
.head-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
}
.list-meta {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 22px 0 6px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.16em;
  color: rgb(var(--paper-rgb) / 0.3);
}
.count {
  color: rgb(var(--acid-rgb));
}
.loading,
.empty {
  padding: 70px 20px;
  text-align: center;
  color: rgb(var(--paper-rgb) / 0.45);
}
.load-more {
  display: flex;
  justify-content: center;
  padding: 32px 0;
}
</style>
