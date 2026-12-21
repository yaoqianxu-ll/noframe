<template>
  <div>
    <section class="mh-hero">
      <video
        ref="heroVideo"
        class="mh-media"
        poster="/videos/hero-3d-poster.jpg"
        autoplay
        muted
        loop
        playsinline
        preload="metadata"
        aria-hidden="true"
      >
        <source src="/videos/hero-3d.webm" type="video/webm" />
        <source src="/videos/hero-3d.mp4" type="video/mp4" />
      </video>
      <span class="mh-shade" aria-hidden="true" />
      <span class="mh-grain" aria-hidden="true" />
      <div class="container-nf mh-inner">
        <p class="mh-kicker">A PERSONAL DIGITAL LABORATORY</p>
        <h1 class="mh-title">{{ site.siteName }}</h1>
        <p class="mh-cn">{{ home.description }}</p>
        <p class="mh-sub">这里没有固定的栏目。文章、作品、实验室和笔记，被放进同一个持续生长的工作台。</p>
        <div class="mh-actions">
          <RouterLink
            v-if="!isExternalHomeLink(home.primaryLink)"
            :to="home.primaryLink"
            class="mh-btn"
          >
            {{ home.primaryLabel }}
            <ArrowUpRight :size="15" />
          </RouterLink>
          <a
            v-else
            :href="home.primaryLink"
            class="mh-btn"
            :target="opensNewTab(home.primaryLink) ? '_blank' : undefined"
            :rel="opensNewTab(home.primaryLink) ? 'noopener noreferrer' : undefined"
          >
            {{ home.primaryLabel }}
            <ArrowUpRight :size="15" />
          </a>
          <RouterLink
            v-if="!isExternalHomeLink(home.secondaryLink)"
            :to="home.secondaryLink"
            class="mh-link"
          >
            {{ home.secondaryLabel }}
          </RouterLink>
          <a
            v-else
            :href="home.secondaryLink"
            class="mh-link"
            :target="opensNewTab(home.secondaryLink) ? '_blank' : undefined"
            :rel="opensNewTab(home.secondaryLink) ? 'noopener noreferrer' : undefined"
          >
            {{ home.secondaryLabel }}
          </a>
          <span class="mh-vol">VOL. {{ currentYear }} / OPEN STUDIO</span>
        </div>
      </div>

      <div class="container-nf mh-bottom">
        <nav class="mh-chapters" aria-label="快速入口">
          <RouterLink to="/journal"><i aria-hidden="true" />JOURNAL <b>01</b></RouterLink>
          <RouterLink to="/works">WORKS <b>02</b></RouterLink>
          <RouterLink to="/lab">LAB <b>03</b></RouterLink>
          <RouterLink to="/notes">NOTES <b>04</b></RouterLink>
        </nav>
        <span class="mh-hint">MOVE TO EXPLORE <i aria-hidden="true" /></span>
      </div>
    </section>

    <section class="mh-field container-nf">
      <div class="mh-field-head">
        <div>
          <p class="eyebrow">CONTENT INDEX</p>
          <h2 class="mh-field-title">所有东西，被放进同一张图。</h2>
        </div>
        <p class="mh-field-hint">{{ shouldMountScene ? home.sceneHint : '内容索引 · 点击直达' }}</p>
      </div>
      <div class="mh-field-stage">
        <component
          :is="SpatialScene"
          v-if="shouldMountScene"
          :items="sceneItems"
          :particle-count="Math.min(home.sceneParticles, 280)"
          :is-dark="theme.isDark"
          @select="openSceneItem"
          @unavailable="handleSceneUnavailable"
        />
        <HomeSpatialFallback
          v-else
          :items="sceneItems"
          :loading="loading"
          @select="openSceneItem"
        />
      </div>
    </section>

    <MarqueeStrip :items="marqueeItems" />

    <section v-reveal class="container-nf section">
      <SectionHeading
        index="01"
        eyebrow="LATEST WRITING"
        :title="home.journalTitle"
        :description="home.journalDescription"
        link-to="/journal"
      />
      <div v-if="loading" class="skeleton-grid">
        <div class="skeleton skeleton-feature" />
        <div class="skeleton-list">
          <div v-for="i in 3" :key="i" class="skeleton skeleton-row" />
        </div>
      </div>
      <div v-else-if="articles.length" class="journal-grid">
        <RouterLink :to="`/journal/${articles[0].slug}`" class="featured-article group">
          <div class="featured-body">
            <div class="featured-meta">
              <span>{{ articles[0].categoryName || 'JOURNAL' }}</span>
              <span>{{ formatDate(articles[0].publishTime || articles[0].createTime) }}</span>
              <span v-if="articles[0].location" class="meta-location">
                <MapPin :size="11" /> 发布地址 {{ articles[0].location }}
              </span>
            </div>
            <h3>{{ articles[0].title }}</h3>
            <p>{{ articles[0].summary }}</p>
            <span class="featured-read">阅读文章 <ArrowUpRight :size="15" /></span>
          </div>
          <div class="featured-cover">
            <img v-if="articles[0].cover" :src="articles[0].cover" :alt="articles[0].title" loading="lazy" />
            <div v-else class="featured-fallback" />
            <span class="featured-index">FEATURED / 01</span>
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
            <div class="side-main">
              <div class="side-meta">
                <span>{{ article.categoryName || 'JOURNAL' }}</span>
                <span>{{ formatDate(article.publishTime || article.createTime) }}</span>
                <span v-if="article.location" class="meta-location">
                  <MapPin :size="10" /> 发布地址 {{ article.location }}
                </span>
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
      <SectionHeading
        index="02"
        eyebrow="SELECTED WORKS"
        :title="home.worksTitle"
        :description="home.worksDescription"
        link-to="/works"
      />
      <div
        v-if="projects.length"
        class="works-grid"
        :class="{ 'works-grid--single': projects.length < 2 }"
      >
        <ProjectCard :project="projects[0]" :index="0" variant="featured" />
        <div v-if="projects.length > 1" class="works-side">
          <ProjectCard
            v-for="(project, index) in projects.slice(1)"
            :key="project.id"
            :project="project"
            :index="index + 1"
            variant="compact"
          />
        </div>
      </div>
      <div v-else class="empty-hint">作品正在整理中。</div>
    </section>

    <section class="lab-band">
      <HyperspeedCanvas class="lab-stars" :density="260" :speed="0.0048" />
      <div v-reveal class="container-nf section" style="margin-top: 0">
        <SectionHeading
          index="03"
          eyebrow="EXPERIMENTS"
          :title="home.labsTitle"
          :description="home.labsDescription"
          link-to="/lab"
        />
        <div v-if="labs.length" class="lab-grid">
          <LabCard v-for="(lab, index) in labs.slice(0, 3)" :key="lab.id" :lab="lab" :index="index" />
        </div>
        <div v-else class="empty-hint">实验室暂时安静。</div>
      </div>
    </section>

    <section v-reveal class="container-nf section">
      <SectionHeading
        index="04"
        eyebrow="RECENTLY"
        title="最近发生"
        description="站点各个角落刚刚发生的事。"
        link-to="/archive"
      />

      <div class="recent-tabs" role="tablist" aria-label="最近发生">
        <button
          v-for="(tab, i) in recentTabs"
          :key="tab.key"
          type="button"
          role="tab"
          class="recent-tab"
          :class="{ 'is-active': activeTab === tab.key }"
          :aria-selected="activeTab === tab.key"
          @click="activeTab = tab.key"
        >
          <span class="recent-tab-index">{{ String(i + 1).padStart(2, '0') }}</span>
          <span class="recent-tab-label">{{ tab.label }}</span>
        </button>
      </div>

      <div class="recent-panel">
        <div v-if="loading" class="recent-skeleton">
          <div v-for="i in 4" :key="i" class="recent-skeleton-row" />
        </div>

        <template v-else>
          <!-- 最新文章 -->
          <div v-if="activeTab === 'articles'">
            <div v-if="articles.length" class="recent-article-list">
              <RouterLink
                v-for="article in articles.slice(0, 4)"
                :key="article.id"
                :to="`/journal/${article.slug}`"
                class="recent-article"
              >
                <div class="recent-article-body">
                  <div class="recent-article-meta">
                    <span class="recent-date">{{ formatDate(article.publishTime || article.createTime) }}</span>
                    <span class="recent-cat">{{ article.categoryName || 'JOURNAL' }}</span>
                  </div>
                  <h3>{{ article.title }}</h3>
                </div>
                <ArrowUpRight :size="18" class="recent-arrow" />
              </RouterLink>
            </div>
            <p v-else class="recent-empty">这里还很安静。</p>
          </div>

          <!-- 最新相册 -->
          <div v-else-if="activeTab === 'albums'">
            <div v-if="albums.length" class="recent-album-grid">
              <RouterLink
                v-for="album in albums"
                :key="album.id"
                :to="`/gallery/${album.slug}`"
                class="recent-album"
              >
                <div class="recent-album-cover">
                  <img v-if="album.cover" :src="album.cover" :alt="album.title" loading="lazy" />
                  <span v-else class="recent-album-letter">{{ (album.title || 'A').slice(0, 1).toUpperCase() }}</span>
                  <span class="recent-album-count">{{ album.photoCount }} 张</span>
                </div>
                <h3>{{ album.title }}</h3>
              </RouterLink>
            </div>
            <p v-else class="recent-empty">这里还很安静。</p>
          </div>

          <!-- 最新留言 -->
          <div v-else-if="activeTab === 'messages'">
            <div v-if="guestbookMessages.length" class="recent-msg-list">
              <RouterLink
                v-for="message in guestbookMessages"
                :key="message.id"
                to="/guestbook"
                class="recent-msg"
              >
                <div class="recent-msg-head">
                  <span class="recent-msg-nick">{{ message.nickname || '匿名访客' }}</span>
                  <span class="recent-msg-time">{{ formatDate(message.createTime) }}</span>
                </div>
                <p class="recent-msg-content">{{ message.content }}</p>
              </RouterLink>
            </div>
            <p v-else class="recent-empty">这里还很安静。</p>
          </div>

          <!-- 专栏更新 -->
          <div v-else>
            <div v-if="seriesUpdates.length" class="recent-series-list">
              <RouterLink
                v-for="series in seriesUpdates"
                :key="series.id"
                :to="`/series/${series.slug}`"
                class="recent-series"
              >
                <div class="recent-series-cover">
                  <img v-if="series.cover" :src="series.cover" :alt="series.title" loading="lazy" />
                  <span v-else class="recent-series-letter">{{ (series.title || 'S').slice(0, 1).toUpperCase() }}</span>
                </div>
                <div class="recent-series-body">
                  <h3>{{ series.title }}</h3>
                  <p v-if="series.description">{{ series.description }}</p>
                  <p v-else class="muted">暂无简介</p>
                  <span class="recent-series-count">{{ series.articleCount }} 篇文章</span>
                </div>
                <ArrowUpRight :size="18" class="recent-arrow" />
              </RouterLink>
            </div>
            <p v-else class="recent-empty">这里还很安静。</p>
          </div>
        </template>
      </div>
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
          :glow="theme.isDark ? 0.4 : 0.5"
          :haze="theme.isDark ? 0.2 : 0.06"
          :intensity="theme.isDark ? 0.7 : 0.75"
          :saturation="theme.isDark ? 0.4 : 0.5"
          :opacity="theme.isDark ? 0.55 : 0.5"
          :light-mode="!theme.isDark"
          :follow-mouse="false"
          :cursor-shadow="false"
          :click-pulse="false"
        />
        <p class="eyebrow mb-6">{{ home.ctaEyebrow }}</p>
        <h2 class="display-title text-5xl md:text-7xl">
          {{ home.ctaTitle }}<br />
          <span class="text-acid shiny-text">{{ home.ctaAccent }}</span>
        </h2>
        <p class="cta-desc">{{ home.ctaDescription }}</p>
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
import { computed, defineAsyncComponent, onBeforeUnmount, onMounted, ref } from 'vue'
import { RouterLink, useRouter } from 'vue-router'
import { ArrowUpRight, MapPin } from 'lucide-vue-next'
import LightRays from '@/components/bits/vuebits/LightRays.vue'
import MarqueeStrip from '@/components/bits/MarqueeStrip.vue'
import HyperspeedCanvas from '@/components/bits/HyperspeedCanvas.vue'
import { useThemeStore } from '@/stores/theme'
import SectionHeading from '@/components/SectionHeading.vue'
import ProjectCard from '@/components/ProjectCard.vue'
import LabCard from '@/components/LabCard.vue'
import HomeSpatialFallback from './HomeSpatialFallback.vue'
import { getBanners, trackBannerClick, type BannerVO } from '@/api/site'
import { getFeaturedProjects, pageArticles, pageLabs, type ArticleVO, type LabVO, type ProjectVO } from '@/api/content'
import { getAlbums, type AlbumVO } from '@/api/gallery'
import { getGuestbookMessages, type GuestbookVO } from '@/api/interaction'
import { getSeriesList, type SeriesVO } from '@/api/series'
import { useSiteStore } from '@/stores/site'
import { useSeo } from '@/composables/useSeo'
import { formatDate } from '@/lib/utils'
import { isExternalHomeLink, resolveHomeConfig, safeHomeLink } from './homeConfig'
import type { SpatialItem } from './homeScene'

const SpatialScene = defineAsyncComponent(() => import('./HomeSpatialScene.vue'))
const site = useSiteStore()
const theme = useThemeStore()
const router = useRouter()
const home = computed(() => resolveHomeConfig(site.config.homepage))
const currentYear = new Date().getFullYear()
const heroVideo = ref<HTMLVideoElement | null>(null)
const raysColor = computed(() => (theme.isDark ? '#f2ffd8' : '#9ad612'))


const loading = ref(true)
const banners = ref<BannerVO[]>([])
const articles = ref<ArticleVO[]>([])
const articleTotal = ref(0)
const projects = ref<ProjectVO[]>([])
const labs = ref<LabVO[]>([])
const albums = ref<AlbumVO[]>([])
const guestbookMessages = ref<GuestbookVO[]>([])
const seriesUpdates = ref<SeriesVO[]>([])
const recentTabs = [
  { key: 'articles', label: '最新文章' },
  { key: 'albums', label: '最新相册' },
  { key: 'messages', label: '最新留言' },
  { key: 'series', label: '专栏更新' },
] as const
type RecentTab = (typeof recentTabs)[number]['key']
const activeTab = ref<RecentTab>('articles')
const activeBanner = ref(0)
let bannerTimer: ReturnType<typeof setInterval> | undefined
const sceneCapable = ref(false)
const sceneFailed = ref(false)
let webglSupported: boolean | null = null
let reducedMotionQuery: MediaQueryList | null = null
let capabilityTimer: ReturnType<typeof setTimeout> | undefined
let heroObserver: IntersectionObserver | null = null
let unmounted = false

const sceneItems = computed<SpatialItem[]>(() => {
  const articleItems: SpatialItem[] = articles.value.map((article) => ({
    id: `article-${article.id}`,
    type: 'article',
    title: article.title,
    meta: article.categoryName || formatDate(article.publishTime || article.createTime),
    path: `/journal/${article.slug}`,
  }))
  const projectItems: SpatialItem[] = projects.value.map((project) => ({
    id: `work-${project.id}`,
    type: 'work',
    title: project.title,
    meta: project.techStack?.[0] || 'PROJECT',
    path: `/works/${project.slug}`,
  }))
  const labItems: SpatialItem[] = labs.value.map((lab) => ({
    id: `lab-${lab.id}`,
    type: 'lab',
    title: lab.title,
    meta: lab.category || 'EXPERIMENT',
    path: `/lab/${lab.slug}`,
  }))

  // 按文章 → 作品 → 实验轮流取样，避免某一种内容占满场景。
  const groups = [articleItems, projectItems, labItems]
  const result: SpatialItem[] = []
  for (let cursor = 0; result.length < home.value.sceneMaxObjects; cursor += 1) {
    let added = false
    for (const group of groups) {
      const item = group[cursor]
      if (!item) continue
      result.push(item)
      added = true
      if (result.length >= home.value.sceneMaxObjects) break
    }
    if (!added) break
  }
  return result
})

const shouldMountScene = computed(
  () =>
    home.value.sceneEnabled &&
    sceneCapable.value &&
    !sceneFailed.value &&
    sceneItems.value.length > 0,
)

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
  const link = safeHomeLink(banner.linkUrl, '')
  if (!link) return
  if (/^mailto:/i.test(link)) {
    window.location.href = link
    return
  }
  if (/^https?:\/\//.test(link)) {
    window.open(link, banner.linkTarget === '_blank' ? '_blank' : '_self')
  } else {
    router.push(link)
  }
}

function opensNewTab(link: string) {
  return /^https?:\/\//i.test(link)
}

function openSceneItem(path: string) {
  router.push(path)
}

function handleSceneUnavailable() {
  sceneFailed.value = true
}

function byCreateTimeDesc<T extends { createTime: string }>(a: T, b: T) {
  const toTime = (value: string) => new Date(value.replace(' ', 'T')).getTime() || 0
  return toTime(b.createTime) - toTime(a.createTime)
}

function detectWebGLSupport() {
  if (webglSupported !== null) return webglSupported
  try {
    const canvas = document.createElement('canvas')
    const context = canvas.getContext('webgl2') || canvas.getContext('webgl')
    webglSupported = Boolean(context)
    context?.getExtension('WEBGL_lose_context')?.loseContext()
  } catch {
    webglSupported = false
  }
  return webglSupported
}

function evaluateSceneCapability() {
  if (typeof window === 'undefined' || typeof navigator === 'undefined') return
  const reducedMotion =
    reducedMotionQuery?.matches ?? window.matchMedia('(prefers-reduced-motion: reduce)').matches
  const connection = (navigator as Navigator & { connection?: { saveData?: boolean } }).connection
  const deviceMemory = (navigator as Navigator & { deviceMemory?: number }).deviceMemory
  const cores = navigator.hardwareConcurrency || 0
  const constrained =
    Boolean(connection?.saveData) ||
    (deviceMemory !== undefined && deviceMemory <= 2) ||
    (cores > 0 && cores <= 2)
  sceneCapable.value = !reducedMotion && !constrained && detectWebGLSupport()
}

function scheduleSceneCapabilityCheck() {
  if (capabilityTimer) clearTimeout(capabilityTimer)
  capabilityTimer = setTimeout(evaluateSceneCapability, 180)
}

onMounted(async () => {
  reducedMotionQuery = window.matchMedia('(prefers-reduced-motion: reduce)')
  reducedMotionQuery.addEventListener('change', evaluateSceneCapability)
  window.addEventListener('resize', scheduleSceneCapabilityCheck, { passive: true })
  evaluateSceneCapability()

  const video = heroVideo.value
  if (video) {
    video.playbackRate = 0.8
    if (reducedMotionQuery.matches) {
      video.pause()
    } else {
      video.play().catch(() => undefined)
      heroObserver = new IntersectionObserver(
        ([entry]) => {
          if (!heroVideo.value) return
          if (entry.isIntersecting) heroVideo.value.play().catch(() => undefined)
          else heroVideo.value.pause()
        },
        { threshold: 0.05 },
      )
      heroObserver.observe(video)
    }
  }

  const [bannerData, articleData, projectData, labData, albumData, messageData, seriesData] =
    await Promise.all([
      getBanners('home').catch(() => [] as BannerVO[]),
      pageArticles({ page: 1, pageSize: 4 }).catch(() => null),
      getFeaturedProjects().catch(() => [] as ProjectVO[]),
      pageLabs({ page: 1, pageSize: 3 }).catch(() => null),
      getAlbums().catch(() => [] as AlbumVO[]),
      getGuestbookMessages(1, 4).catch(() => null),
      getSeriesList().catch(() => [] as SeriesVO[]),
    ])
  if (unmounted) return
  banners.value = bannerData
  articles.value = articleData?.records ?? []
  articleTotal.value = articleData?.total ?? 0
  projects.value = projectData.slice(0, 3)
  labs.value = labData?.records ?? []
  albums.value = [...albumData].sort(byCreateTimeDesc).slice(0, 4)
  guestbookMessages.value = messageData?.records ?? []
  seriesUpdates.value = [...seriesData].sort(byCreateTimeDesc).slice(0, 4)
  loading.value = false
  startCarousel()
})

onBeforeUnmount(() => {
  unmounted = true
  if (bannerTimer) clearInterval(bannerTimer)
  if (capabilityTimer) clearTimeout(capabilityTimer)
  heroObserver?.disconnect()
  heroObserver = null
  reducedMotionQuery?.removeEventListener('change', evaluateSceneCapability)
  window.removeEventListener('resize', scheduleSceneCapabilityCheck)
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
/* 日间模式的日光装饰：太阳、轨道环与半调纹理，只在亮色下出现 */
.hero-sun,
.hero-rings,
.hero-halftone {
  display: none;
}
[data-theme='light'] .hero-sun {
  display: block;
  position: absolute;
  top: -24%;
  right: -10%;
  width: 58vw;
  height: 58vw;
  max-width: 980px;
  max-height: 980px;
  border-radius: 999px;
  background:
    radial-gradient(
      circle at 48% 48%,
      rgb(var(--fx-amber-rgb) / 0.52) 0%,
      rgb(var(--fx-acid-rgb) / 0.2) 32%,
      transparent 66%
    );
  filter: blur(34px);
  animation: hero-sun-breathe 14s ease-in-out infinite;
}
[data-theme='light'] .hero-rings {
  display: block;
  position: absolute;
  top: 50%;
  right: 5.5%;
  width: min(46vw, 680px);
  height: min(46vw, 680px);
  transform: translateY(-50%);
}
[data-theme='light'] .hero-rings span {
  position: absolute;
  inset: 0;
  border: 1px solid rgb(var(--paper-rgb) / 0.09);
  border-radius: 999px;
}
[data-theme='light'] .hero-rings span:nth-child(2) {
  inset: 11%;
  border-color: rgb(var(--fx-acid-rgb) / 0.42);
  border-style: dashed;
  animation: hero-ring-spin 54s linear infinite;
}
[data-theme='light'] .hero-rings span:nth-child(3) {
  inset: 24%;
  border-color: rgb(var(--fx-teal-rgb) / 0.3);
  animation: hero-ring-spin 72s linear infinite reverse;
}
[data-theme='light'] .hero-rings span:nth-child(2)::after {
  content: '';
  position: absolute;
  top: -4px;
  left: 50%;
  width: 8px;
  height: 8px;
  border-radius: 999px;
  background: rgb(var(--fx-acid-rgb));
  box-shadow: 0 0 18px rgb(var(--fx-acid-rgb) / 0.9);
  transform: translateX(-50%);
}
[data-theme='light'] .hero-halftone {
  display: block;
  position: absolute;
  left: -6%;
  bottom: -14%;
  width: 42vw;
  height: 42vw;
  background-image: radial-gradient(rgb(var(--paper-rgb) / 0.26) 1.1px, transparent 1.1px);
  background-size: 9px 9px;
  mask-image: radial-gradient(circle at 34% 70%, black 0%, rgb(0 0 0 / 0.55) 34%, transparent 68%);
  -webkit-mask-image: radial-gradient(circle at 34% 70%, black 0%, rgb(0 0 0 / 0.55) 34%, transparent 68%);
  opacity: 0.5;
  animation: hero-halftone-drift 16s ease-in-out infinite alternate;
}
@keyframes hero-sun-breathe {
  0%,
  100% {
    opacity: 0.75;
    transform: scale(1);
  }
  50% {
    opacity: 1;
    transform: scale(1.05);
  }
}
@keyframes hero-ring-spin {
  to {
    transform: rotate(360deg);
  }
}
@keyframes hero-halftone-drift {
  from {
    transform: translate3d(0, 0, 0);
  }
  to {
    transform: translate3d(1.6vw, -1.2vw, 0);
  }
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
  gap: 64px;
  align-items: center;
  flex: 1;
  padding-top: 32px;
  padding-bottom: 32px;
}
.hero-eyebrow {
  margin-bottom: 30px;
  font-size: 11px;
  letter-spacing: 0.2em;
  color: rgb(var(--paper-rgb) / 0.52);
  animation: hero-rise 0.8s cubic-bezier(0.16, 1, 0.3, 1) 0.05s both;
}
.hero-title {
  animation: hero-rise 1s cubic-bezier(0.16, 1, 0.3, 1) 0.12s both;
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
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: clamp(72px, 11vw, 176px);
  font-weight: 700;
  line-height: 0.9;
  letter-spacing: -0.045em;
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
[data-theme='light'] .hero-title .block:first-child {
  text-shadow: 0.032em 0.04em 0 rgb(var(--fx-acid-rgb) / 0.5);
}
[data-theme='light'] .hero-outline {
  -webkit-text-stroke-color: rgb(var(--acid-rgb) / 0.55);
}
[data-theme='light'] .hero-outline .text-acid {
  color: rgb(var(--fx-acid-rgb));
}
.hero-desc {
  max-width: 30em;
  margin: 36px 0 0;
  font-size: 16px;
  line-height: 1.85;
  color: rgb(var(--paper-rgb) / 0.6);
  animation: hero-rise 0.9s cubic-bezier(0.16, 1, 0.3, 1) 0.26s both;
}
[data-theme='light'] .hero-desc {
  color: rgb(var(--paper-rgb) / 0.7);
}
.hero-focus {
  display: flex;
  align-items: center;
  gap: 10px;
  margin: 20px 0 0;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 11px;
  letter-spacing: 0.16em;
  color: rgb(var(--paper-rgb) / 0.45);
  animation: hero-rise 0.9s cubic-bezier(0.16, 1, 0.3, 1) 0.32s both;
}
.hero-focus-dot {
  width: 6px;
  height: 6px;
  border-radius: 999px;
  background: rgb(var(--acid-rgb));
  box-shadow: 0 0 12px rgb(var(--acid-rgb) / 0.7);
}
.hero-focus-label {
  text-transform: uppercase;
}
.hero-type {
  margin: 0;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 13px;
  letter-spacing: 0.04em;
  color: rgb(var(--acid-rgb));
}
.hero-actions {
  display: flex;
  gap: 14px;
  margin-top: 36px;
  flex-wrap: wrap;
}
.hero-btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  height: 54px;
  padding: 0 30px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 12px;
  letter-spacing: 0.16em;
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
  color: rgb(var(--paper-rgb) / 0.8);
}
.hero-btn--ghost:hover {
  border-color: rgb(var(--acid-rgb));
  color: rgb(var(--acid-rgb));
}
.hero-stats {
  display: flex;
  margin-top: 52px;
}
.hero-stats div {
  display: flex;
  flex-direction: column;
  padding-right: 40px;
}
.hero-stats div + div {
  padding-left: 40px;
  border-left: 1px solid rgb(var(--paper-rgb) / 0.14);
}
.hero-stats strong {
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 34px;
  font-weight: 600;
  line-height: 1;
  color: rgb(var(--paper-rgb));
}
.hero-stats span {
  margin-top: 8px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 11px;
  letter-spacing: 0.12em;
  color: rgb(var(--paper-rgb) / 0.45);
}

.hero-visual {
  position: relative;
  display: flex;
  min-width: 0;
  flex-direction: column;
  gap: 12px;
}
.hero-stage {
  position: relative;
  display: flex;
  height: clamp(520px, 56vh, 600px);
  min-height: 0;
  flex-direction: column;
  overflow: hidden;
}
.stage-float-hint {
  position: absolute;
  top: 2px;
  right: 4px;
  z-index: 4;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.06em;
  color: rgb(var(--paper-rgb) / 0.36);
  pointer-events: none;
}
.stage-body {
  position: relative;
  z-index: 1;
  min-height: 0;
  flex: 1;
}
.hero-banner {
  display: flex;
  min-height: 64px;
  align-items: center;
  gap: 12px;
  padding: 8px 14px 8px 8px;
  border: 1px solid rgb(var(--paper-rgb) / 0.12);
  background: rgb(var(--surface-2-rgb) / 0.62);
  cursor: pointer;
  transition:
    transform 0.25s,
    border-color 0.25s,
    background 0.25s;
}
.hero-banner:hover,
.hero-banner:focus-within {
  border-color: rgb(var(--acid-rgb) / 0.48);
  background: rgb(var(--surface-rgb) / 0.9);
  transform: translateY(-2px);
}
.hero-banner:focus-within {
  box-shadow: 0 0 0 2px rgb(var(--acid-rgb) / 0.45);
}
[data-theme='light'] .hero-banner {
  background: rgb(var(--surface-rgb) / 0.82);
  box-shadow: 0 16px 34px -30px rgb(52 43 24 / 0.4);
}
.hero-banner-main {
  display: flex;
  min-width: 0;
  flex: 1;
  align-items: center;
  gap: 12px;
  padding: 0;
  color: inherit;
  text-align: left;
  cursor: pointer;
}
.hero-banner-main:focus-visible {
  outline: none;
}
.hero-banner-thumb {
  width: 78px;
  height: 46px;
  flex: none;
  overflow: hidden;
  border: 1px solid rgb(var(--paper-rgb) / 0.12);
  background: rgb(var(--surface-3-rgb));
}
.hero-banner-thumb img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  filter: grayscale(0.2) contrast(1.04);
  transition:
    transform 0.45s cubic-bezier(0.16, 1, 0.3, 1),
    filter 0.25s;
}
.hero-banner:hover .hero-banner-thumb img,
.hero-banner:focus-within .hero-banner-thumb img {
  filter: grayscale(0) contrast(1.04);
  transform: scale(1.06);
}
.hero-banner-copy {
  display: flex;
  min-width: 0;
  flex: 1;
  flex-direction: column;
  gap: 2px;
}
.hero-banner-eyebrow {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 8px;
  line-height: 1.2;
  letter-spacing: 0.15em;
  color: rgb(var(--acid-rgb));
}
.hero-banner-copy strong {
  overflow: hidden;
  color: rgb(var(--paper-rgb) / 0.9);
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 14px;
  font-weight: 600;
  line-height: 1.3;
  letter-spacing: -0.01em;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.hero-banner-indexes {
  display: flex;
  align-items: center;
  gap: 5px;
}
.hero-banner-indexes button {
  width: 13px;
  height: 2px;
  padding: 0;
  background: rgb(var(--paper-rgb) / 0.2);
  transition:
    width 0.25s,
    background 0.25s;
}
.hero-banner-indexes button.active {
  width: 26px;
  background: rgb(var(--acid-rgb));
}
.hero-banner-arrow {
  flex: none;
  color: rgb(var(--paper-rgb) / 0.36);
  transition:
    color 0.2s,
    transform 0.2s;
}
.hero-banner:hover .hero-banner-arrow,
.hero-banner:focus-within .hero-banner-arrow {
  color: rgb(var(--acid-rgb));
  transform: translate(2px, -2px);
}
.hero-bottom {
  position: relative;
  z-index: 10;
  display: flex;
  justify-content: space-between;
  padding-bottom: 26px;
}
.hero-coord {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.2em;
  color: rgb(var(--paper-rgb) / 0.25);
}

.section {
  margin-top: clamp(88px, 9vw, 124px);
}
.journal-grid {
  display: grid;
  grid-template-columns: minmax(0, 1.5fr) minmax(0, 0.85fr);
  gap: 56px;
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
  padding: 4px 8px;
  background: rgb(var(--scrim-rgb) / 0.55);
  backdrop-filter: blur(8px);
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.2em;
  color: rgb(var(--accent-on-dark-rgb));
}
.featured-body {
  padding-bottom: 24px;
}
.featured-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 18px;
  row-gap: 6px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10.5px;
  letter-spacing: 0.14em;
  text-transform: uppercase;
  color: rgb(var(--paper-rgb) / 0.44);
}
.featured-meta span:first-child {
  color: rgb(var(--acid-rgb));
}
.featured-body h3 {
  margin: 14px 0 12px;
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: clamp(26px, 2.8vw, 38px);
  font-weight: 600;
  line-height: 1.2;
  letter-spacing: -0.025em;
  color: rgb(var(--paper-rgb) / 0.95);
  transition: color 0.2s;
}
.featured-article:hover h3 {
  color: rgb(var(--acid-rgb));
}
.featured-body p {
  margin: 0 0 18px;
  color: rgb(var(--paper-rgb) / 0.54);
  font-size: 14px;
  line-height: 1.75;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
[data-theme='light'] .featured-body p {
  color: rgb(var(--paper-rgb) / 0.6);
}
.featured-read {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  letter-spacing: 0.16em;
  text-transform: uppercase;
  color: rgb(var(--paper-rgb) / 0.55);
}
.journal-side {
  display: flex;
  flex-direction: column;
}
.side-article {
  display: grid;
  grid-template-columns: 32px minmax(0, 1fr) 24px;
  gap: 16px;
  align-items: start;
  flex: 1;
  padding: 24px 0;
  border-top: 1px solid rgb(var(--paper-rgb) / 0.1);
  transition: background 0.2s;
}
.side-article:last-child {
  border-bottom: 1px solid rgb(var(--paper-rgb) / 0.1);
}
.side-index {
  padding-top: 2px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 11px;
  color: rgb(var(--paper-rgb) / 0.34);
}
.side-arrow {
  margin-top: 2px;
  color: rgb(var(--paper-rgb) / 0.32);
  transition: color 0.2s, transform 0.2s;
}
.side-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  row-gap: 4px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10.5px;
  letter-spacing: 0.12em;
  text-transform: uppercase;
  color: rgb(var(--paper-rgb) / 0.4);
}
.meta-location {
  display: inline-flex;
  align-items: center;
  gap: 4px;
}
.side-meta span:first-child {
  color: rgb(var(--acid-rgb));
}
.side-article h4 {
  margin: 9px 0 7px;
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 21px;
  font-weight: 600;
  line-height: 1.3;
  letter-spacing: -0.02em;
  color: rgb(var(--paper-rgb) / 0.94);
  transition: color 0.2s;
}
.side-article:hover h4 {
  color: rgb(var(--acid-rgb));
}
.side-article p {
  margin: 0;
  color: rgb(var(--paper-rgb) / 0.5);
  font-size: 14px;
  line-height: 1.65;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
[data-theme='light'] .side-article p {
  color: rgb(var(--paper-rgb) / 0.58);
}
.side-main {
  min-width: 0;
}
.side-article:hover .side-arrow {
  color: rgb(var(--acid-rgb));
  transform: rotate(45deg);
}
.works-grid {
  display: grid;
  grid-template-columns: minmax(0, 1fr);
  gap: 24px;
  align-items: stretch;
}
.works-grid--single .works-side {
  display: none;
}
.works-side {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 24px;
}
.lab-band {
  position: relative;
  overflow: hidden;
  margin-top: clamp(88px, 9vw, 124px);
  padding: 1px 0 clamp(64px, 8vw, 104px);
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
  gap: 24px;
}
/* ===== 最近发生：聚合 tab 区 ===== */
.recent-tabs {
  display: flex;
  gap: 8px;
  margin-bottom: clamp(24px, 3vw, 36px);
  padding-bottom: 16px;
  border-bottom: 1px solid rgb(var(--paper-rgb) / 0.12);
  overflow-x: auto;
  scrollbar-width: none;
}
.recent-tabs::-webkit-scrollbar {
  display: none;
}
.recent-tab {
  display: inline-flex;
  align-items: baseline;
  gap: 8px;
  flex: none;
  padding: 9px 18px;
  border: 1px solid rgb(var(--paper-rgb) / 0.14);
  background: transparent;
  color: rgb(var(--paper-rgb) / 0.55);
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 12px;
  letter-spacing: 0.08em;
  white-space: nowrap;
  cursor: pointer;
  transition:
    color 0.2s,
    border-color 0.2s,
    background 0.2s;
}
.recent-tab:hover {
  color: rgb(var(--paper-rgb) / 0.85);
  border-color: rgb(var(--paper-rgb) / 0.3);
}
.recent-tab.is-active {
  color: rgb(var(--on-acid-rgb));
  background: rgb(var(--acid-rgb));
  border-color: rgb(var(--acid-rgb));
}
.recent-tab-index {
  font-size: 9px;
  opacity: 0.7;
}
.recent-panel {
  min-height: 120px;
}
.recent-article-list,
.recent-msg-list,
.recent-series-list {
  display: flex;
  flex-direction: column;
}
.recent-article {
  display: grid;
  grid-template-columns: minmax(0, 1fr) auto;
  align-items: center;
  gap: 20px;
  padding: 22px 0;
  border-top: 1px solid rgb(var(--paper-rgb) / 0.1);
  transition:
    background 0.2s,
    box-shadow 0.2s;
}
.recent-article:last-child {
  border-bottom: 1px solid rgb(var(--paper-rgb) / 0.1);
}
.recent-article-body {
  min-width: 0;
}
.recent-article-meta {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 14px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10.5px;
  letter-spacing: 0.12em;
  text-transform: uppercase;
  color: rgb(var(--paper-rgb) / 0.44);
}
.recent-cat {
  color: rgb(var(--acid-rgb));
}
.recent-article h3 {
  margin: 9px 0 0;
  overflow: hidden;
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: clamp(18px, 2vw, 22px);
  font-weight: 600;
  line-height: 1.3;
  letter-spacing: -0.02em;
  text-overflow: ellipsis;
  white-space: nowrap;
  color: rgb(var(--paper-rgb) / 0.94);
  transition: color 0.2s;
}
.recent-article:hover h3 {
  color: rgb(var(--acid-rgb));
}
.recent-arrow {
  flex: none;
  color: rgb(var(--paper-rgb) / 0.4);
  transition:
    color 0.2s,
    transform 0.2s;
}
.recent-article:hover .recent-arrow,
.recent-series:hover .recent-arrow {
  color: rgb(var(--acid-rgb));
  transform: rotate(45deg);
}
.recent-album-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 20px;
}
.recent-album {
  display: block;
  overflow: hidden;
  border: 1px solid rgb(var(--paper-rgb) / 0.1);
  background: rgb(var(--paper-rgb) / 0.02);
  transition:
    border-color 0.25s,
    transform 0.25s;
}
.recent-album:hover {
  border-color: rgb(var(--acid-rgb) / 0.5);
  transform: translateY(-3px);
}
.recent-album-cover {
  position: relative;
  display: grid;
  place-items: center;
  aspect-ratio: 4 / 3;
  overflow: hidden;
  background: rgb(var(--paper-rgb) / 0.05);
}
.recent-album-cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 0.5s ease;
}
.recent-album:hover .recent-album-cover img {
  transform: scale(1.05);
}
.recent-album-letter {
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 46px;
  font-weight: 700;
  color: rgb(var(--acid-rgb) / 0.5);
}
.recent-album-count {
  position: absolute;
  right: 8px;
  bottom: 8px;
  padding: 2px 8px;
  background: rgb(var(--ink-rgb) / 0.7);
  backdrop-filter: blur(4px);
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.12em;
  color: rgb(var(--paper-rgb) / 0.8);
}
.recent-album h3 {
  margin: 0;
  padding: 13px 14px 15px;
  overflow: hidden;
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 16px;
  font-weight: 600;
  color: rgb(var(--paper-rgb) / 0.9);
  text-overflow: ellipsis;
  white-space: nowrap;
}
.recent-msg {
  display: block;
  padding: 22px 0;
  border-top: 1px solid rgb(var(--paper-rgb) / 0.1);
  transition:
    background 0.2s,
    box-shadow 0.2s;
}
.recent-msg:last-child {
  border-bottom: 1px solid rgb(var(--paper-rgb) / 0.1);
}
.recent-msg-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 8px;
}
.recent-msg-nick {
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 15px;
  font-weight: 600;
  color: rgb(var(--acid-rgb));
}
.recent-msg-time {
  flex: none;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  letter-spacing: 0.1em;
  color: rgb(var(--paper-rgb) / 0.4);
}
.recent-msg-content {
  margin: 0;
  display: -webkit-box;
  overflow: hidden;
  font-size: 14px;
  line-height: 1.7;
  color: rgb(var(--paper-rgb) / 0.6);
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
}
.recent-series {
  display: grid;
  grid-template-columns: 96px minmax(0, 1fr) 24px;
  gap: 20px;
  align-items: center;
  padding: 20px 0;
  border-top: 1px solid rgb(var(--paper-rgb) / 0.1);
}
.recent-series:last-child {
  border-bottom: 1px solid rgb(var(--paper-rgb) / 0.1);
}
.recent-series-cover {
  display: grid;
  place-items: center;
  width: 96px;
  aspect-ratio: 4 / 3;
  overflow: hidden;
  border: 1px solid rgb(var(--paper-rgb) / 0.1);
  background: rgb(var(--paper-rgb) / 0.05);
}
.recent-series-cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.recent-series-letter {
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 30px;
  font-weight: 700;
  color: rgb(var(--acid-rgb) / 0.5);
}
.recent-series-body {
  min-width: 0;
}
.recent-series-body h3 {
  margin: 0 0 6px;
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 18px;
  font-weight: 600;
  letter-spacing: -0.02em;
  color: rgb(var(--paper-rgb) / 0.94);
  transition: color 0.2s;
}
.recent-series:hover .recent-series-body h3 {
  color: rgb(var(--acid-rgb));
}
.recent-series-body p {
  margin: 0 0 8px;
  display: -webkit-box;
  overflow: hidden;
  font-size: 13px;
  line-height: 1.65;
  color: rgb(var(--paper-rgb) / 0.5);
  -webkit-line-clamp: 1;
  -webkit-box-orient: vertical;
}
.recent-series-body p.muted {
  color: rgb(var(--paper-rgb) / 0.3);
}
.recent-series-count {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  letter-spacing: 0.1em;
  color: rgb(var(--paper-rgb) / 0.4);
}
.recent-empty {
  margin: 0;
  padding: 56px 0;
  border-top: 1px solid rgb(var(--paper-rgb) / 0.1);
  color: rgb(var(--paper-rgb) / 0.35);
  font-size: 13px;
}
.recent-skeleton {
  display: flex;
  flex-direction: column;
  gap: 16px;
}
.recent-skeleton-row {
  height: 64px;
  background: linear-gradient(
    90deg,
    rgb(var(--paper-rgb) / 0.04),
    rgb(var(--paper-rgb) / 0.08),
    rgb(var(--paper-rgb) / 0.04)
  );
  background-size: 200% 100%;
  animation: shimmer 1.6s infinite;
}
[data-theme='light'] .recent-article:hover,
[data-theme='light'] .recent-msg:hover {
  background: rgb(var(--fx-acid-rgb) / 0.07);
  box-shadow: inset 3px 0 0 rgb(var(--acid-rgb) / 0.55);
}
[data-theme='light'] .recent-msg-content {
  color: rgb(var(--paper-rgb) / 0.66);
}
[data-theme='light'] .recent-album {
  background: rgb(var(--surface-rgb) / 0.6);
  box-shadow: var(--fx-card-shadow);
}
.cta-panel {
  position: relative;
  isolation: isolate;
  overflow: hidden;
  padding: clamp(48px, 6vw, 76px) clamp(24px, 5vw, 64px) clamp(32px, 4vw, 48px);
  border: 1px solid rgb(var(--paper-rgb) / 0.13);
  background:
    radial-gradient(circle at 84% 16%, rgb(var(--fx-amber-rgb) / 0.12), transparent 42%),
    radial-gradient(circle at 8% 92%, rgb(var(--fx-teal-rgb) / 0.08), transparent 46%),
    rgb(var(--surface-2-rgb));
}
.cta-desc {
  max-width: 34em;
  margin: 24px 0 0;
  font-size: 15px;
  line-height: 1.8;
  color: rgb(var(--paper-rgb) / 0.56);
}
.cta-bottom {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 24px;
  flex-wrap: wrap;
  margin-top: 48px;
  padding-top: 32px;
  border-top: 1px solid rgb(var(--paper-rgb) / 0.1);
}
.cta-mail {
  display: inline-flex;
  align-items: center;
  gap: 10px;
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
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
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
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

/* ===== 日间模式：版面层次与卡片阴影 ===== */
[data-theme='light'] .featured-cover {
  border: 1px solid rgb(var(--paper-rgb) / 0.1);
  box-shadow: var(--fx-card-shadow);
  transition: box-shadow 0.35s;
}
[data-theme='light'] .featured-article:hover .featured-cover {
  box-shadow:
    var(--fx-card-shadow),
    10px 10px 0 rgb(var(--fx-acid-rgb) / 0.3);
}
[data-theme='light'] .side-article:hover {
  background: rgb(var(--fx-acid-rgb) / 0.07);
  box-shadow: inset 3px 0 0 rgb(var(--acid-rgb) / 0.55);
}
[data-theme='light'] .lab-band {
  background:
    radial-gradient(circle at 85% 8%, rgb(var(--fx-acid-rgb) / 0.17), transparent 44%),
    radial-gradient(circle at 8% 88%, rgb(var(--fx-teal-rgb) / 0.1), transparent 48%),
    rgb(var(--surface-3-rgb));
}
[data-theme='light'] .lab-band::before {
  content: '';
  position: absolute;
  inset: 0;
  pointer-events: none;
  background-image:
    linear-gradient(rgb(var(--paper-rgb) / 0.045) 1px, transparent 1px),
    linear-gradient(90deg, rgb(var(--paper-rgb) / 0.045) 1px, transparent 1px);
  background-size: 72px 72px;
  mask-image: linear-gradient(to bottom, transparent, black 18%, black 82%, transparent);
  -webkit-mask-image: linear-gradient(to bottom, transparent, black 18%, black 82%, transparent);
}
[data-theme='light'] .cta-panel {
  border-color: rgb(var(--paper-rgb) / 0.12);
  background:
    radial-gradient(circle at 84% 16%, rgb(var(--fx-amber-rgb) / 0.2), transparent 42%),
    radial-gradient(circle at 8% 92%, rgb(var(--fx-teal-rgb) / 0.1), transparent 46%),
    rgb(var(--surface-rgb));
  box-shadow: var(--fx-card-shadow);
}
[data-theme='light'] .cta-desc {
  color: rgb(var(--paper-rgb) / 0.62);
}
[data-theme='light'] .skeleton-grid .skeleton {
  background: linear-gradient(
    90deg,
    rgb(var(--paper-rgb) / 0.05),
    rgb(var(--paper-rgb) / 0.1),
    rgb(var(--paper-rgb) / 0.05)
  );
  background-size: 200% 100%;
}
.skeleton-grid {
  display: grid;
  grid-template-columns: 1.5fr 0.85fr;
  gap: 56px;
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
    gap: 40px;
  }
  .hero-visual {
    width: 100%;
    max-width: 720px;
    margin: 0 auto;
  }
  .hero-stage {
    height: min(560px, 64vw);
    min-height: 460px;
  }
  .works-grid {
    grid-template-columns: minmax(0, 1fr);
  }
  .works-side {
    display: grid;
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
  .lab-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
  .recent-album-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
  .journal-grid {
    grid-template-columns: 1fr;
  }
  .journal-side {
    margin-top: 8px;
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
  .hero-desc {
    margin-top: 28px;
    font-size: 15px;
  }
  .hero-focus {
    margin-top: 16px;
  }
  .hero-actions {
    margin-top: 28px;
  }
  .hero-btn {
    flex: 1;
    min-width: 0;
    padding: 0 16px;
  }
  .hero-stats {
    margin-top: 36px;
  }
  .hero-stats div {
    padding-right: 24px;
  }
  .hero-stats div + div {
    padding-left: 24px;
  }
  .hero-stats strong {
    font-size: 30px;
  }
  .hero-visual {
    margin-top: 4px;
  }
  .hero-stage {
    height: 480px;
    min-height: 480px;
  }
  .hero-banner {
    min-height: 58px;
    padding: 7px 10px 7px 7px;
  }
  .hero-banner-thumb {
    width: 64px;
    height: 40px;
  }
  .hero-banner-indexes {
    display: none;
  }
  .hero-banner-copy strong {
    font-size: 13px;
  }
  .hero-bottom {
    display: none;
  }
  .works-side,
  .lab-grid {
    grid-template-columns: 1fr;
  }
  .recent-tab {
    padding: 8px 13px;
    font-size: 11px;
  }
  .recent-series {
    grid-template-columns: 64px minmax(0, 1fr);
    gap: 14px;
  }
  .recent-series-cover {
    width: 64px;
  }
  .recent-series .recent-arrow {
    display: none;
  }
  .section {
    margin-top: 72px;
  }
  .lab-band {
    margin-top: 72px;
    padding-bottom: 56px;
  }
  .cta-bottom {
    margin-top: 36px;
    padding-top: 24px;
  }
}
@media (max-width: 520px) {
  .hero-stage {
    height: 460px;
    min-height: 460px;
  }
  .hero-banner-thumb {
    width: 54px;
    height: 38px;
  }
}
@media (prefers-reduced-motion: reduce) {
  .hero-eyebrow,
  .hero-title,
  .hero-desc,
  .hero-focus,
  .hero-actions,
  .hero-stats,
  .hero-visual {
    animation: none;
  }
  .hero-banner,
  .hero-banner-thumb img,
  .hero-banner-arrow {
    transition: none;
  }
}

/* ==========================================================================
   Murmur 式视频首屏（新版）
   ========================================================================== */
.mh-hero {
  position: relative;
  display: flex;
  min-height: 100svh;
  margin-top: calc(-1 * var(--film-top, 76px));
  flex-direction: column;
  justify-content: center;
  overflow: hidden;
  isolation: isolate;
  background: #090b09;
  color: #f5f1e8;
}
.mh-media {
  position: absolute;
  inset: 0;
  z-index: -3;
  width: 100%;
  height: 100%;
  object-fit: cover;
  object-position: center 55%;
  filter: brightness(0.82) saturate(1.0) contrast(1.04);
}
.mh-shade {
  position: absolute;
  inset: 0;
  z-index: -2;
  background:
    radial-gradient(ellipse 65% 70% at 70% 35%, transparent 0%, rgb(6 8 6 / 0.22) 55%, rgb(6 8 6 / 0.72) 100%),
    linear-gradient(to top, rgb(5 7 5 / 0.72) 0%, rgb(5 7 5 / 0.16) 40%, rgb(5 7 5 / 0.05) 70%, rgb(5 7 5 / 0.3) 100%),
    linear-gradient(90deg, rgb(5 7 5 / 0.82) 0%, rgb(5 7 5 / 0.55) 28%, rgb(5 7 5 / 0.12) 56%, transparent 72%);
}
.mh-grain {
  position: absolute;
  inset: 0;
  z-index: 4;
  pointer-events: none;
  opacity: 0.09;
  background-image: url("data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' width='180' height='180'%3E%3Cfilter id='n'%3E%3CfeTurbulence type='fractalNoise' baseFrequency='.86' numOctaves='3' stitchTiles='stitch'/%3E%3C/filter%3E%3Crect width='100%25' height='100%25' filter='url(%23n)' opacity='.8'/%3E%3C/svg%3E");
}
.mh-inner {
  position: relative;
  z-index: 3;
  width: 100%;
  padding-top: calc(var(--film-top, 76px) + clamp(48px, 8vh, 96px));
  padding-bottom: clamp(96px, 16vh, 172px);
}
.mh-kicker {
  display: flex;
  align-items: center;
  gap: 12px;
  margin: 0 0 24px;
  font-size: 10px;
  letter-spacing: 0.28em;
  color: rgb(245 241 232 / 0.68);
}
.mh-kicker::before {
  content: '';
  width: 34px;
  height: 1px;
  background: rgb(200 255 46 / 0.8);
}
.mh-title {
  margin: 0;
  font-family: 'Bodoni Moda', 'Noto Serif SC', 'Songti SC', 'STSong', serif;
  font-weight: 500;
  font-size: clamp(72px, 13.6vw, 208px);
  line-height: 0.84;
  letter-spacing: -0.055em;
  color: #f7f1e5;
  text-shadow: 0 6px 36px rgb(0 0 0 / 0.55);
  text-wrap: balance;
}
.mh-cn {
  margin: 22px 0 0;
  font-family: 'Noto Serif SC', 'Songti SC', 'STSong', serif;
  font-weight: 600;
  font-size: clamp(17px, 1.45vw, 24px);
  line-height: 1.6;
  letter-spacing: 0.1em;
  color: rgb(245 241 232 / 0.92);
  text-shadow: 0 1px 14px rgb(0 0 0 / 0.35);
}
.mh-sub {
  margin: 20px 0 0;
  max-width: 38em;
  font-size: 13px;
  line-height: 1.9;
  color: rgb(245 241 232 / 0.74);
  text-shadow: 0 1px 12px rgb(0 0 0 / 0.3);
}
.mh-actions {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 14px 24px;
  margin-top: 32px;
}
.mh-btn {
  display: inline-flex;
  align-items: center;
  gap: 9px;
  height: 42px;
  padding: 0 17px;
  border: 1px solid rgb(245 241 232 / 0.38);
  border-radius: 999px;
  color: #f5f1e8;
  font-size: 12px;
  letter-spacing: 0.05em;
  text-decoration: none;
  transition: background-color 0.18s ease, color 0.18s ease, border-color 0.18s ease;
}
.mh-btn:hover { background: #c8ff2e; border-color: #c8ff2e; color: #0b0e0a; }
.mh-btn:focus-visible,
.mh-link:focus-visible,
.mh-chapters a:focus-visible { outline: 2px solid #c8ff2e; outline-offset: 3px; }
.mh-link {
  padding-bottom: 3px;
  border-bottom: 1px solid rgb(245 241 232 / 0.4);
  color: #f5f1e8;
  font-size: 12px;
  letter-spacing: 0.06em;
  text-decoration: none;
}
.mh-link:hover { border-color: #c8ff2e; color: #c8ff2e; }
.mh-vol { margin-left: 4px; font-size: 10px; letter-spacing: 0.18em; color: rgb(245 241 232 / 0.46); }
.mh-bottom {
  position: absolute;
  right: 0;
  bottom: 28px;
  left: 0;
  z-index: 3;
  display: flex;
  align-items: center;
  justify-content: space-between;
  pointer-events: none;
}
.mh-chapters { display: flex; align-items: center; pointer-events: auto; }
.mh-chapters a {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 0 20px;
  border-left: 1px solid rgb(245 241 232 / 0.2);
  color: rgb(245 241 232 / 0.6);
  font-size: 10px;
  letter-spacing: 0.14em;
  text-decoration: none;
  transition: color 0.16s ease;
}
.mh-chapters a:first-child { padding-left: 0; border-left: 0; }
.mh-chapters a:hover { color: #c8ff2e; }
.mh-chapters i { width: 3px; height: 3px; border-radius: 50%; background: #c8ff2e; }
.mh-chapters b { font-weight: 400; color: rgb(245 241 232 / 0.3); }
.mh-hint { display: inline-flex; align-items: center; gap: 16px; font-size: 10px; letter-spacing: 0.16em; color: rgb(245 241 232 / 0.5); }
.mh-hint i { position: relative; display: block; width: 44px; height: 1px; overflow: hidden; background: rgb(245 241 232 / 0.3); }
.mh-hint i::after { content: ''; position: absolute; top: 0; left: 0; width: 14px; height: 1px; background: #c8ff2e; animation: mh-slide 2.4s ease-in-out infinite; }
@keyframes mh-slide { 0% { transform: translateX(-14px); } 50%, 100% { transform: translateX(44px); } }
.mh-field { margin-top: clamp(64px, 9vh, 104px); }
.mh-field-head { display: flex; align-items: flex-end; justify-content: space-between; gap: 24px; margin-bottom: 22px; }
.mh-field-title { margin: 8px 0 0; font-family: 'Noto Serif SC', 'Songti SC', serif; font-weight: 900; font-size: clamp(30px, 3.8vw, 58px); line-height: 1.08; letter-spacing: -0.03em; }
.mh-field-hint { margin: 0 0 4px; font-size: 11px; letter-spacing: 0.12em; color: rgb(var(--paper-rgb) / 0.54); white-space: nowrap; }
.mh-field-stage { position: relative; height: clamp(430px, 62vh, 640px); overflow: hidden; border: 1px solid rgb(var(--paper-rgb) / 0.14); background: rgb(var(--surface-2-rgb) / 0.4); }
@media (max-width: 900px) {
  .mh-hero { min-height: 100svh; margin-top: calc(-1 * var(--film-top, 76px)); }
  .mh-inner { padding-top: calc(var(--film-top, 76px) + 48px); padding-bottom: 110px; }
  .mh-title { font-size: clamp(58px, 17vw, 128px); }
  .mh-cn { font-size: 16px; letter-spacing: 0.06em; }
  .mh-sub { max-width: 30em; font-size: 12px; }
  .mh-actions { margin-top: 26px; }
  .mh-bottom { display: none; }
  .mh-field-head { flex-direction: column; align-items: flex-start; gap: 8px; }
  .mh-field-hint { white-space: normal; }
  .mh-field-stage { height: 480px; }
}
@media (prefers-reduced-motion: reduce) {

  .mh-media { transform: none; }
}
</style>
