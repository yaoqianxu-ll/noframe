<template>
  <div>
    <section v-reveal class="container-nf page-hero">
      <LightRays />
      <p class="eyebrow mb-6">GALLERY / IMAGES / MOMENTS</p>
      <div class="hero-row">
        <h1 class="display-title text-[clamp(64px,11vw,160px)]">
          GALLERY<span class="text-acid">.</span>
        </h1>
        <div class="hero-side">
          <p>这里收集散落的影像与片段，按相册归类，慢慢翻看。</p>
          <span class="count">{{ albums.length }} ALBUMS</span>
        </div>
      </div>
    </section>

    <section class="container-nf gallery-body">
      <div v-if="loading" class="album-grid">
        <div v-for="i in 4" :key="i" class="skeleton-card" />
      </div>
      <div v-else-if="albums.length" class="album-grid">
        <RouterLink
          v-for="album in albums"
          :key="album.id"
          :to="`/gallery/${album.slug}`"
          v-reveal
          class="album-card"
        >
          <div class="album-cover" :class="{ 'has-image': album.cover }">
            <img v-if="album.cover" :src="album.cover" :alt="album.title" loading="lazy" />
            <span v-else class="cover-letter">{{ (album.title || 'A').slice(0, 1).toUpperCase() }}</span>
            <span class="ph-count">{{ album.photoCount }} 张</span>
          </div>
          <div class="album-info">
            <h2 class="album-title">{{ album.title }}</h2>
            <p v-if="album.description" class="album-desc">{{ album.description }}</p>
            <p v-else class="album-desc muted">暂无简介</p>
            <span class="album-more">查看相册 →</span>
          </div>
        </RouterLink>
      </div>
      <div v-else class="empty">
        <p class="eyebrow mb-4">NOTHING HERE YET</p>
        <h2 class="display-title text-4xl">相册还在整理中</h2>
        <p class="empty-hint">照片洗好之后，会第一时间挂在这里。</p>
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { RouterLink } from 'vue-router'
import LightRays from '@/components/bits/LightRays.vue'
import { getAlbums, type AlbumVO } from '@/api/gallery'
import { useSiteStore } from '@/stores/site'
import { useSeo } from '@/composables/useSeo'

const site = useSiteStore()
const albums = ref<AlbumVO[]>([])
const loading = ref(false)

useSeo(() => ({
  title: 'Gallery · 相册',
  description: site.siteDescription || 'NOFRAME 相册：影像与片段。',
  keywords: site.siteKeywords,
  canonical: '/gallery',
}))

onMounted(async () => {
  loading.value = true
  try {
    albums.value = await getAlbums()
  } catch {
    albums.value = []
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
  max-width: 280px;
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
.gallery-body {
  padding-top: 16px;
  padding-bottom: 96px;
}
.album-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(280px, 1fr));
  gap: 24px;
}
.album-card {
  display: block;
  border: 1px solid rgb(var(--paper-rgb) / 0.1);
  background: rgb(var(--paper-rgb) / 0.02);
  transition: border-color 0.25s, transform 0.25s;
}
.album-card:hover {
  border-color: rgb(var(--acid-rgb) / 0.5);
  transform: translateY(-4px);
}
.album-cover {
  position: relative;
  aspect-ratio: 4 / 3;
  overflow: hidden;
  display: grid;
  place-items: center;
  background: rgb(var(--paper-rgb) / 0.05);
}
.album-cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 0.5s ease;
}
.album-card:hover .album-cover img {
  transform: scale(1.05);
}
.cover-letter {
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 56px;
  font-weight: 700;
  color: rgb(var(--acid-rgb) / 0.5);
}
.ph-count {
  position: absolute;
  right: 10px;
  bottom: 10px;
  padding: 3px 9px;
  background: rgb(var(--ink-rgb) / 0.7);
  backdrop-filter: blur(4px);
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.12em;
  color: rgb(var(--paper-rgb) / 0.8);
}
.album-info {
  padding: 18px 18px 20px;
}
.album-title {
  margin: 0 0 8px;
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 19px;
  font-weight: 600;
  color: rgb(var(--paper-rgb) / 0.9);
}
.album-desc {
  margin: 0 0 14px;
  font-size: 13px;
  line-height: 1.7;
  color: rgb(var(--paper-rgb) / 0.5);
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.album-desc.muted {
  color: rgb(var(--paper-rgb) / 0.3);
}
.album-more {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.16em;
  color: rgb(var(--acid-rgb));
}
.skeleton-card {
  aspect-ratio: 4 / 3.5;
  background: linear-gradient(90deg, rgb(var(--paper-rgb) / 0.04), rgb(var(--paper-rgb) / 0.08), rgb(var(--paper-rgb) / 0.04));
  background-size: 200% 100%;
  animation: shimmer 1.6s infinite;
}
@keyframes shimmer {
  0% { background-position: 200% 0; }
  100% { background-position: -200% 0; }
}
.empty {
  padding: 90px 0;
  text-align: center;
}
.empty-hint {
  margin-top: 16px;
  font-size: 14px;
  color: rgb(var(--paper-rgb) / 0.4);
}
@media (max-width: 768px) {
  .page-hero {
    padding-top: 40px;
  }
  .hero-row {
    flex-direction: column;
    align-items: flex-start;
  }
  .hero-side {
    padding-bottom: 0;
  }
}
</style>
