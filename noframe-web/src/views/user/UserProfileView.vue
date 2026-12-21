<template>
  <div class="container-nf profile-page">
    <LoginRequiredDialog
      :open="loginPromptOpen"
      title="登录后查看个人主页"
      description="个人主页仅对登录用户开放，登录后即可查看该用户的主页资料与已发布文章。"
      :redirect="route.fullPath"
      @close="loginPromptOpen = false"
    />
    <div v-if="!auth.isLoggedIn" class="state login-gate-state">
      <p class="eyebrow">LOGIN REQUIRED</p>
      <p class="login-gate-text">个人主页仅对登录用户开放</p>
      <BaseButton @click="loginPromptOpen = true">去登录</BaseButton>
    </div>
    <div v-else-if="loading" class="state">正在读取主页…</div>
    <div v-else-if="error" class="state error">{{ error }}</div>
    <template v-else-if="profile">
      <header class="profile-hero">
        <div class="identity">
          <span class="big-avatar" :class="{ online: profile.online }">
            <img v-if="profile.avatar" :src="profile.avatar" :alt="profile.nickname" />
            <template v-else>{{ (profile.nickname || profile.username || 'U').slice(0, 1).toUpperCase() }}</template>
          </span>
          <div class="identity-main">
            <p class="eyebrow">USER / 个人资料</p>
            <h1 class="display-title mt-3 text-5xl md:text-6xl">{{ profile.nickname || profile.username }}</h1>
            <p v-if="profile.username" class="username">
              @{{ profile.username }}
              <span v-if="profile.location" class="location">IP {{ profile.location }}</span>
            </p>
            <p v-if="profile.bio" class="bio">{{ profile.bio }}</p>
            <div class="facts">
              <span :class="{ online: profile.online }">{{ profile.online ? '当前在线' : lastOnlineLabel }}</span>
              <span>{{ profile.articleCount || 0 }} 篇文章</span>
              <span>加入于 {{ formatDate(profile.createTime) }}</span>
            </div>
          </div>
        </div>
        <div v-if="isSelf" class="self-actions">
          <BaseButton variant="outline" @click="openShare">分享名片</BaseButton>
          <BaseButton variant="outline" @click="router.push('/profile')">编辑资料</BaseButton>
          <BaseButton @click="router.push('/studio')">创作中心</BaseButton>
        </div>
      </header>

      <section class="articles">
        <div class="section-head">
          <h2>已发布文章</h2>
          <span>{{ total }} ARTICLES</span>
        </div>
        <div v-if="articles.length === 0" class="state">该用户还没有发布文章。</div>
        <template v-else>
          <ArticleRow v-for="(article, index) in articles" :key="article.id" :article="article" :index="index" />
          <div v-if="articles.length < total" class="load-more">
            <BaseButton variant="outline" size="sm" :loading="articlesLoading" @click="loadMore">
              加载更多
            </BaseButton>
          </div>
        </template>
      </section>

      <ProfileShareCard
        :open="shareOpen"
        :profile="profile"
        :profile-url="profileUrl"
        @close="shareOpen = false"
      />
    </template>
    <div v-else class="state">
      <p class="eyebrow">NOT FOUND</p>
      <h2 class="display-title mt-4 text-4xl">用户不存在</h2>
      <RouterLink to="/" class="back-link">返回首页</RouterLink>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter, RouterLink } from 'vue-router'
import BaseButton from '@/components/ui/BaseButton.vue'
import ArticleRow from '@/components/ArticleRow.vue'
import LoginRequiredDialog from '@/components/LoginRequiredDialog.vue'
import ProfileShareCard from '@/components/profile/ProfileShareCard.vue'
import { getUserArticles, getUserProfile, type UserProfileVO } from '@/api/user'
import type { ArticleVO } from '@/api/content'
import { useAuthStore } from '@/stores/auth'
import { useSiteStore } from '@/stores/site'
import { formatDate, formatDateTime } from '@/lib/utils'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const site = useSiteStore()
const profile = ref<UserProfileVO | null>(null)
const articles = ref<ArticleVO[]>([])
const total = ref(0)
const page = ref(1)
const pageSize = 10
const loading = ref(false)
const articlesLoading = ref(false)
const error = ref('')
const loginPromptOpen = ref(false)
const shareOpen = ref(false)

const userId = computed(() => Number(route.params.id))
const isSelf = computed(() => !!auth.user && auth.user.id === userId.value)
// 名片公开页地址：优先站点配置域名，回退当前 origin
const profileUrl = computed(() => {
  if (!profile.value) return ''
  const configured = site.basic?.site_domain?.trim()
  const base = (configured || window.location.origin).replace(/\/$/, '')
  return `${base}/card/${profile.value.id}`
})

function openShare() {
  if (profile.value) shareOpen.value = true
}
const lastOnlineLabel = computed(() => {
  if (!profile.value) return ''
  return profile.value.lastOnlineTime
    ? `上次上线 ${formatDateTime(profile.value.lastOnlineTime)}`
    : '离线'
})

async function loadArticles(nextPage = 1) {
  articlesLoading.value = true
  try {
    const data = await getUserArticles(userId.value, { page: nextPage, pageSize })
    articles.value = nextPage === 1 ? data.records : [...articles.value, ...data.records]
    total.value = data.total
    page.value = nextPage
  } finally {
    articlesLoading.value = false
  }
}

function loadMore() {
  void loadArticles(page.value + 1)
}

async function load() {
  if (!auth.isLoggedIn) {
    loading.value = false
    return
  }
  loading.value = true
  error.value = ''
  try {
    profile.value = await getUserProfile(userId.value)
    await loadArticles(1)
  } catch (e) {
    error.value = (e as Error).message
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  if (!auth.isLoggedIn) {
    loginPromptOpen.value = true
    return
  }
  void load()
})
</script>

<style scoped>
.profile-page {
  padding-top: 64px;
  padding-bottom: 100px;
}
.state {
  padding: 90px 20px;
  text-align: center;
  font-size: 13px;
  color: rgb(var(--paper-rgb) / 0.42);
}
.state.error {
  color: var(--ember);
}
.login-gate-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 14px;
}
.login-gate-text {
  margin: 0;
  font-size: 13px;
  color: rgb(var(--paper-rgb) / 0.55);
}
.profile-hero {
  display: flex;
  flex-wrap: wrap;
  align-items: flex-end;
  justify-content: space-between;
  gap: 30px;
  padding-bottom: 40px;
  border-bottom: 1px solid rgb(var(--paper-rgb) / 0.12);
}
.identity {
  display: flex;
  align-items: center;
  gap: 26px;
  min-width: 0;
}
.big-avatar {
  position: relative;
  display: grid;
  place-items: center;
  width: 112px;
  height: 112px;
  flex: none;
  overflow: hidden;
  border-radius: 999px;
  border: 1px solid rgb(var(--acid-rgb) / 0.35);
  background: rgb(var(--acid-rgb) / 0.1);
  color: rgb(var(--acid-rgb));
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 40px;
  font-weight: 700;
}
.big-avatar.online::after {
  content: '';
  position: absolute;
  right: 8px;
  bottom: 8px;
  width: 12px;
  height: 12px;
  border-radius: 999px;
  background: rgb(var(--acid-rgb));
  border: 2px solid rgb(var(--ink-rgb));
  box-shadow: 0 0 10px rgb(var(--acid-rgb) / 0.7);
}
.big-avatar img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.identity-main {
  min-width: 0;
}
.username {
  margin: 6px 0 0;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 11px;
  letter-spacing: 0.06em;
  color: rgb(var(--paper-rgb) / 0.35);
}
.username .location {
  margin-left: 12px;
  color: rgb(var(--paper-rgb) / 0.5);
}
.bio {
  max-width: 560px;
  margin: 12px 0 0;
  font-size: 13px;
  line-height: 1.7;
  color: rgb(var(--paper-rgb) / 0.55);
}
.facts {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin-top: 18px;
}
.facts span {
  padding: 4px 10px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.06em;
  color: rgb(var(--paper-rgb) / 0.42);
  border: 1px solid rgb(var(--paper-rgb) / 0.12);
}
.facts span.online {
  color: rgb(var(--acid-rgb));
  border-color: rgb(var(--acid-rgb) / 0.4);
}
.self-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
}
.articles {
  margin-top: 44px;
}
.section-head {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: 16px;
  padding-bottom: 14px;
  border-bottom: 1px solid rgb(var(--paper-rgb) / 0.12);
}
.section-head h2 {
  margin: 0;
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 24px;
  font-weight: 600;
}
.section-head span {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.16em;
  color: rgb(var(--paper-rgb) / 0.3);
}
.load-more {
  display: flex;
  justify-content: center;
  padding: 32px 0;
}
.back-link {
  display: inline-block;
  margin-top: 24px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  letter-spacing: 0.14em;
  color: rgb(var(--paper-rgb) / 0.5);
}
.back-link:hover {
  color: rgb(var(--acid-rgb));
}
@media (max-width: 640px) {
  .identity {
    flex-direction: column;
    align-items: flex-start;
    gap: 18px;
  }
  .big-avatar {
    width: 84px;
    height: 84px;
    font-size: 30px;
  }
}
</style>
