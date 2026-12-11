<template>
  <div>
    <section class="hero">
      <div class="hero-bg" aria-hidden="true">
        <Aurora
          class="hero-layer"
          :color-stops="auroraStops"
          :speed="0.35"
          :height="0.44"
          :amplitude="0.95"
          :blend="0.6"
          :layers="2"
          :glow="0.5"
          :brightness="theme.isDark ? 0.95 : 0.85"
          :opacity="theme.isDark ? 0.14 : 0.06"
          :light-mode="!theme.isDark"
          direction="top"
          :mouse-interaction="false"
          :intro="true"
        />
        <LightRays
          class="hero-layer hero-rays"
          rays-origin="top-center"
          :rays-color="raysColor"
          :rays-speed="0.32"
          :light-spread="theme.isDark ? 0.45 : 0.6"
          :ray-length="2.2"
          :ray-density="1.35"
          :ray-sharpness="theme.isDark ? 0.65 : 0.55"
          :glow="theme.isDark ? 0.35 : 0.5"
          :haze="theme.isDark ? 0.08 : 0.04"
          :atmosphere="theme.isDark ? 0.7 : 0.25"
          :intensity="theme.isDark ? 0.9 : 1.2"
          :saturation="theme.isDark ? 0.3 : 0.15"
          :fade-distance="1.25"
          :opacity="theme.isDark ? 0.8 : 1"
          :light-mode="!theme.isDark"
          :follow-mouse="false"
          :cursor-shadow="false"
          :click-pulse="false"
        />
        <Particles
          class="hero-layer"
          :particle-count="theme.isDark ? 200 : 150"
          :particle-spread="13"
          :speed="0.05"
          :particle-colors="particleColors"
          :particle-base-size="theme.isDark ? 58 : 52"
          :size-randomness="1.1"
          :glow="theme.isDark ? 0.6 : 0.15"
          :twinkle="0.4"
          :opacity="theme.isDark ? 0.9 : 0.7"
          :light-mode="!theme.isDark"
          :move-particles-on-hover="theme.isDark"
          :connections="false"
          :click-burst="false"
          :depth-of-field="0.35"
          :camera-distance="18"
          :intro="true"
        />
        <div class="hero-grid" />
        <div class="hero-vignette" />
      </div>
      <div class="container-nf hero-inner">
        <div class="hero-copy">
          <p class="eyebrow hero-eyebrow">NOFRAME / PERSONAL DIGITAL LAB</p>
          <h1 class="hero-title">
            <span class="block">打破</span>
            <span class="block hero-outline">框架<span class="text-acid">.</span></span>
          </h1>
          <div class="hero-sub">
            <p class="hero-desc">
              在<span class="text-paper">代码</span>、<span class="text-paper">设计</span>与
              <span class="text-paper">实验</span>之间，构建一个不设边界的数字世界。
            </p>
            <p class="hero-type">
              <TextType :words="['写代码', '做设计', '跑实验', '记笔记']" />
            </p>
          </div>
          <div class="hero-actions">
            <RouterLink to="/journal" class="hero-btn hero-btn--acid">
              进入 Journal
              <ArrowUpRight :size="16" />
            </RouterLink>
            <RouterLink to="/works" class="hero-btn hero-btn--ghost">浏览作品</RouterLink>
          </div>
          <div class="hero-stats">
            <div><strong>{{ articleTotal }}</strong><span>篇文章</span></div>
            <div><strong>{{ projects.length }}</strong><span>个作品</span></div>
            <div><strong>{{ labs.length }}</strong><span>项实验</span></div>
          </div>
        </div>

        <div class="hero-visual">
          <div v-if="banners.length" class="banner-stage" @mouseenter="pauseCarousel" @mouseleave="resumeCarousel">
            <div
              class="banner-card"
              role="link"
              tabindex="0"
              @click="openBanner(banners[activeBanner])"
              @keydown.enter="openBanner(banners[activeBanner])"
            >
              <picture>
                <source media="(max-width: 768px)" :srcset="banners[activeBanner].mobileImageUrl || banners[activeBanner].imageUrl" />
                <img :src="banners[activeBanner].imageUrl" :alt="banners[activeBanner].title" />
              </picture>
              <div class="banner-overlay">
                <div>
                  <p class="banner-subtitle">{{ banners[activeBanner].subtitle }}</p>
                  <h2>{{ banners[activeBanner].title }}</h2>
                </div>
                <span class="banner-arrow"><ArrowUpRight :size="22" /></span>
              </div>
              <div class="banner-indexes">
                <button
                  v-for="(banner, index) in banners"
                  :key="banner.id"
                  :class="{ active: index === activeBanner }"
                  :aria-label="`Banner ${index + 1}`"
                  @click.stop="activeBanner = index"
                />
              </div>
            </div>
            <div class="banner-caption">
              <span class="eyebrow">SELECTED VISUAL</span>
              <span class="banner-count">{{ String(activeBanner + 1).padStart(2, '0') }} / {{ String(banners.length).padStart(2, '0') }}</span>
            </div>
          </div>

          <div v-else class="hero-fallback">
            <div class="fallback-orbit" />
            <span class="fallback-mark">N</span>
            <p class="eyebrow">DESIGNING THE UNKNOWN</p>
          </div>
        </div>
      </div>

      <div class="hero-bottom container-nf">
        <span class="eyebrow">SCROLL TO EXPLORE ↓</span>
        <span class="hero-coord">31.23° N / 121.47° E</span>
      </div>
    </section>

    <MarqueeStrip :items="marqueeItems" />

    <section v-reveal class="container-nf section">
      <SectionHeading index="01" eyebrow="LATEST WRITING" title="最新写作" link-to="/journal" />
      <div v-if="loading" class="skeleton-grid">
        <div class="skeleton skeleton-feature" />
        <div class="skeleton-list">
          <div v-for="i in 3" :key="i" class="skeleton skeleton-row" />
        </div>
      </div>
      <div v-else-if="articles.length" class="journal-grid">
        <RouterLink :to="`/journal/${articles[0].slug}`" class="featured-article group">
          <div class="featured-cover">
            <img v-if="articles[0].cover" :src="articles[0].cover" :alt="articles[0].title" loading="lazy" />
            <div v-else class="featured-fallback" />
            <span class="featured-index">FEATURED / 01</span>
          </div>
          <div class="featured-body">
            <div class="featured-meta">
              <span>{{ articles[0].categoryName || 'JOURNAL' }}</span>
              <span>{{ formatDate(articles[0].publishTime || articles[0].createTime) }}</span>
            </div>
            <h3>{{ articles[0].title }}</h3>
            <p>{{ articles[0].summary }}</p>
            <span class="featured-read">阅读文章 <ArrowUpRight :size="15" /></span>
          </div>
        </RouterLink>

        <div class="journal-side">
          <RouterLink
            v-for="(article, index) in articles.slice(1, 4)"
            :key="article.id"
            :to="`/journal/${article.slug}`"
            class="side-article group"
          >
            <span class="side-index">{{ String(index + 2).padStart(2, '0') }}</span>
            <div>
              <div class="side-meta">
                <span>{{ article.categoryName || 'JOURNAL' }}</span>
                <span>{{ formatDate(article.publishTime || article.createTime) }}</span>
              </div>
              <h4>{{ article.title }}</h4>
              <p>{{ article.summary }}</p>
            </div>
            <ArrowUpRight :size="18" class="side-arrow" />
          </RouterLink>
        </div>
      </div>
      <div v-else class="empty-hint">还没有发布文章，去后台写第一篇吧。</div>
    </section>

    <section v-reveal class="container-nf section">
      <SectionHeading index="02" eyebrow="SELECTED WORKS" title="精选作品" link-to="/works" />
      <div v-if="projects.length" class="works-grid">
        <ProjectCard
          v-for="(project, index) in projects"
          :key="project.id"
          :project="project"
          :index="index"
        />
      </div>
      <div v-else class="empty-hint">作品正在整理中。</div>
    </section>

    <section class="lab-band">
      <HyperspeedCanvas class="lab-stars" :density="260" :speed="0.0048" />
      <div v-reveal class="container-nf section" style="margin-top: 0">
        <SectionHeading index="03" eyebrow="EXPERIMENTS" title="实验室" link-to="/lab" />
        <div v-if="labs.length" class="lab-grid">
          <LabCard v-for="(lab, index) in labs.slice(0, 3)" :key="lab.id" :lab="lab" :index="index" />
        </div>
        <div v-else class="empty-hint">实验室暂时安静。</div>
      </div>
    </section>

    <section v-reveal class="container-nf section">
      <SectionHeading index="04" eyebrow="RECENT NOTES" title="最近笔记" link-to="/notes" />
      <div v-if="notes.length" class="notes-list">
        <NoteRow v-for="note in notes" :key="note.id" :note="note" />
      </div>
      <div v-else class="empty-hint">笔记还在路上。</div>
    </section>

    <section v-reveal class="container-nf section">
      <div v-reveal class="cta-panel">
        <LightRays
          class="cta-rays"
          rays-origin="top-center"
          :rays-color="raysColor"
          :rays-speed="0.25"
          :light-spread="0.8"
          :ray-length="2"
          :ray-density="0.9"
          :ray-sharpness="0.28"
          :glow="0.4"
          :haze="0.2"
          :intensity="0.7"
          :saturation="0.4"
          :opacity="theme.isDark ? 0.55 : 0.35"
          :light-mode="!theme.isDark"
          :follow-mouse="false"
          :cursor-shadow="false"
          :click-pulse="false"
        />
        <p class="eyebrow mb-6">OPEN FOR COLLABORATION</p>
        <h2 class="display-title text-5xl md:text-7xl">
          有一个想法？<br />
          <span class="text-acid shiny-text">一起把它做出来。</span>
        </h2>
        <div class="cta-bottom">
          <a v-if="site.contactEmail" :href="`mailto:${site.contactEmail}`" class="cta-mail">
            {{ site.contactEmail }}
            <ArrowUpRight :size="20" />
          </a>
          <RouterLink to="/about" class="cta-link">了解更多关于我 →</RouterLink>
        </div>
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { RouterLink, useRouter } from 'vue-router'
import { ArrowUpRight } from 'lucide-vue-next'
import Aurora from '@/components/bits/vuebits/Aurora.vue'
import LightRays from '@/components/bits/vuebits/LightRays.vue'
import Particles from '@/components/bits/vuebits/Particles.vue'
import TextType from '@/components/bits/TextType.vue'
import MarqueeStrip from '@/components/bits/MarqueeStrip.vue'
import HyperspeedCanvas from '@/components/bits/HyperspeedCanvas.vue'
import { useThemeStore } from '@/stores/theme'
import SectionHeading from '@/components/SectionHeading.vue'
import ProjectCard from '@/components/ProjectCard.vue'
import LabCard from '@/components/LabCard.vue'
import NoteRow from '@/components/NoteRow.vue'
import { getBanners, trackBannerClick, type BannerVO } from '@/api/site'
import { getFeaturedProjects, pageArticles, pageLabs, pageNotes, type ArticleVO, type LabVO, type NoteVO, type ProjectVO } from '@/api/content'
import { useSiteStore } from '@/stores/site'
import { useSeo } from '@/composables/useSeo'
import { formatDate } from '@/lib/utils'

const site = useSiteStore()
const theme = useThemeStore()
const router = useRouter()
const auroraStops = computed(() =>
  theme.isDark ? ['#c8ff2e', '#1fbf9a', '#c8ff2e'] : ['#7d9a00', '#9fd400', '#7d9a00'],
)
const raysColor = computed(() => (theme.isDark ? '#f2ffd8' : '#ffffff'))
const particleColors = computed(() =>
  theme.isDark ? ['#c8ff2e', '#e9ffbe'] : ['#141418', '#5c6068'],
)

const loading = ref(true)
const banners = ref<BannerVO[]>([])
const articles = ref<ArticleVO[]>([])
const articleTotal = ref(0)
const projects = ref<ProjectVO[]>([])
const labs = ref<LabVO[]>([])
const notes = ref<NoteVO[]>([])
const activeBanner = ref(0)
let bannerTimer: ReturnType<typeof setInterval> | undefined

const marqueeItems = computed(() => {
  const keywords = (site.siteKeywords || '').split(/[,，]/).map((item) => item.trim()).filter(Boolean)
  return keywords.length ? keywords : ['NOFRAME', 'JOURNAL', 'WORKS', 'LAB', 'NOTES', 'ABOUT']
})

useSeo(() => ({
  description: site.seo.seo_description || site.siteDescription,
  keywords: site.seo.seo_keywords || site.siteKeywords,
  image: site.seo.seo_share_image || site.basic.default_share_image,
  type: 'website',
  canonical: '/',
  jsonLd: {
    '@context': 'https://schema.org',
    '@type': 'WebSite',
    name: site.siteName,
    url: site.basic.site_domain,
    description: site.siteDescription,
    potentialAction: {
      '@type': 'SearchAction',
      target: `${site.basic.site_domain}/search?keyword={search_term_string}`,
      'query-input': 'required name=search_term_string',
    },
  },
}))

function startCarousel() {
  if (bannerTimer) clearInterval(bannerTimer)
  if (banners.value.length <= 1) return
  bannerTimer = setInterval(() => {
    activeBanner.value = (activeBanner.value + 1) % banners.value.length
  }, 6000)
}

function pauseCarousel() {
  if (bannerTimer) clearInterval(bannerTimer)
}

function resumeCarousel() {
  startCarousel()
}

function openBanner(banner?: BannerVO) {
  if (!banner) return
  trackBannerClick(banner.id).catch(() => undefined)
  if (!banner.linkUrl) return
  if (/^https?:\/\//.test(banner.linkUrl)) {
    window.open(banner.linkUrl, banner.linkTarget === '_blank' ? '_blank' : '_self')
  } else {
    router.push(banner.linkUrl)
  }
}

onMounted(async () => {
  const [bannerData, articleData, projectData, labData, noteData] = await Promise.all([
    getBanners('home').catch(() => [] as BannerVO[]),
    pageArticles({ page: 1, pageSize: 4 }).catch(() => null),
    getFeaturedProjects().catch(() => [] as ProjectVO[]),
    pageLabs({ page: 1, pageSize: 3 }).catch(() => null),
    pageNotes({ page: 1, pageSize: 4 }).catch(() => null),
  ])
  banners.value = bannerData
  articles.value = articleData?.records ?? []
  articleTotal.value = articleData?.total ?? 0
  projects.value = projectData.slice(0, 3)
  labs.value = labData?.records ?? []
  notes.value = noteData?.records ?? []
  loading.value = false
  startCarousel()
})

onBeforeUnmount(() => {
  if (bannerTimer) clearInterval(bannerTimer)
})
</script>

<style scoped>
.hero {
  position: relative;
  isolation: isolate;
  min-height: calc(100vh - 76px);
  overflow: hidden;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  padding-top: 48px;
}
.hero-bg {
  position: absolute;
  inset: 0;
  z-index: 0;
  overflow: hidden;
  pointer-events: none;
}
.hero-bg::after {
  content: '';
  position: absolute;
  inset: 0 0 auto;
  height: 120px;
  background: linear-gradient(
    to bottom,
    rgb(var(--ink-rgb)) 0%,
    rgb(var(--ink-rgb) / 0.72) 45%,
    rgb(var(--ink-rgb) / 0) 100%
  );
  pointer-events: none;
}
.hero-layer {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
}
/* 纯白背景下光柱会变成灰色污渍，亮色只保留极光、网格与尘埃 */
[data-theme='light'] .hero-rays,
[data-theme='light'] .cta-rays {
  display: none;
}
.hero-grid {
  position: absolute;
  inset: 0;
  background-image: radial-gradient(rgb(var(--paper-rgb) / var(--fx-grid-alpha, 0.06)) 1px, transparent 1px);
  background-size: var(--fx-grid-size, 28px) var(--fx-grid-size, 28px);
  mask-image: radial-gradient(ellipse 78% 68% at 50% 28%, black 8%, transparent 78%);
  -webkit-mask-image: radial-gradient(ellipse 78% 68% at 50% 28%, black 8%, transparent 78%);
}
.hero-vignette {
  position: absolute;
  inset: 0;
  background: radial-gradient(ellipse 120% 92% at 50% 18%, transparent 42%, rgb(var(--ink-rgb) / 0.62) 100%);
}
[data-theme='light'] .hero-vignette {
  background: radial-gradient(ellipse 120% 92% at 50% 18%, transparent 52%, rgb(var(--ink-rgb) / 0.9) 100%);
}
.cta-rays {
  position: absolute;
  inset: 0;
  pointer-events: none;
}
.hero-inner {
  position: relative;
  z-index: 10;
  display: grid;
  grid-template-columns: minmax(0, 1.15fr) minmax(0, 0.85fr);
  gap: 48px;
  align-items: center;
  flex: 1;
  padding-top: 32px;
  padding-bottom: 32px;
}
.hero-eyebrow {
  margin-bottom: 32px;
  animation: hero-rise 0.8s cubic-bezier(0.16, 1, 0.3, 1) 0.05s both;
}
.hero-title {
  animation: hero-rise 1s cubic-bezier(0.16, 1, 0.3, 1) 0.12s both;
}
.hero-sub {
  animation: hero-rise 0.9s cubic-bezier(0.16, 1, 0.3, 1) 0.28s both;
}
.hero-actions {
  animation: hero-rise 0.9s cubic-bezier(0.16, 1, 0.3, 1) 0.4s both;
}
.hero-stats {
  animation: hero-rise 0.9s cubic-bezier(0.16, 1, 0.3, 1) 0.52s both;
}
.hero-visual {
  animation: hero-rise 1.1s cubic-bezier(0.16, 1, 0.3, 1) 0.22s both;
}
@keyframes hero-rise {
  from {
    opacity: 0;
    transform: translateY(34px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}
.hero-title {
  margin: 0;
  font-family: 'Space Grotesk', 'PingFang SC', sans-serif;
  font-size: clamp(76px, 12vw, 190px);
  font-weight: 700;
  line-height: 0.84;
  letter-spacing: -0.07em;
}
.hero-title .block {
  display: block;
}
.hero-outline {
  color: transparent;
  -webkit-text-stroke: 1.5px rgb(var(--paper-rgb) / 0.55);
}
.hero-outline .text-acid {
  -webkit-text-stroke: 0;
  color: rgb(var(--acid-rgb));
}
.hero-sub {
  display: flex;
  flex-wrap: wrap;
  align-items: baseline;
  gap: 18px;
  margin-top: 42px;
  max-width: 520px;
}
.hero-desc {
  margin: 0;
  font-size: 15px;
  line-height: 1.9;
  color: rgb(var(--paper-rgb) / 0.5);
}
.hero-type {
  margin: 0;
  font-family: 'JetBrains Mono', monospace;
  font-size: 13px;
  color: rgb(var(--acid-rgb));
}
.hero-actions {
  display: flex;
  gap: 14px;
  margin-top: 38px;
  flex-wrap: wrap;
}
.hero-btn {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  height: 52px;
  padding: 0 28px;
  font-family: 'JetBrains Mono', monospace;
  font-size: 11px;
  letter-spacing: 0.2em;
  text-transform: uppercase;
  transition: all 0.25s;
}
.hero-btn--acid {
  background: rgb(var(--acid-rgb));
  color: rgb(var(--on-acid-rgb));
}
.hero-btn--acid:hover {
  background: rgb(var(--paper-rgb));
  color: rgb(var(--ink-rgb));
  transform: translateY(-2px);
}
.hero-btn--ghost {
  border: 1px solid rgb(var(--paper-rgb) / 0.2);
  color: rgb(var(--paper-rgb) / 0.75);
}
.hero-btn--ghost:hover {
  border-color: rgb(var(--acid-rgb));
  color: rgb(var(--acid-rgb));
}
.hero-stats {
  display: flex;
  gap: 42px;
  margin-top: 56px;
}
.hero-stats div {
  display: flex;
  flex-direction: column;
}
.hero-stats strong {
  font-family: 'Space Grotesk', sans-serif;
  font-size: 28px;
  font-weight: 600;
  color: rgb(var(--paper-rgb));
}
.hero-stats span {
  margin-top: 2px;
  font-family: 'JetBrains Mono', monospace;
  font-size: 9px;
  letter-spacing: 0.2em;
  text-transform: uppercase;
  color: rgb(var(--paper-rgb) / 0.35);
}

.hero-visual {
  position: relative;
}
.banner-card {
  position: relative;
  aspect-ratio: 4 / 5;
  max-height: 560px;
  overflow: hidden;
  border: 1px solid rgb(var(--paper-rgb) / 0.18);
  cursor: pointer;
  transform: rotate(1.5deg);
  transition: transform 0.5s cubic-bezier(0.16, 1, 0.3, 1), border-color 0.3s;
}
.banner-card:hover {
  transform: rotate(0deg) translateY(-4px);
  border-color: rgb(var(--acid-rgb) / 0.5);
}
.banner-card img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  filter: grayscale(0.25) contrast(1.05);
  transition: transform 0.8s cubic-bezier(0.16, 1, 0.3, 1);
}
.banner-card:hover img {
  transform: scale(1.04);
}
.banner-overlay {
  position: absolute;
  inset: 0;
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  padding: 28px;
  color: rgb(var(--scrim-text-rgb));
  background: linear-gradient(180deg, rgb(var(--scrim-rgb) / 0.05) 30%, rgb(var(--scrim-rgb) / 0.88));
}
.banner-subtitle {
  margin: 0 0 8px;
  font-family: 'JetBrains Mono', monospace;
  font-size: 9px;
  letter-spacing: 0.24em;
  text-transform: uppercase;
  color: rgb(var(--scrim-text-rgb) / 0.55);
}
.banner-overlay h2 {
  margin: 0;
  font-family: 'Space Grotesk', 'PingFang SC', sans-serif;
  font-size: clamp(24px, 2.6vw, 38px);
  font-weight: 600;
  line-height: 1.05;
  letter-spacing: -0.03em;
}
.banner-arrow {
  display: grid;
  place-items: center;
  width: 44px;
  height: 44px;
  flex: none;
  border: 1px solid rgb(var(--scrim-text-rgb) / 0.35);
  border-radius: 999px;
  color: rgb(var(--accent-on-dark-rgb));
  transition: background 0.2s;
}
.banner-card:hover .banner-arrow {
  background: rgb(var(--acid-rgb) / 0.12);
}
.banner-indexes {
  position: absolute;
  top: 24px;
  left: 24px;
  display: flex;
  gap: 6px;
}
.banner-indexes button {
  width: 22px;
  height: 2px;
  background: rgb(var(--scrim-text-rgb) / 0.3);
  transition: background 0.2s, width 0.2s;
}
.banner-indexes button.active {
  width: 40px;
  background: rgb(var(--accent-on-dark-rgb));
}
.banner-caption {
  display: flex;
  justify-content: space-between;
  margin-top: 18px;
  padding: 0 4px;
}
.banner-count {
  font-family: 'JetBrains Mono', monospace;
  font-size: 10px;
  color: rgb(var(--paper-rgb) / 0.4);
}
.hero-fallback {
  position: relative;
  aspect-ratio: 4 / 5;
  max-height: 560px;
  border: 1px solid rgb(var(--paper-rgb) / 0.14);
  display: grid;
  place-items: center;
  background: rgb(var(--surface-2-rgb));
  overflow: hidden;
}
.fallback-orbit {
  position: absolute;
  inset: 10%;
  border: 1px solid rgb(var(--acid-rgb) / 0.2);
  border-radius: 999px;
}
.fallback-mark {
  font-family: 'Space Grotesk', sans-serif;
  font-size: 160px;
  font-weight: 700;
  color: rgb(var(--paper-rgb) / 0.06);
}
.hero-fallback .eyebrow {
  position: absolute;
  bottom: 24px;
  left: 24px;
}
.hero-bottom {
  position: relative;
  z-index: 10;
  display: flex;
  justify-content: space-between;
  padding-bottom: 26px;
}
.hero-coord {
  font-family: 'JetBrains Mono', monospace;
  font-size: 9px;
  letter-spacing: 0.2em;
  color: rgb(var(--paper-rgb) / 0.25);
}

.section {
  margin-top: 120px;
}
.journal-grid {
  display: grid;
  grid-template-columns: minmax(0, 1.2fr) minmax(0, 0.8fr);
  gap: 48px;
}
.featured-article {
  display: block;
}
.featured-cover {
  position: relative;
  aspect-ratio: 16 / 10;
  overflow: hidden;
  background: rgb(var(--surface-rgb));
}
.featured-cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  filter: grayscale(0.3);
  transition: transform 0.7s cubic-bezier(0.16, 1, 0.3, 1), filter 0.4s;
}
.featured-article:hover .featured-cover img {
  transform: scale(1.04);
  filter: grayscale(0);
}
.featured-fallback {
  width: 100%;
  height: 100%;
  background:
    radial-gradient(circle at 30% 70%, rgb(var(--acid-rgb) / 0.18), transparent 55%),
    rgb(var(--surface-rgb));
}
.featured-index {
  position: absolute;
  top: 16px;
  left: 16px;
  font-family: 'JetBrains Mono', monospace;
  font-size: 9px;
  letter-spacing: 0.24em;
  color: rgb(var(--accent-on-dark-rgb));
}
.featured-body {
  padding-top: 22px;
}
.featured-meta {
  display: flex;
  gap: 18px;
  font-family: 'JetBrains Mono', monospace;
  font-size: 9px;
  letter-spacing: 0.18em;
  text-transform: uppercase;
  color: rgb(var(--paper-rgb) / 0.35);
}
.featured-meta span:first-child {
  color: rgb(var(--acid-rgb));
}
.featured-body h3 {
  margin: 14px 0 10px;
  font-family: 'Space Grotesk', 'PingFang SC', sans-serif;
  font-size: clamp(26px, 3vw, 40px);
  font-weight: 600;
  line-height: 1.15;
  letter-spacing: -0.03em;
  transition: color 0.2s;
}
.featured-article:hover h3 {
  color: rgb(var(--acid-rgb));
}
.featured-body p {
  margin: 0 0 18px;
  color: rgb(var(--paper-rgb) / 0.45);
  font-size: 13px;
  line-height: 1.75;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.featured-read {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-family: 'JetBrains Mono', monospace;
  font-size: 9px;
  letter-spacing: 0.2em;
  text-transform: uppercase;
  color: rgb(var(--paper-rgb) / 0.5);
}
.journal-side {
  display: flex;
  flex-direction: column;
}
.side-article {
  display: grid;
  grid-template-columns: 30px minmax(0, 1fr) 24px;
  gap: 16px;
  padding: 22px 0;
  border-top: 1px solid rgb(var(--paper-rgb) / 0.1);
  transition: background 0.2s;
}
.side-article:last-child {
  border-bottom: 1px solid rgb(var(--paper-rgb) / 0.1);
}
.side-index {
  font-family: 'JetBrains Mono', monospace;
  font-size: 10px;
  color: rgb(var(--paper-rgb) / 0.3);
  padding-top: 3px;
}
.side-meta {
  display: flex;
  gap: 12px;
  font-family: 'JetBrains Mono', monospace;
  font-size: 8px;
  letter-spacing: 0.16em;
  text-transform: uppercase;
  color: rgb(var(--paper-rgb) / 0.32);
}
.side-meta span:first-child {
  color: rgb(var(--acid-rgb));
}
.side-article h4 {
  margin: 8px 0 6px;
  font-family: 'Space Grotesk', 'PingFang SC', sans-serif;
  font-size: 19px;
  font-weight: 600;
  line-height: 1.25;
  letter-spacing: -0.02em;
  transition: color 0.2s;
}
.side-article:hover h4 {
  color: rgb(var(--acid-rgb));
}
.side-article p {
  margin: 0;
  color: rgb(var(--paper-rgb) / 0.38);
  font-size: 12px;
  line-height: 1.6;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.side-arrow {
  color: rgb(var(--paper-rgb) / 0.3);
  transition: color 0.2s, transform 0.2s;
}
.side-article:hover .side-arrow {
  color: rgb(var(--acid-rgb));
  transform: rotate(45deg);
}
.works-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 20px;
}
.lab-band {
  position: relative;
  overflow: hidden;
  margin-top: 120px;
  padding: 1px 0 100px;
  border-top: 1px solid rgb(var(--paper-rgb) / 0.1);
  border-bottom: 1px solid rgb(var(--paper-rgb) / 0.1);
  background:
    radial-gradient(circle at 85% 10%, rgb(var(--acid-rgb) / 0.06), transparent 40%),
    rgb(var(--surface-3-rgb));
}
.lab-stars {
  z-index: 0;
}
.lab-band > .container-nf {
  position: relative;
  z-index: 1;
}
.lab-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 20px;
}
.notes-list {
  margin-top: 8px;
}
.cta-panel {
  position: relative;
  isolation: isolate;
  overflow: hidden;
  padding: 72px 0 24px;
  border-top: 1px solid rgb(var(--paper-rgb) / 0.1);
}
.cta-bottom {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 24px;
  flex-wrap: wrap;
  margin-top: 48px;
}
.cta-mail {
  display: inline-flex;
  align-items: center;
  gap: 10px;
  font-family: 'Space Grotesk', 'PingFang SC', sans-serif;
  font-size: clamp(20px, 2.6vw, 34px);
  color: rgb(var(--paper-rgb));
  border-bottom: 1px solid rgb(var(--paper-rgb) / 0.25);
  padding-bottom: 6px;
  transition: color 0.2s, border-color 0.2s;
}
.cta-mail:hover {
  color: rgb(var(--acid-rgb));
  border-color: rgb(var(--acid-rgb));
}
.cta-link {
  font-family: 'JetBrains Mono', monospace;
  font-size: 10px;
  letter-spacing: 0.18em;
  text-transform: uppercase;
  color: rgb(var(--paper-rgb) / 0.45);
  transition: color 0.2s;
}
.cta-link:hover {
  color: rgb(var(--acid-rgb));
}
.empty-hint {
  padding: 48px 0;
  border-top: 1px solid rgb(var(--paper-rgb) / 0.1);
  color: rgb(var(--paper-rgb) / 0.35);
  font-size: 13px;
}
.skeleton-grid {
  display: grid;
  grid-template-columns: 1.2fr 0.8fr;
  gap: 48px;
}
.skeleton {
  background: linear-gradient(90deg, rgb(var(--paper-rgb) / 0.04), rgb(var(--paper-rgb) / 0.08), rgb(var(--paper-rgb) / 0.04));
  background-size: 200% 100%;
  animation: shimmer 1.6s infinite;
}
.skeleton-feature {
  aspect-ratio: 16 / 12;
}
.skeleton-list {
  display: flex;
  flex-direction: column;
  gap: 18px;
}
.skeleton-row {
  height: 100px;
}
@keyframes shimmer {
  0% { background-position: 200% 0; }
  100% { background-position: -200% 0; }
}
@media (max-width: 1080px) {
  .hero-inner {
    grid-template-columns: 1fr;
  }
  .hero-visual {
    display: none;
  }
  .works-grid,
  .lab-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
  .journal-grid {
    grid-template-columns: 1fr;
  }
}
@media (max-width: 720px) {
  .hero {
    min-height: auto;
    padding-top: 32px;
  }
  .hero-title {
    font-size: clamp(64px, 22vw, 110px);
  }
  .hero-sub {
    margin-top: 28px;
  }
  .hero-stats {
    gap: 28px;
    margin-top: 36px;
  }
  .hero-bottom {
    display: none;
  }
  .works-grid,
  .lab-grid {
    grid-template-columns: 1fr;
  }
  .section {
    margin-top: 80px;
  }
  .lab-band {
    margin-top: 80px;
    padding-bottom: 64px;
  }
}
</style>
