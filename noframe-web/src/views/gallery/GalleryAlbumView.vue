<template>
  <div>
    <section class="container-nf album-head">
      <RouterLink to="/gallery" class="back-link">← 返回相册</RouterLink>
      <template v-if="album">
        <h1 class="display-title text-[clamp(40px,7vw,88px)]">{{ album.title }}</h1>
        <p v-if="album.description" class="album-desc">{{ album.description }}</p>
        <span class="count">{{ photos.length }} PHOTOS</span>
      </template>
    </section>

    <section class="container-nf photo-body">
      <div v-if="loading" class="photo-grid">
        <div v-for="i in 6" :key="i" class="skeleton-cell" />
      </div>
      <template v-else-if="album && photos.length">
        <div class="photo-grid">
          <button
            v-for="(photo, index) in photos"
            :key="photo.id"
            v-reveal
            class="photo-cell"
            @click="open(index)"
          >
            <img :src="photo.url" :alt="photo.caption || '照片'" loading="lazy" />
            <span v-if="photo.caption" class="photo-caption">{{ photo.caption }}</span>
          </button>
        </div>
      </template>
      <div v-else-if="album" class="state-text">这个相册还没有照片。</div>
      <div v-else class="state-text not-found">
        <p class="eyebrow mb-4">NOT FOUND</p>
        <h2 class="display-title text-3xl">相册不存在或已隐藏</h2>
        <RouterLink to="/gallery" class="back-link">返回相册列表</RouterLink>
      </div>
    </section>

    <Teleport to="body">
      <div v-if="activeIndex !== null && current" class="lightbox" @click.self="close">
        <button class="lb-close" aria-label="关闭" @click="close">✕</button>
        <button v-if="photos.length > 1" class="lb-nav prev" aria-label="上一张" @click="prev">‹</button>
        <figure class="lb-figure">
          <img :src="current.url" :alt="current.caption || '照片'" />
          <figcaption v-if="current.caption">{{ current.caption }}</figcaption>
          <span class="lb-index">{{ activeIndex + 1 }} / {{ photos.length }}</span>
        </figure>
        <button v-if="photos.length > 1" class="lb-nav next" aria-label="下一张" @click="next">›</button>
      </div>
    </Teleport>
  </div>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import { getAlbumDetail, type AlbumDetailVO, type PhotoVO } from '@/api/gallery'
import { useSeo } from '@/composables/useSeo'
import { useBodyScrollLock } from '@/composables/useBodyScrollLock'

const route = useRoute()
const album = ref<AlbumDetailVO | null>(null)
const loading = ref(false)
const activeIndex = ref<number | null>(null)

const photos = computed<PhotoVO[]>(() => album.value?.photos ?? [])
const current = computed<PhotoVO | null>(() =>
  activeIndex.value === null ? null : photos.value[activeIndex.value] ?? null,
)

useBodyScrollLock(() => activeIndex.value !== null)

useSeo(() => ({
  title: album.value ? `${album.value.title} · 相册` : 'Gallery · 相册',
  description: album.value?.description || 'NOFRAME 相册。',
  canonical: `/gallery/${route.params.slug ?? ''}`,
}))

async function load(slug: string) {
  if (!slug) return
  activeIndex.value = null
  loading.value = true
  try {
    album.value = await getAlbumDetail(slug)
  } catch {
    album.value = null
  } finally {
    loading.value = false
  }
}

function open(index: number) {
  activeIndex.value = index
}

function close() {
  activeIndex.value = null
}

function prev() {
  if (activeIndex.value === null) return
  activeIndex.value = (activeIndex.value - 1 + photos.value.length) % photos.value.length
}

function next() {
  if (activeIndex.value === null) return
  activeIndex.value = (activeIndex.value + 1) % photos.value.length
}

function onKeydown(event: KeyboardEvent) {
  if (activeIndex.value === null) return
  if (event.key === 'Escape') {
    close()
  } else if (event.key === 'ArrowLeft') {
    event.preventDefault()
    prev()
  } else if (event.key === 'ArrowRight') {
    event.preventDefault()
    next()
  }
}

watch(
  () => route.params.slug as string,
  (slug) => {
    void load(slug)
  },
  { immediate: true },
)

onMounted(() => document.addEventListener('keydown', onKeydown))
onBeforeUnmount(() => document.removeEventListener('keydown', onKeydown))
</script>

<style scoped>
.album-head {
  padding-top: 64px;
  padding-bottom: 28px;
}
.back-link {
  display: inline-block;
  margin-bottom: 24px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  letter-spacing: 0.16em;
  color: rgb(var(--paper-rgb) / 0.5);
  transition: color 0.2s;
}
.back-link:hover {
  color: rgb(var(--acid-rgb));
}
.album-head h1 {
  margin: 0 0 14px;
}
.album-desc {
  max-width: 640px;
  margin: 0 0 16px;
  font-size: 14px;
  line-height: 1.8;
  color: rgb(var(--paper-rgb) / 0.55);
  white-space: pre-wrap;
}
.count {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  letter-spacing: 0.2em;
  color: rgb(var(--acid-rgb));
}
.photo-body {
  padding-bottom: 96px;
}
.photo-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(220px, 1fr));
  gap: 14px;
}
.photo-cell {
  position: relative;
  display: block;
  aspect-ratio: 1 / 1;
  overflow: hidden;
  border: 1px solid rgb(var(--paper-rgb) / 0.08);
  background: rgb(var(--paper-rgb) / 0.04);
  cursor: zoom-in;
  padding: 0;
}
.photo-cell img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 0.45s ease;
}
.photo-cell:hover img {
  transform: scale(1.06);
}
.photo-caption {
  position: absolute;
  left: 0;
  right: 0;
  bottom: 0;
  padding: 20px 12px 10px;
  text-align: left;
  font-size: 11px;
  color: rgb(var(--paper-rgb) / 0.9);
  background: linear-gradient(transparent, rgb(var(--ink-rgb) / 0.75));
  opacity: 0;
  transition: opacity 0.25s;
}
.photo-cell:hover .photo-caption {
  opacity: 1;
}
.skeleton-cell {
  aspect-ratio: 1 / 1;
  background: linear-gradient(90deg, rgb(var(--paper-rgb) / 0.04), rgb(var(--paper-rgb) / 0.08), rgb(var(--paper-rgb) / 0.04));
  background-size: 200% 100%;
  animation: shimmer 1.6s infinite;
}
@keyframes shimmer {
  0% { background-position: 200% 0; }
  100% { background-position: -200% 0; }
}
.state-text {
  padding: 80px 0;
  text-align: center;
  font-size: 13px;
  color: rgb(var(--paper-rgb) / 0.35);
}
.not-found .back-link {
  margin-top: 24px;
  margin-bottom: 0;
}
/* 灯箱 */
.lightbox {
  position: fixed;
  inset: 0;
  z-index: 80;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 32px;
  background: rgb(var(--ink-rgb) / 0.94);
  backdrop-filter: blur(6px);
}
.lb-figure {
  margin: 0;
  max-width: 92vw;
  max-height: 88vh;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 14px;
}
.lb-figure img {
  max-width: 92vw;
  max-height: 80vh;
  object-fit: contain;
  box-shadow: 0 24px 80px rgb(0 0 0 / 0.5);
}
.lb-figure figcaption {
  font-size: 13px;
  line-height: 1.6;
  color: rgb(var(--paper-rgb) / 0.75);
  text-align: center;
}
.lb-index {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  letter-spacing: 0.18em;
  color: rgb(var(--paper-rgb) / 0.4);
}
.lb-close {
  position: absolute;
  top: 22px;
  right: 26px;
  width: 40px;
  height: 40px;
  font-size: 18px;
  color: rgb(var(--paper-rgb) / 0.75);
  border: 1px solid rgb(var(--paper-rgb) / 0.15);
  transition: color 0.2s, border-color 0.2s;
}
.lb-close:hover {
  color: rgb(var(--acid-rgb));
  border-color: rgb(var(--acid-rgb) / 0.5);
}
.lb-nav {
  position: absolute;
  top: 50%;
  transform: translateY(-50%);
  width: 48px;
  height: 64px;
  font-size: 32px;
  line-height: 1;
  color: rgb(var(--paper-rgb) / 0.7);
  transition: color 0.2s, background 0.2s;
}
.lb-nav:hover {
  color: rgb(var(--acid-rgb));
  background: rgb(var(--paper-rgb) / 0.05);
}
.lb-nav.prev {
  left: 18px;
}
.lb-nav.next {
  right: 18px;
}
@media (max-width: 768px) {
  .album-head {
    padding-top: 40px;
  }
  .photo-grid {
    grid-template-columns: repeat(auto-fill, minmax(140px, 1fr));
    gap: 8px;
  }
  .lb-nav {
    width: 36px;
    height: 52px;
    font-size: 26px;
  }
}
</style>
