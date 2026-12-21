<template>
  <div ref="rootRef" class="film">
    <!-- ================= Scene 1 · 第一幕 · 开场 ================= -->
    <section ref="heroRef" class="scene scene-hero">
      <span class="crop crop--tl" aria-hidden="true" />
      <span class="crop crop--tr" aria-hidden="true" />
      <span class="crop crop--bl" aria-hidden="true" />
      <span class="crop crop--br" aria-hidden="true" />

      <div class="film-container hero-grid">
        <div class="hero-copy">
          <p class="act-label" data-hero="act">第一幕 · 开场</p>
          <p class="hero-eyebrow" data-hero="eyebrow">{{ home.eyebrow }}</p>
          <h1 class="hero-title">
            <span class="hero-line hero-line--solid" data-hero="line" data-hero-line="solid">{{ home.title }}</span>
            <span class="hero-line hero-line--outline" data-hero="line" data-hero-line="outline">
              {{ home.titleAccent }}<i class="hero-stop" aria-hidden="true" />
            </span>
          </h1>
          <p class="hero-desc" data-hero="desc">{{ home.description }}</p>
          <div class="hero-actions" data-hero="actions">
            <RouterLink v-if="!isExternalHomeLink(home.primaryLink)" :to="home.primaryLink" class="btn btn--primary">
              {{ home.primaryLabel }}
              <ArrowUpRight :size="16" />
            </RouterLink>
            <a
              v-else
              :href="home.primaryLink"
              class="btn btn--primary"
              :target="opensNewTab(home.primaryLink) ? '_blank' : undefined"
              :rel="opensNewTab(home.primaryLink) ? 'noopener noreferrer' : undefined"
            >
              {{ home.primaryLabel }}
              <ArrowUpRight :size="16" />
            </a>
            <RouterLink v-if="!isExternalHomeLink(home.secondaryLink)" :to="home.secondaryLink" class="btn btn--ghost">
              {{ home.secondaryLabel }}
            </RouterLink>
            <a
              v-else
              :href="home.secondaryLink"
              class="btn btn--ghost"
              :target="opensNewTab(home.secondaryLink) ? '_blank' : undefined"
              :rel="opensNewTab(home.secondaryLink) ? 'noopener noreferrer' : undefined"
            >
              {{ home.secondaryLabel }}
            </a>
          </div>
        </div>

        <div class="hero-poster" data-hero="poster">
          <button
            v-if="banners.length"
            type="button"
            class="poster-card"
            :aria-label="`查看本期展映：${banners[activeBanner].title}`"
            @mouseenter="pauseCarousel"
            @mouseleave="resumeCarousel"
            @click="openBanner(banners[activeBanner])"
          >
            <img :src="banners[activeBanner].imageUrl" :alt="banners[activeBanner].title" fetchpriority="high" />
            <span class="poster-shade" aria-hidden="true" />
            <span class="poster-top">
              <span>{{ site.siteName }} / {{ currentYear }}</span>
              <span>本期展映</span>
            </span>
            <span class="poster-copy">
              <span class="poster-big">{{ banners[activeBanner].title }}</span>
              <span class="poster-sub">点击进入 · 本站正在发生的事</span>
            </span>
            <span class="poster-foot">
              <span class="poster-tag">NOW SHOWING</span>
              <span>{{ String(activeBanner + 1).padStart(2, '0') }} / {{ String(banners.length).padStart(2, '0') }}</span>
            </span>
            <span v-if="banners.length > 1" class="poster-dots" aria-hidden="true">
              <i v-for="(banner, index) in banners" :key="banner.id" :class="{ active: index === activeBanner }" />
            </span>
          </button>
          <div v-else class="poster-card poster-card--type">
            <span class="poster-top">
              <span>{{ site.siteName }} / {{ currentYear }}</span>
              <span>本期展映</span>
            </span>
            <span class="poster-copy">
              <span class="poster-big">没有画框<br />的房间</span>
              <span class="poster-sub">一篇关于代码、设计与实验的长期记录。</span>
            </span>
            <span class="poster-foot">
              <span class="poster-tag">NOW SHOWING</span>
              <span>VOL. 01</span>
            </span>
          </div>
        </div>
      </div>

      <div class="film-container hero-foot" data-hero="foot">
        <span>第一幕 · {{ home.title }}{{ home.titleAccent }}</span>
        <span class="hero-live"><i aria-hidden="true" /> 正在放映</span>
        <span>{{ site.siteName }} · {{ site.siteSubtitle || 'PERSONAL DIGITAL LAB' }}</span>
      </div>
    </section>

    <!-- ================= Scene 2 · 第二幕 · 四扇门 ================= -->
    <section ref="doorsRef" class="scene scene-doors">
      <div class="film-container">
        <header class="scene-head doors-head">
          <p class="act-label">第二幕 · 四扇门</p>
          <h2 class="scene-title">没有栏目，只有四扇门。</h2>
          <p class="scene-sub">文章、作品、实验室、笔记。想从哪儿进，就从哪儿进。</p>
        </header>

        <div class="doors-list">
          <RouterLink
            v-for="door in doors"
            :key="door.key"
            :to="door.to"
            class="door-row"
            :class="`door-row--${door.key}`"
          >
            <span class="door-name">{{ door.name }}</span>
            <span class="door-body">
              <span class="door-en">{{ door.en }}</span>
              <span class="door-desc">{{ door.desc }}</span>
            </span>
            <span class="door-latest">{{ door.latest }}</span>
            <span class="door-meta">{{ door.meta }}</span>
            <ArrowUpRight :size="20" class="door-arrow" aria-hidden="true" />
          </RouterLink>
        </div>
      </div>
    </section>

    <!-- ================= Scene 3 · 第三幕 · 内容引力场 (PEAK) ================= -->
    <section ref="fieldRef" class="scene-field" data-scene-travel>
      <div class="field-sticky">
        <div class="field-head">
          <div class="field-head-main">
            <p class="act-label">第三幕 · 引力场</p>
            <h2 class="scene-title">{{ loading ? '把整个站点，放进一张图。' : '所有东西，被放进同一张图。' }}</h2>
          </div>
          <div class="field-head-side">
            <p class="scene-sub">每个物件都是真实内容。{{ home.sceneHint }}</p>
            <div class="field-legend" aria-label="内容类型图例">
              <span><i class="legend-dot legend-dot--article" aria-hidden="true" />文章</span>
              <span><i class="legend-dot legend-dot--work" aria-hidden="true" />作品</span>
              <span><i class="legend-dot legend-dot--lab" aria-hidden="true" />实验</span>
            </div>
          </div>
        </div>

        <div class="field-frame" data-field-frame>
          <div class="field-frame-body">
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
        </div>
      </div>
    </section>

    <!-- ================= Scene 4 · 第四幕 · 写下的，做过的 ================= -->
    <section ref="proofRef" class="scene-paper">
      <div class="paper-sheet">
        <div class="film-container proof-top">
          <div class="proof-cover-col">
            <template v-if="loading">
              <div class="proof-cover proof-cover--skeleton" />
            </template>
            <RouterLink
              v-else-if="articles.length"
              :to="`/journal/${articles[0].slug}`"
              class="proof-cover"
              :aria-label="`阅读文章：${articles[0].title}`"
            >
              <img
                v-if="articles[0].cover"
                :src="articles[0].cover"
                :alt="articles[0].title"
                loading="lazy"
              />
              <span v-else class="proof-cover-fallback">
                <i aria-hidden="true">{{ (articles[0].categoryName || 'J').slice(0, 1) }}</i>
                <b>{{ articles[0].title }}</b>
              </span>
              <span class="proof-cover-cap">FEATURED STORY</span>
            </RouterLink>
            <div v-else class="proof-cover proof-cover--empty">
              <span>还没有发布文章，去后台写第一篇吧。</span>
            </div>
          </div>

          <div class="proof-head">
            <p class="act-label">第四幕 · 写与做</p>
            <h2 class="scene-title">写下来的，做出来的。</h2>
            <p class="scene-sub">{{ home.journalDescription }}</p>

            <div v-if="articles.length && !loading" class="proof-feature-copy">
              <div class="proof-meta">
                <span>{{ articles[0].categoryName || 'JOURNAL' }}</span>
                <span>{{ formatDate(articles[0].publishTime || articles[0].createTime) }}</span>
                <span v-if="articles[0].location" class="meta-location">
                  <MapPin :size="11" /> {{ articles[0].location }}
                </span>
              </div>
              <RouterLink :to="`/journal/${articles[0].slug}`" class="proof-feature-title">
                {{ articles[0].title }}
              </RouterLink>
              <p class="proof-feature-summary">{{ articles[0].summary }}</p>
              <RouterLink :to="`/journal/${articles[0].slug}`" class="paper-link">
                阅读文章 <ArrowUpRight :size="15" />
              </RouterLink>
            </div>
          </div>
        </div>

        <div v-if="articles.length > 1 && !loading" class="film-container proof-side">
          <RouterLink
            v-for="article in articles.slice(1, 4)"
            :key="article.id"
            :to="`/journal/${article.slug}`"
            class="side-article"
          >
            <div class="side-meta">
              <span>{{ article.categoryName || 'JOURNAL' }}</span>
              <span>{{ formatDate(article.publishTime || article.createTime) }}</span>
            </div>
            <h3>{{ article.title }}</h3>
            <p>{{ article.summary }}</p>
            <span class="paper-link">阅读 <ArrowUpRight :size="14" /></span>
          </RouterLink>
        </div>

        <div class="film-container proof-works">
          <div class="proof-works-head">
            <div>
              <p class="act-label">SELECTED WORKS</p>
              <h3 class="paper-subtitle">{{ home.worksTitle }}</h3>
              <p class="paper-note">{{ home.worksDescription }}</p>
            </div>
            <RouterLink to="/works" class="paper-link">全部作品 <ArrowUpRight :size="15" /></RouterLink>
          </div>

          <div v-if="projects.length" class="works-grid" :class="{ 'works-grid--single': projects.length < 2 }">
            <RouterLink :to="`/works/${projects[0].slug}`" class="work-feature">
              <div class="work-cover">
                <img v-if="projects[0].cover" :src="projects[0].cover" :alt="projects[0].title" loading="lazy" />
                <span v-else class="work-cover-fallback">{{ projects[0].title.slice(0, 1) }}</span>
              </div>
              <div class="work-copy">
                <span class="work-kind">WORK / FEATURED</span>
                <h4>{{ projects[0].title }}</h4>
                <p>{{ projects[0].summary }}</p>
                <div v-if="projects[0].techStack?.length" class="work-tags">
                  <span v-for="tech in projects[0].techStack.slice(0, 4)" :key="tech">{{ tech }}</span>
                </div>
              </div>
            </RouterLink>

            <div v-if="projects.length > 1" class="works-side">
              <RouterLink
                v-for="project in projects.slice(1)"
                :key="project.id"
                :to="`/works/${project.slug}`"
                class="work-small"
              >
                <span class="work-kind">WORK</span>
                <h4>{{ project.title }}</h4>
                <p>{{ project.summary }}</p>
                <div v-if="project.techStack?.length" class="work-tags">
                  <span v-for="tech in project.techStack.slice(0, 3)" :key="tech">{{ tech }}</span>
                </div>
                <ArrowUpRight :size="16" class="work-arrow" aria-hidden="true" />
              </RouterLink>
            </div>
          </div>
          <p v-else class="paper-empty">{{ loading ? '正在整理作品…' : '作品正在整理中。' }}</p>

          <div class="labs-block">
            <div class="labs-head">
              <div>
                <span class="work-kind">LAB / EXPERIMENTS</span>
                <h3 class="paper-subtitle paper-subtitle--sm">{{ home.labsTitle }}</h3>
                <p class="paper-note">{{ home.labsDescription }}</p>
              </div>
              <RouterLink to="/lab" class="paper-link">进入实验室 <ArrowUpRight :size="15" /></RouterLink>
            </div>
            <div v-if="labs.length" class="labs-strip">
              <RouterLink v-for="lab in labs.slice(0, 3)" :key="lab.id" :to="`/lab/${lab.slug}`" class="lab-cell">
                <span class="lab-kind">{{ lab.category || 'EXPERIMENT' }}</span>
                <h4>{{ lab.title }}</h4>
                <p>{{ lab.summary }}</p>
                <span class="paper-link">打开实验 <ArrowUpRight :size="14" /></span>
              </RouterLink>
            </div>
            <p v-else class="paper-empty">{{ loading ? '实验室正在亮灯…' : '实验室暂时安静。' }}</p>
          </div>
        </div>
      </div>
    </section>

    <!-- ================= Scene 5 · 间幕 · 角落里还在发生 ================= -->
    <section class="scene-recent">
      <div class="recent-sheet">
        <div class="film-container">
          <header class="scene-head recent-head">
            <p class="act-label">间幕 · 日常</p>
            <h2 class="scene-title">角落里还在发生。</h2>
            <p class="scene-sub">相册、留言、专栏，都是站点的日常。</p>
          </header>

          <div class="recent-tabs" role="tablist" aria-label="最近发生">
            <button
              v-for="tab in recentTabs"
              :key="tab.key"
              type="button"
              role="tab"
              class="recent-tab"
              :class="{ 'is-active': activeTab === tab.key }"
              :aria-selected="activeTab === tab.key"
              @click="activeTab = tab.key"
            >
              {{ tab.label }}
            </button>
          </div>

          <Transition name="recent-fade" mode="out-in">
            <div :key="activeTab" class="recent-panel">
              <template v-if="loading">
                <div class="recent-skeleton">
                  <i v-for="n in 4" :key="n" />
                </div>
              </template>

              <template v-else-if="activeTab === 'articles'">
                <div v-if="articles.length" class="recent-article-list">
                  <RouterLink
                    v-for="article in articles.slice(0, 4)"
                    :key="article.id"
                    :to="`/journal/${article.slug}`"
                    class="recent-article"
                  >
                    <span class="recent-date">{{ formatDate(article.publishTime || article.createTime) }}</span>
                    <span class="recent-cat">{{ article.categoryName || 'JOURNAL' }}</span>
                    <strong>{{ article.title }}</strong>
                    <ArrowUpRight :size="16" class="recent-arrow" aria-hidden="true" />
                  </RouterLink>
                </div>
                <p v-else class="recent-empty">这里还很安静。</p>
              </template>

              <template v-else-if="activeTab === 'albums'">
                <div v-if="albums.length" class="recent-album-grid">
                  <RouterLink v-for="album in albums" :key="album.id" :to="`/gallery/${album.slug}`" class="recent-album">
                    <div class="recent-album-cover">
                      <img v-if="album.cover" :src="album.cover" :alt="album.title" loading="lazy" />
                      <span v-else>{{ (album.title || 'A').slice(0, 1).toUpperCase() }}</span>
                      <em>{{ album.photoCount }} 张</em>
                    </div>
                    <strong>{{ album.title }}</strong>
                  </RouterLink>
                </div>
                <p v-else class="recent-empty">这里还很安静。</p>
              </template>

              <template v-else-if="activeTab === 'messages'">
                <div v-if="guestbookMessages.length" class="recent-msg-list">
                  <RouterLink v-for="message in guestbookMessages" :key="message.id" to="/guestbook" class="recent-msg">
                    <div class="recent-msg-head">
                      <strong>{{ message.nickname || '匿名访客' }}</strong>
                      <span>{{ formatDate(message.createTime) }}</span>
                    </div>
                    <p>{{ message.content }}</p>
                  </RouterLink>
                </div>
                <p v-else class="recent-empty">这里还很安静。</p>
              </template>

              <template v-else>
                <div v-if="seriesUpdates.length" class="recent-series-list">
                  <RouterLink
                    v-for="series in seriesUpdates"
                    :key="series.id"
                    :to="`/series/${series.slug}`"
                    class="recent-series"
                  >
                    <div class="recent-series-cover">
                      <img v-if="series.cover" :src="series.cover" :alt="series.title" loading="lazy" />
                      <span v-else>{{ (series.title || 'S').slice(0, 1).toUpperCase() }}</span>
                    </div>
                    <div class="recent-series-body">
                      <strong>{{ series.title }}</strong>
                      <p>{{ series.description || '暂无简介' }}</p>
                    </div>
                    <span class="recent-series-count">{{ series.articleCount }} 篇</span>
                    <ArrowUpRight :size="16" class="recent-arrow" aria-hidden="true" />
                  </RouterLink>
                </div>
                <p v-else class="recent-empty">这里还很安静。</p>
              </template>
            </div>
          </Transition>
        </div>
      </div>
    </section>

    <!-- ================= Scene 6 · 终幕 · 门一直开着 ================= -->
    <section ref="doorRef" class="scene-door">
      <div class="door-inner">
        <p class="act-label door-act">终幕 · 门一直开着</p>
        <h2 class="door-title">
          <span class="door-line door-line--a" data-door-line>{{ home.ctaTitle }}</span>
          <span class="door-line door-line--b" data-door-line>{{ home.ctaAccent }}</span>
        </h2>
        <p class="door-sub">{{ home.ctaDescription }}</p>
        <div class="door-actions">
          <a v-if="site.contactEmail" :href="`mailto:${site.contactEmail}`" class="door-mail">
            {{ site.contactEmail }}
            <ArrowUpRight :size="20" />
          </a>
          <RouterLink to="/about" class="door-link">了解更多关于我 →</RouterLink>
        </div>
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { computed, defineAsyncComponent, nextTick, onBeforeUnmount, onMounted, ref } from 'vue'
import { RouterLink, useRouter } from 'vue-router'
import { ArrowUpRight, MapPin } from 'lucide-vue-next'
import gsap from 'gsap'
import { ScrollTrigger } from 'gsap/ScrollTrigger'
import Lenis from 'lenis'
import 'lenis/dist/lenis.css'
import HomeSpatialFallback from './HomeSpatialFallback.vue'
import { getBanners, trackBannerClick, type BannerVO } from '@/api/site'
import {
  getFeaturedProjects,
  pageArticles,
  pageLabs,
  pageNotes,
  type ArticleVO,
  type LabVO,
  type NoteVO,
  type ProjectVO,
} from '@/api/content'
import { getAlbums, type AlbumVO } from '@/api/gallery'
import { getGuestbookMessages, type GuestbookVO } from '@/api/interaction'
import { getSeriesList, type SeriesVO } from '@/api/series'
import { useSiteStore } from '@/stores/site'
import { useThemeStore } from '@/stores/theme'
import { useSeo } from '@/composables/useSeo'
import { formatDate } from '@/lib/utils'
import { isExternalHomeLink, resolveHomeConfig, safeHomeLink } from './homeConfig'
import type { SpatialItem } from './homeScene'

gsap.registerPlugin(ScrollTrigger)

const SpatialScene = defineAsyncComponent(() => import('./HomeSpatialScene.vue'))

const site = useSiteStore()
const theme = useThemeStore()
const router = useRouter()
const rootRef = ref<HTMLElement | null>(null)
const heroRef = ref<HTMLElement | null>(null)
const doorsRef = ref<HTMLElement | null>(null)
const fieldRef = ref<HTMLElement | null>(null)
const proofRef = ref<HTMLElement | null>(null)
const doorRef = ref<HTMLElement | null>(null)

const home = computed(() => resolveHomeConfig(site.config.homepage))
const currentYear = new Date().getFullYear()

const loading = ref(true)
const banners = ref<BannerVO[]>([])
const articles = ref<ArticleVO[]>([])
const articleTotal = ref(0)
const projects = ref<ProjectVO[]>([])
const labs = ref<LabVO[]>([])
const notes = ref<NoteVO[]>([])
const noteTotal = ref(0)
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
let unmounted = false
let prefersReducedMotion = false

let lenis: Lenis | null = null
let lenisTicker: ((time: number) => void) | null = null
let filmContext: gsap.Context | null = null

const doors = computed(() => [
  {
    key: 'articles',
    name: '文章',
    en: 'JOURNAL',
    to: '/journal',
    desc: '写下来的想法，才开始有形状。',
    latest: articles.value[0]?.title || '查看全部文章',
    meta: articleTotal.value ? `${articleTotal.value} 篇` : '持续更新',
  },
  {
    key: 'works',
    name: '作品',
    en: 'WORKS',
    to: '/works',
    desc: '从想法到上线，会被长期维护的东西。',
    latest: projects.value[0]?.title || '查看作品集',
    meta: projects.value.length ? `${projects.value.length} 件精选` : '作品集',
  },
  {
    key: 'lab',
    name: '实验室',
    en: 'LAB',
    to: '/lab',
    desc: '在浏览器里跑起来的实验，欢迎上手。',
    latest: labs.value[0]?.title || '进入实验场',
    meta: labs.value.length ? `${labs.value.length} 项实验` : '实验场',
  },
  {
    key: 'notes',
    name: '笔记',
    en: 'NOTES',
    to: '/notes',
    desc: '刚弄明白的事，趁热记下。',
    latest: notes.value[0]?.title || '翻翻笔记',
    meta: noteTotal.value ? `${noteTotal.value} 条` : '短笔记',
  },
])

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
  if (banners.value.length <= 1 || prefersReducedMotion) return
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

function setupLenis() {
  if (lenis || prefersReducedMotion) return
  lenis = new Lenis({ lerp: 0.1, smoothWheel: true })
  lenis.on('scroll', ScrollTrigger.update)
  lenisTicker = (time: number) => lenis?.raf(time * 1000)
  gsap.ticker.add(lenisTicker)
  gsap.ticker.lagSmoothing(0)
}

function teardownLenis() {
  if (lenisTicker) gsap.ticker.remove(lenisTicker)
  lenisTicker = null
  lenis?.destroy()
  lenis = null
}

function setupFilm() {
  if (!rootRef.value || prefersReducedMotion) return
  filmContext?.revert()
  filmContext = gsap.context(() => {
    // — 第一幕：标题卡入场 —
    const heroIntro = gsap.timeline({ defaults: { ease: 'power3.out' } })
    heroIntro
      .from('[data-hero="act"]', { y: 18, opacity: 0, duration: 0.7 })
      .from('[data-hero="eyebrow"]', { y: 18, opacity: 0, duration: 0.7 }, '-=0.45')
      .from('[data-hero="line"]', { yPercent: 26, duration: 1.05, stagger: 0.12 }, '-=0.35')
      .from('[data-hero="desc"]', { y: 22, opacity: 0, duration: 0.8 }, '-=0.55')
      .from('[data-hero="actions"]', { y: 18, opacity: 0, duration: 0.8 }, '-=0.55')
      .from('[data-hero="poster"]', { y: 34, rotate: 0, duration: 1.1 }, '-=0.9')
      .from('[data-hero="foot"]', { opacity: 0, duration: 0.7 }, '-=0.5')

    // — 第一幕：随滚动错开 —
    gsap.timeline({
      scrollTrigger: { trigger: heroRef.value, start: 'top top', end: 'bottom top', scrub: 0.6 },
    })
      .to('[data-hero-line="solid"]', { xPercent: -5, yPercent: -6, ease: 'none' }, 0)
      .to('[data-hero-line="outline"]', { xPercent: 8, yPercent: 6, ease: 'none' }, 0)
      .to('[data-hero="desc"], [data-hero="actions"]', { y: -26, opacity: 0.3, ease: 'none' }, 0)
      .to('[data-hero="poster"]', { yPercent: -12, rotate: 5, ease: 'none' }, 0)

    // — 第二幕：四扇门 —
    gsap.from('.doors-head > *', {
      y: 30,
      opacity: 0,
      duration: 0.9,
      stagger: 0.08,
      ease: 'power3.out',
      scrollTrigger: { trigger: '.doors-head', start: 'top 82%' },
    })
    ScrollTrigger.batch('.door-row', {
      start: 'top 86%',
      onEnter: (batch) =>
        gsap.fromTo(
          batch,
          { y: 42, opacity: 0 },
          { y: 0, opacity: 1, duration: 0.85, stagger: 0.08, ease: 'power3.out', overwrite: true },
        ),
    })

    // — 第三幕：3D 引力场，pinned 舞台从画框展开到全屏 —
    gsap.fromTo(
      '[data-field-frame]',
      { scale: 0.87 },
      {
        scale: 1,
        ease: 'none',
        scrollTrigger: {
          trigger: fieldRef.value,
          start: 'top top',
          end: 'bottom bottom',
          scrub: 0.5,
        },
      },
    )

    // — 第四幕：纸面编辑 —
    gsap.from('.proof-head > *', {
      y: 28,
      opacity: 0,
      duration: 0.85,
      stagger: 0.07,
      ease: 'power3.out',
      scrollTrigger: { trigger: '.proof-head', start: 'top 84%' },
    })
    gsap.from('.proof-cover', {
      y: 46,
      opacity: 0,
      duration: 1,
      ease: 'power3.out',
      scrollTrigger: { trigger: '.proof-cover', start: 'top 88%' },
    })
    gsap.from('.side-article', {
      y: 32,
      opacity: 0,
      duration: 0.8,
      stagger: 0.07,
      ease: 'power3.out',
      scrollTrigger: { trigger: '.proof-side', start: 'top 86%' },
    })
    gsap.utils.toArray<HTMLElement>('.work-feature, .work-small, .lab-cell').forEach((element) => {
      gsap.from(element, {
        y: 34,
        opacity: 0,
        duration: 0.8,
        ease: 'power3.out',
        scrollTrigger: { trigger: element, start: 'top 88%' },
      })
    })

    // — 终幕：门 —
    gsap.fromTo(
      '.door-line--a',
      { xPercent: -5, opacity: 0.45 },
      {
        xPercent: 0,
        opacity: 1,
        ease: 'none',
        scrollTrigger: { trigger: doorRef.value, start: 'top 92%', end: 'top 35%', scrub: 0.5 },
      },
    )
    gsap.fromTo(
      '.door-line--b',
      { xPercent: 6, opacity: 0.45 },
      {
        xPercent: 0,
        opacity: 1,
        ease: 'none',
        scrollTrigger: { trigger: doorRef.value, start: 'top 92%', end: 'top 35%', scrub: 0.5 },
      },
    )
  }, rootRef.value)

  ScrollTrigger.refresh()
}

onMounted(async () => {
  reducedMotionQuery = window.matchMedia('(prefers-reduced-motion: reduce)')
  prefersReducedMotion = reducedMotionQuery.matches
  reducedMotionQuery.addEventListener('change', evaluateSceneCapability)
  window.addEventListener('resize', scheduleSceneCapabilityCheck, { passive: true })
  evaluateSceneCapability()

  setupLenis()

  const [bannerData, articleData, projectData, labData, noteData, albumData, messageData, seriesData] =
    await Promise.all([
      getBanners('home').catch(() => [] as BannerVO[]),
      pageArticles({ page: 1, pageSize: 4 }).catch(() => null),
      getFeaturedProjects().catch(() => [] as ProjectVO[]),
      pageLabs({ page: 1, pageSize: 3 }).catch(() => null),
      pageNotes({ page: 1, pageSize: 1 }).catch(() => null),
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
  notes.value = noteData?.records ?? []
  noteTotal.value = noteData?.total ?? 0
  albums.value = [...albumData].sort(byCreateTimeDesc).slice(0, 4)
  guestbookMessages.value = messageData?.records ?? []
  seriesUpdates.value = [...seriesData].sort(byCreateTimeDesc).slice(0, 4)
  loading.value = false
  startCarousel()

  await nextTick()
  setupFilm()
  document.fonts?.ready.then(() => ScrollTrigger.refresh()).catch(() => undefined)
})

onBeforeUnmount(() => {
  unmounted = true
  if (bannerTimer) clearInterval(bannerTimer)
  if (capabilityTimer) clearTimeout(capabilityTimer)
  reducedMotionQuery?.removeEventListener('change', evaluateSceneCapability)
  window.removeEventListener('resize', scheduleSceneCapabilityCheck)
  filmContext?.revert()
  filmContext = null
  teardownLenis()
})
</script>

<style scoped>
/* ==========================================================================
   NOFRAME 首页 · 六幕短片
   ========================================================================== */
.film {
  position: relative;
  overflow-x: clip;
  background: rgb(var(--ink-rgb));
  color: rgb(var(--paper-rgb));
  font-family: 'IBM Plex Sans', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
}
.film a:focus-visible,
.film button:focus-visible {
  outline: 2px solid rgb(var(--acid-rgb));
  outline-offset: 3px;
}
.scene-paper a:focus-visible,
.scene-recent a:focus-visible,
.scene-recent button:focus-visible {
  outline-color: var(--paper-acid);
}
.scene-door a:focus-visible { outline-color: #0b0e0a; }
.film-container {
  width: 100%;
  max-width: 1280px;
  margin: 0 auto;
  padding-left: clamp(20px, 4.2vw, 56px);
  padding-right: clamp(20px, 4.2vw, 56px);
}
.act-label {
  display: inline-flex;
  align-items: center;
  gap: 10px;
  margin: 0;
  font-size: 11px;
  font-weight: 500;
  letter-spacing: 0.2em;
  color: rgb(var(--acid-rgb));
}
.act-label::before {
  content: '';
  width: 28px;
  height: 1px;
  background: currentColor;
  flex: none;
}
.scene-title {
  margin: 14px 0 0;
  font-family: 'Noto Serif SC', 'Songti SC', 'STSong', serif;
  font-weight: 900;
  font-size: clamp(38px, 5.4vw, 84px);
  line-height: 1.06;
  letter-spacing: -0.03em;
  text-wrap: balance;
}
.scene-sub {
  margin: 18px 0 0;
  max-width: 48ch;
  font-size: 14px;
  line-height: 1.8;
  color: rgb(var(--paper-rgb) / 0.68);
}
.scene-head {
  max-width: 860px;
}

/* --------------------------------------------------------------------------
   Scene 1 · 第一幕
   -------------------------------------------------------------------------- */
.scene-hero {
  position: relative;
  isolation: isolate;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  min-height: calc(100vh - 76px);
  padding: clamp(28px, 5vh, 54px) 0 20px;
  overflow: hidden;
}
.scene-hero::before {
  content: '';
  position: absolute;
  z-index: -1;
  top: -22%;
  right: -8%;
  width: min(64vw, 900px);
  aspect-ratio: 1;
  border-radius: 999px;
  background: radial-gradient(circle, rgb(var(--acid-rgb) / 0.16), transparent 62%);
  filter: blur(30px);
  pointer-events: none;
}
.crop {
  position: absolute;
  width: 18px;
  height: 18px;
  border: 0 solid rgb(var(--paper-rgb) / 0.32);
  pointer-events: none;
}
.crop--tl { top: 18px; left: 18px; border-top-width: 1px; border-left-width: 1px; }
.crop--tr { top: 18px; right: 18px; border-top-width: 1px; border-right-width: 1px; }
.crop--bl { bottom: 52px; left: 18px; border-bottom-width: 1px; border-left-width: 1px; }
.crop--br { bottom: 52px; right: 18px; border-bottom-width: 1px; border-right-width: 1px; }

.hero-grid {
  display: grid;
  grid-template-columns: minmax(0, 1.24fr) minmax(0, 0.62fr);
  align-items: center;
  gap: clamp(28px, 5vw, 72px);
  flex: 1;
}
.hero-eyebrow {
  margin: 26px 0 14px;
  font-size: 11px;
  letter-spacing: 0.24em;
  color: rgb(var(--paper-rgb) / 0.68);
}
.hero-title {
  margin: 0;
  font-family: 'Noto Serif SC', 'Songti SC', 'STSong', serif;
  font-weight: 900;
  font-size: clamp(84px, 13.6vw, 204px);
  line-height: 0.86;
  letter-spacing: -0.035em;
}
.hero-line { display: block; }
.hero-line--outline {
  position: relative;
  left: clamp(16px, 4vw, 64px);
  color: transparent;
  -webkit-text-stroke: clamp(1px, 0.1vw, 1.5px) rgb(var(--paper-rgb) / 0.86);
}
.hero-stop {
  display: inline-block;
  width: 0.16em;
  height: 0.16em;
  margin-left: 0.08em;
  background: rgb(var(--acid-rgb));
  -webkit-text-stroke: 0;
}
.hero-desc {
  margin: clamp(26px, 4vh, 38px) 0 0;
  max-width: 31em;
  font-size: clamp(14px, 1.15vw, 17px);
  line-height: 1.85;
  color: rgb(var(--paper-rgb) / 0.7);
}
.hero-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  margin-top: 30px;
}
.btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 9px;
  height: 48px;
  padding: 0 22px;
  border: 1px solid rgb(var(--paper-rgb) / 0.18);
  color: rgb(var(--paper-rgb));
  font-size: 13px;
  font-weight: 600;
  letter-spacing: 0.05em;
  text-decoration: none;
  transition: background-color 0.16s ease, color 0.16s ease, border-color 0.16s ease, transform 0.16s ease;
}
.btn:hover { transform: translateY(-2px); }
.btn:focus-visible { outline: 2px solid rgb(var(--acid-rgb)); outline-offset: 3px; }
.btn--primary {
  background: rgb(var(--acid-rgb));
  border-color: rgb(var(--acid-rgb));
  color: rgb(var(--ink-rgb));
}
.btn--primary:hover { color: rgb(var(--ink-rgb)); filter: brightness(1.04); }
.btn--ghost:hover { border-color: rgb(var(--paper-rgb) / 0.5); }

.hero-poster { display: flex; justify-content: center; }
.poster-card {
  position: relative;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  width: min(22vw, 250px);
  min-width: 200px;
  aspect-ratio: 3 / 4.1;
  padding: 20px 20px 18px;
  overflow: hidden;
  border: 1px solid rgb(var(--paper-rgb) / 0.24);
  background: #131b10;
  color: #f2efe9;
  text-align: left;
  transform: rotate(2.4deg);
  box-shadow: 22px 26px 0 rgb(0 0 0 / 0.26), 0 42px 70px -34px rgb(0 0 0 / 0.72);
  cursor: pointer;
  transition: transform 0.3s cubic-bezier(0.16, 1, 0.3, 1), box-shadow 0.3s ease;
}
.poster-card:hover {
  transform: rotate(0.8deg) translateY(-4px);
  box-shadow: 26px 30px 0 rgb(0 0 0 / 0.22), 0 50px 76px -36px rgb(0 0 0 / 0.8);
}
.poster-card:focus-visible { outline: 2px solid #c8ff2e; outline-offset: 4px; }
.poster-card > img {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  object-fit: cover;
  filter: grayscale(0.16) contrast(1.04);
  transition: transform 0.6s cubic-bezier(0.16, 1, 0.3, 1), filter 0.3s ease;
}
.poster-card:hover > img { transform: scale(1.04); filter: grayscale(0) contrast(1.04); }
.poster-shade {
  position: absolute;
  inset: 0;
  background:
    linear-gradient(to top, rgb(6 8 5 / 0.88) 0%, rgb(6 8 5 / 0.28) 48%, rgb(6 8 5 / 0.44) 100%),
    linear-gradient(to right, rgb(6 8 5 / 0.28), transparent 55%);
}
.poster-card--type {
  background:
    radial-gradient(circle at 74% 24%, rgb(200 255 46 / 0.34), transparent 36%),
    repeating-linear-gradient(0deg, transparent 0 22px, rgb(242 239 233 / 0.055) 22px 23px),
    linear-gradient(155deg, #1b2416 0%, #0e130c 46%, #24331a 100%);
  cursor: default;
}
.poster-card--type:hover { transform: rotate(2.4deg); }
.poster-top,
.poster-copy,
.poster-foot { position: relative; z-index: 1; }
.poster-top {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  font-size: 9px;
  letter-spacing: 0.16em;
  color: rgb(242 239 233 / 0.7);
}
.poster-big {
  display: block;
  font-family: 'Noto Serif SC', 'Songti SC', 'STSong', serif;
  font-weight: 900;
  font-size: clamp(30px, 3vw, 46px);
  line-height: 1.08;
  letter-spacing: -0.03em;
}
.poster-sub {
  display: block;
  margin-top: 12px;
  font-size: 11px;
  line-height: 1.75;
  color: rgb(242 239 233 / 0.62);
}
.poster-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  font-size: 9px;
  letter-spacing: 0.14em;
  color: rgb(242 239 233 / 0.55);
}
.poster-tag {
  display: inline-block;
  padding: 5px 9px;
  background: #c8ff2e;
  color: #0b0e0a;
  font-size: 10px;
  font-weight: 700;
  letter-spacing: 0.08em;
  transform: rotate(-2deg);
}
.poster-dots {
  position: absolute;
  z-index: 2;
  right: 18px;
  bottom: 50px;
  display: flex;
  gap: 5px;
}
.poster-dots i {
  width: 12px;
  height: 2px;
  background: rgb(242 239 233 / 0.3);
  transition: width 0.2s ease, background-color 0.2s ease;
}
.poster-dots i.active { width: 24px; background: #c8ff2e; }

.hero-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  padding-top: 18px;
  padding-bottom: 2px;
  border-top: 1px solid rgb(var(--paper-rgb) / 0.14);
  font-size: 10px;
  letter-spacing: 0.18em;
  color: rgb(var(--paper-rgb) / 0.64);
}
.hero-live {
  display: inline-flex;
  align-items: center;
  gap: 9px;
}
.hero-live i {
  width: 5px;
  height: 5px;
  border-radius: 999px;
  background: rgb(var(--acid-rgb));
}

/* --------------------------------------------------------------------------
   Scene 2 · 四扇门
   -------------------------------------------------------------------------- */
.scene-doors {
  position: relative;
  padding: clamp(76px, 12vh, 136px) 0 clamp(64px, 10vh, 110px);
}
.doors-head { margin-bottom: clamp(34px, 6vh, 64px); }
.doors-list { border-top: 1px solid rgb(var(--paper-rgb) / 0.16); }
.door-row {
  --door-rgb: var(--acid-rgb);
  position: relative;
  display: grid;
  grid-template-columns: max-content minmax(0, 0.44fr) minmax(0, 0.26fr) auto auto;
  align-items: center;
  gap: clamp(14px, 2.2vw, 30px);
  padding: clamp(18px, 2.6vh, 30px) clamp(8px, 1.2vw, 18px);
  border-bottom: 1px solid rgb(var(--paper-rgb) / 0.14);
  color: inherit;
  text-decoration: none;
  transition: background-color 0.18s ease, color 0.18s ease, padding-left 0.18s ease;
}
.door-row--works { --door-rgb: var(--ember-rgb); }
.door-row--lab { --door-rgb: var(--fx-teal-rgb); }
.door-row--notes { --door-rgb: var(--paper-rgb); }
.door-row:hover,
.door-row:focus-visible {
  background: rgb(var(--door-rgb));
  color: rgb(var(--ink-rgb));
  padding-left: clamp(16px, 2vw, 28px);
  outline: none;
}
.door-row:focus-visible { box-shadow: inset 0 0 0 2px rgb(var(--ink-rgb) / 0.5); }
.door-name {
  font-family: 'Noto Serif SC', 'Songti SC', 'STSong', serif;
  font-weight: 900;
  font-size: clamp(34px, 4.4vw, 66px);
  line-height: 1;
  letter-spacing: -0.03em;
  white-space: nowrap;
}
.door-body {
  display: flex;
  flex-direction: column;
  gap: 7px;
  min-width: 0;
}
.door-en {
  font-size: 10px;
  font-weight: 600;
  letter-spacing: 0.2em;
  color: rgb(var(--door-rgb));
  transition: color 0.18s ease;
}
.door-desc {
  font-size: 13px;
  line-height: 1.6;
  color: rgb(var(--paper-rgb) / 0.62);
  transition: color 0.18s ease;
}
.door-latest {
  overflow: hidden;
  font-size: 12px;
  line-height: 1.5;
  color: rgb(var(--paper-rgb) / 0.58);
  text-overflow: ellipsis;
  white-space: nowrap;
  transition: color 0.18s ease;
}
.door-meta {
  font-size: 12px;
  letter-spacing: 0.06em;
  color: rgb(var(--paper-rgb) / 0.62);
  white-space: nowrap;
  transition: color 0.18s ease;
}
.door-arrow {
  color: rgb(var(--paper-rgb) / 0.4);
  transition: color 0.18s ease, transform 0.18s ease;
}
.door-row:hover .door-en,
.door-row:hover .door-desc,
.door-row:hover .door-latest,
.door-row:hover .door-meta,
.door-row:hover .door-arrow,
.door-row:focus-visible .door-en,
.door-row:focus-visible .door-desc,
.door-row:focus-visible .door-latest,
.door-row:focus-visible .door-meta,
.door-row:focus-visible .door-arrow {
  color: rgb(var(--ink-rgb) / 0.78);
}
.door-row:hover .door-arrow { transform: translate(3px, -3px); }

/* --------------------------------------------------------------------------
   Scene 3 · 内容引力场（pinned 3D 舞台）
   -------------------------------------------------------------------------- */
.scene-field {
  position: relative;
  height: 320vh;
  background: rgb(var(--ink-rgb));
}
.field-sticky {
  position: sticky;
  top: 0;
  display: flex;
  flex-direction: column;
  height: 100vh;
  height: 100svh;
  padding-top: 76px;
  box-sizing: border-box;
  overflow: hidden;
}
.field-head {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 28px;
  padding: clamp(14px, 2.4vh, 24px) clamp(20px, 4.2vw, 56px) clamp(12px, 1.8vh, 18px);
}
.field-head-main .scene-title {
  margin-top: 8px;
  font-size: clamp(26px, 3.2vw, 50px);
}
.field-head-side {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 10px;
  max-width: 44ch;
  text-align: right;
}
.field-head-side .scene-sub { margin: 0; font-size: 12px; }
.field-legend {
  display: flex;
  flex-wrap: wrap;
  gap: 16px;
  font-size: 10px;
  letter-spacing: 0.14em;
  color: rgb(var(--paper-rgb) / 0.64);
}
.field-legend span { display: inline-flex; align-items: center; gap: 6px; }
.legend-dot { width: 6px; height: 6px; border-radius: 999px; display: inline-block; }
.legend-dot--article { background: rgb(var(--acid-rgb)); }
.legend-dot--work { background: rgb(var(--ember-rgb)); }
.legend-dot--lab { background: rgb(var(--fx-teal-rgb)); }

.field-frame {
  position: relative;
  flex: 1;
  min-height: 0;
  margin: 0 clamp(12px, 3.6vw, 48px) clamp(12px, 2.2vh, 24px);
  overflow: hidden;
  border: 1px solid rgb(var(--paper-rgb) / 0.18);
  background: rgb(var(--surface-2-rgb) / 0.42);
  transform-origin: 50% 50%;
  will-change: transform;
}
.field-frame-body { position: absolute; inset: 0; }

/* --------------------------------------------------------------------------
   Scene 4 & 5 · 亮纸校样
   -------------------------------------------------------------------------- */
.scene-paper {
  position: relative;
  z-index: 2;
  background: #f4f2ec;
  color: #12140f;
  --paper-line: rgb(18 20 15 / 0.14);
  --paper-muted: rgb(18 20 15 / 0.62);
  --paper-soft: rgb(18 20 15 / 0.44);
  --paper-acid: #5c7600;
  --paper-ember: #be3e16;
  --paper-teal: #0f7a6a;
}
.paper-sheet {
  padding-top: clamp(96px, 15vh, 150px);
  padding-bottom: clamp(56px, 8vh, 96px);
}
.scene-paper .act-label { color: var(--paper-acid); }
.scene-paper .scene-title { color: #12140f; }
.scene-paper .scene-sub { color: var(--paper-muted); }

.proof-top {
  display: grid;
  grid-template-columns: minmax(0, 1.36fr) minmax(0, 0.94fr);
  gap: clamp(28px, 4.4vw, 68px);
  align-items: start;
}
.proof-cover {
  position: relative;
  display: block;
  aspect-ratio: 16 / 10;
  margin-top: -30vh;
  overflow: hidden;
  background: #e5e1d6;
  box-shadow: 16px 20px 0 rgb(18 20 15 / 0.1);
  color: #12140f;
  text-decoration: none;
}
.proof-cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  filter: grayscale(0.18) contrast(1.03);
  transition: transform 0.7s cubic-bezier(0.16, 1, 0.3, 1), filter 0.35s ease;
}
.proof-cover:hover img { transform: scale(1.035); filter: grayscale(0) contrast(1.03); }
.proof-cover:focus-visible { outline: 2px solid var(--paper-acid); outline-offset: 4px; }
.proof-cover-cap {
  position: absolute;
  left: 14px;
  bottom: 14px;
  padding: 5px 9px;
  background: #c8ff2e;
  color: #0b0e0a;
  font-size: 9px;
  font-weight: 700;
  letter-spacing: 0.14em;
}
.proof-cover-fallback {
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  width: 100%;
  height: 100%;
  padding: 22px;
  background:
    radial-gradient(circle at 78% 22%, rgb(92 118 0 / 0.22), transparent 42%),
    #e7e3d8;
}
.proof-cover-fallback i {
  font-family: 'Noto Serif SC', 'Songti SC', serif;
  font-style: normal;
  font-size: clamp(80px, 11vw, 150px);
  font-weight: 900;
  line-height: 0.8;
  color: var(--paper-acid);
}
.proof-cover-fallback b {
  font-family: 'Noto Serif SC', 'Songti SC', serif;
  font-size: clamp(22px, 2.4vw, 34px);
  line-height: 1.2;
  letter-spacing: -0.02em;
}
.proof-cover--skeleton,
.proof-cover--empty {
  display: grid;
  place-items: center;
  box-shadow: none;
  border: 1px solid var(--paper-line);
  color: var(--paper-muted);
  font-size: 13px;
}
.proof-cover--skeleton {
  background: linear-gradient(90deg, rgb(18 20 15 / 0.04), rgb(18 20 15 / 0.09), rgb(18 20 15 / 0.04));
  background-size: 200% 100%;
  animation: paper-shimmer 1.6s linear infinite;
}
@keyframes paper-shimmer {
  to { background-position: -200% 0; }
}
.proof-head .scene-title { font-size: clamp(36px, 4.7vw, 72px); }
.proof-feature-copy {
  margin-top: 30px;
  padding-top: 22px;
  border-top: 1px solid var(--paper-line);
}
.proof-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 14px;
  font-size: 10px;
  letter-spacing: 0.14em;
  color: var(--paper-soft);
}
.proof-meta span:first-child { color: var(--paper-acid); }
.meta-location { display: inline-flex; align-items: center; gap: 4px; }
.proof-feature-title {
  display: block;
  margin-top: 12px;
  font-family: 'Noto Serif SC', 'Songti SC', serif;
  font-weight: 900;
  font-size: clamp(24px, 2.6vw, 36px);
  line-height: 1.22;
  letter-spacing: -0.02em;
  color: #12140f;
  text-decoration: none;
  transition: color 0.16s ease;
}
.proof-feature-title:hover { color: var(--paper-acid); }
.proof-feature-summary {
  margin: 12px 0 16px;
  font-size: 14px;
  line-height: 1.75;
  color: var(--paper-muted);
}
.paper-link {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-size: 12px;
  font-weight: 600;
  letter-spacing: 0.06em;
  color: #12140f;
  text-decoration: none;
  border-bottom: 1px solid rgb(18 20 15 / 0.34);
  padding-bottom: 2px;
  transition: color 0.16s ease, border-color 0.16s ease;
}
.paper-link:hover { color: var(--paper-acid); border-color: var(--paper-acid); }

.proof-side {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  margin-top: clamp(42px, 6vh, 70px);
  border-top: 1px solid var(--paper-line);
}
.side-article {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 8px;
  padding: 24px 26px 26px;
  color: #12140f;
  text-decoration: none;
  border-left: 1px solid var(--paper-line);
  transition: background-color 0.18s ease;
}
.side-article:first-child { padding-left: 0; border-left: 0; }
.side-article:hover { background: rgb(18 20 15 / 0.035); }
.side-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  font-size: 10px;
  letter-spacing: 0.12em;
  color: var(--paper-soft);
}
.side-meta span:first-child { color: var(--paper-acid); }
.side-article h3 {
  margin: 2px 0 0;
  font-family: 'Noto Serif SC', 'Songti SC', serif;
  font-weight: 700;
  font-size: 21px;
  line-height: 1.3;
  letter-spacing: -0.015em;
  transition: color 0.16s ease;
}
.side-article:hover h3 { color: var(--paper-acid); }
.side-article p {
  margin: 0;
  font-size: 13px;
  line-height: 1.65;
  color: var(--paper-muted);
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.proof-works {
  margin-top: clamp(68px, 10vh, 110px);
  padding-top: clamp(30px, 4vh, 44px);
  border-top: 1px solid rgb(18 20 15 / 0.24);
}
.proof-works-head,
.labs-head {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 24px;
  margin-bottom: 26px;
}
.paper-subtitle {
  margin: 8px 0 0;
  font-family: 'Noto Serif SC', 'Songti SC', serif;
  font-weight: 900;
  font-size: clamp(30px, 3.4vw, 52px);
  line-height: 1.08;
  letter-spacing: -0.025em;
}
.paper-subtitle--sm { font-size: clamp(24px, 2.4vw, 36px); }
.paper-note {
  margin: 8px 0 0;
  max-width: 46ch;
  font-size: 13px;
  line-height: 1.7;
  color: var(--paper-muted);
}
.works-grid {
  display: grid;
  grid-template-columns: minmax(0, 1.25fr) minmax(0, 0.75fr);
  gap: 0 clamp(28px, 4vw, 56px);
  border-top: 1px solid var(--paper-line);
}
.works-grid--single { grid-template-columns: minmax(0, 1fr); }
.work-feature {
  display: flex;
  flex-direction: column;
  gap: 20px;
  padding: 26px 0 30px;
  color: #12140f;
  text-decoration: none;
}
.work-cover {
  position: relative;
  aspect-ratio: 16 / 9;
  overflow: hidden;
  background: #e7e3d8;
}
.work-cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  filter: grayscale(0.14) contrast(1.03);
  transition: transform 0.6s cubic-bezier(0.16, 1, 0.3, 1), filter 0.3s ease;
}
.work-feature:hover .work-cover img { transform: scale(1.03); filter: grayscale(0) contrast(1.03); }
.work-cover-fallback {
  display: grid;
  place-items: center;
  width: 100%;
  height: 100%;
  font-family: 'Noto Serif SC', 'Songti SC', serif;
  font-weight: 900;
  font-size: clamp(90px, 12vw, 170px);
  color: rgb(18 20 15 / 0.14);
}
.work-kind {
  display: block;
  font-size: 10px;
  font-weight: 600;
  letter-spacing: 0.18em;
  color: var(--paper-ember);
}
.work-copy h4,
.work-small h4,
.lab-cell h4 {
  margin: 8px 0 0;
  font-family: 'Noto Serif SC', 'Songti SC', serif;
  font-weight: 700;
  line-height: 1.25;
  letter-spacing: -0.02em;
  transition: color 0.16s ease;
}
.work-copy h4 { font-size: clamp(24px, 2.6vw, 38px); }
.work-copy p,
.work-small p,
.lab-cell p {
  margin: 9px 0 0;
  font-size: 13px;
  line-height: 1.7;
  color: var(--paper-muted);
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.work-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  margin-top: 14px;
}
.work-tags span {
  padding: 3px 7px;
  border: 1px solid rgb(18 20 15 / 0.22);
  font-size: 10px;
  letter-spacing: 0.05em;
  color: var(--paper-muted);
}
.work-feature:hover h4,
.work-small:hover h4,
.lab-cell:hover h4 { color: var(--paper-acid); }

.works-side {
  display: flex;
  flex-direction: column;
  border-left: 1px solid var(--paper-line);
  padding-left: clamp(24px, 3vw, 40px);
}
.work-small {
  position: relative;
  display: block;
  flex: 1;
  padding: 24px 34px 26px 0;
  border-bottom: 1px solid var(--paper-line);
  color: #12140f;
  text-decoration: none;
}
.work-small:last-child { border-bottom: 0; }
.work-small h4 { font-size: clamp(19px, 1.8vw, 25px); }
.work-arrow {
  position: absolute;
  top: 26px;
  right: 0;
  color: var(--paper-soft);
  transition: color 0.16s ease, transform 0.16s ease;
}
.work-small:hover .work-arrow { color: var(--paper-ember); transform: translate(3px, -3px); }

.labs-block {
  margin-top: clamp(52px, 7vh, 80px);
  padding-top: 30px;
  border-top: 1px solid var(--paper-line);
}
.labs-head { margin-bottom: 10px; }
.labs-head .work-kind { color: var(--paper-teal); }
.labs-strip {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 0;
  border-top: 1px solid var(--paper-line);
}
.lab-cell {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 4px;
  padding: 22px 26px 20px;
  border-left: 1px solid var(--paper-line);
  color: #12140f;
  text-decoration: none;
  transition: background-color 0.18s ease;
}
.lab-cell:first-child { border-left: 0; padding-left: 0; }
.lab-cell:hover { background: rgb(15 122 106 / 0.05); }
.lab-kind {
  font-size: 10px;
  font-weight: 600;
  letter-spacing: 0.16em;
  color: var(--paper-teal);
}
.lab-cell h4 { font-size: clamp(19px, 1.9vw, 25px); }
.lab-cell .paper-link { margin-top: 10px; }
.paper-empty {
  padding: 26px 0;
  font-size: 13px;
  color: var(--paper-muted);
}

/* --------------------------------------------------------------------------
   Scene 5 · 间幕
   -------------------------------------------------------------------------- */
.scene-recent {
  position: relative;
  z-index: 2;
  background: #ece9e0;
  color: #12140f;
  --paper-line: rgb(18 20 15 / 0.14);
  --paper-muted: rgb(18 20 15 / 0.62);
  --paper-soft: rgb(18 20 15 / 0.44);
  --paper-acid: #5c7600;
}
.recent-sheet {
  padding: clamp(64px, 9vh, 104px) 0 clamp(72px, 10vh, 112px);
  border-top: 1px solid rgb(18 20 15 / 0.16);
}
.scene-recent .act-label { color: var(--paper-acid); }
.scene-recent .scene-title { color: #12140f; }
.scene-recent .scene-sub { color: var(--paper-muted); }
.recent-head { max-width: 760px; }
.recent-tabs {
  display: flex;
  flex-wrap: wrap;
  gap: 26px;
  margin-top: 34px;
  border-bottom: 1px solid var(--paper-line);
}
.recent-tab {
  position: relative;
  margin-bottom: -1px;
  padding: 11px 0 13px;
  border: 0;
  border-bottom: 2px solid transparent;
  background: transparent;
  color: var(--paper-soft);
  font-family: inherit;
  font-size: 13px;
  font-weight: 600;
  letter-spacing: 0.04em;
  cursor: pointer;
  transition: color 0.16s ease, border-color 0.16s ease;
}
.recent-tab:hover { color: #12140f; }
.recent-tab.is-active { color: #12140f; border-bottom-color: var(--paper-acid); }
.recent-tab:focus-visible { outline: 2px solid var(--paper-acid); outline-offset: 3px; }
.recent-panel { margin-top: 28px; }
.recent-fade-enter-active,
.recent-fade-leave-active { transition: opacity 0.18s ease, transform 0.18s ease; }
.recent-fade-enter-from { opacity: 0; transform: translateY(6px); }
.recent-fade-leave-to { opacity: 0; }

.recent-skeleton { display: grid; gap: 12px; }
.recent-skeleton i {
  display: block;
  height: 52px;
  background: linear-gradient(90deg, rgb(18 20 15 / 0.04), rgb(18 20 15 / 0.09), rgb(18 20 15 / 0.04));
  background-size: 200% 100%;
  animation: paper-shimmer 1.6s linear infinite;
}
.recent-article-list { border-top: 1px solid var(--paper-line); }
.recent-article {
  display: grid;
  grid-template-columns: 90px 110px minmax(0, 1fr) auto;
  align-items: baseline;
  gap: 16px;
  padding: 17px 0;
  border-bottom: 1px solid var(--paper-line);
  color: #12140f;
  text-decoration: none;
  transition: padding-left 0.18s ease, color 0.16s ease;
}
.recent-article:hover { padding-left: 10px; }
.recent-date { font-size: 11px; color: var(--paper-muted); white-space: nowrap; }
.recent-cat { font-size: 10px; letter-spacing: 0.1em; color: var(--paper-acid); }
.recent-article strong {
  font-family: 'Noto Serif SC', 'Songti SC', serif;
  font-weight: 700;
  font-size: 19px;
  line-height: 1.35;
}
.recent-arrow { color: var(--paper-soft); transition: color 0.16s ease, transform 0.16s ease; }
.recent-article:hover .recent-arrow { color: var(--paper-acid); transform: translate(3px, -3px); }

.recent-album-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 20px;
}
.recent-album { display: block; color: #12140f; text-decoration: none; }
.recent-album-cover {
  position: relative;
  aspect-ratio: 4 / 3;
  display: grid;
  place-items: center;
  overflow: hidden;
  background: #e0dcd1;
  font-family: 'Noto Serif SC', 'Songti SC', serif;
  font-size: 44px;
  font-weight: 900;
  color: var(--paper-soft);
}
.recent-album-cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 0.55s cubic-bezier(0.16, 1, 0.3, 1);
}
.recent-album:hover .recent-album-cover img { transform: scale(1.04); }
.recent-album-cover em {
  position: absolute;
  right: 8px;
  bottom: 8px;
  padding: 3px 7px;
  background: rgb(18 20 15 / 0.72);
  color: #f4f2ec;
  font-size: 10px;
  font-style: normal;
  letter-spacing: 0.06em;
}
.recent-album strong {
  display: block;
  margin-top: 10px;
  font-family: 'Noto Serif SC', 'Songti SC', serif;
  font-size: 17px;
  font-weight: 700;
}

.recent-msg-list {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 0 36px;
  border-top: 1px solid var(--paper-line);
}
.recent-msg {
  display: block;
  padding: 18px 0 20px;
  border-bottom: 1px solid var(--paper-line);
  color: #12140f;
  text-decoration: none;
}
.recent-msg-head {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: 14px;
}
.recent-msg-head strong { font-size: 13px; font-weight: 600; }
.recent-msg-head span { font-size: 10px; color: var(--paper-muted); }
.recent-msg p {
  margin: 8px 0 0;
  font-size: 14px;
  line-height: 1.7;
  color: var(--paper-muted);
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.recent-series-list { border-top: 1px solid var(--paper-line); }
.recent-series {
  display: grid;
  grid-template-columns: 56px minmax(0, 1fr) auto auto;
  align-items: center;
  gap: 18px;
  padding: 14px 0;
  border-bottom: 1px solid var(--paper-line);
  color: #12140f;
  text-decoration: none;
}
.recent-series-cover {
  display: grid;
  place-items: center;
  width: 56px;
  height: 56px;
  overflow: hidden;
  background: #e0dcd1;
  font-family: 'Noto Serif SC', 'Songti SC', serif;
  font-size: 22px;
  font-weight: 900;
  color: var(--paper-soft);
}
.recent-series-cover img { width: 100%; height: 100%; object-fit: cover; }
.recent-series-body strong {
  display: block;
  font-family: 'Noto Serif SC', 'Songti SC', serif;
  font-size: 18px;
  font-weight: 700;
}
.recent-series-body p {
  margin: 4px 0 0;
  font-size: 12px;
  color: var(--paper-muted);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.recent-series-count { font-size: 11px; color: var(--paper-muted); white-space: nowrap; }
.recent-empty {
  padding: 30px 0;
  font-size: 14px;
  color: var(--paper-muted);
}

/* --------------------------------------------------------------------------
   Scene 6 · 终幕
   -------------------------------------------------------------------------- */
.scene-door {
  position: relative;
  overflow: hidden;
  background: #c8ff2e;
  color: #0b0e0a;
}
.scene-door::after {
  content: '';
  position: absolute;
  top: 50%;
  right: -12vw;
  width: 48vw;
  aspect-ratio: 1;
  border: 1px solid rgb(11 14 10 / 0.18);
  border-radius: 999px;
  transform: translateY(-50%);
  pointer-events: none;
}
.door-inner {
  position: relative;
  z-index: 1;
  max-width: 1280px;
  margin: 0 auto;
  padding: clamp(76px, 11vh, 132px) clamp(20px, 4.2vw, 56px) clamp(72px, 10vh, 126px);
}
.door-act { color: rgb(11 14 10 / 0.7); }
.door-title {
  margin: 20px 0 0;
  font-family: 'Noto Serif SC', 'Songti SC', 'STSong', serif;
  font-weight: 900;
  font-size: clamp(54px, 8.6vw, 148px);
  line-height: 0.98;
  letter-spacing: -0.035em;
}
.door-line { display: block; will-change: transform; }
.door-sub {
  margin: 28px 0 0;
  max-width: 38ch;
  font-size: clamp(14px, 1.2vw, 17px);
  line-height: 1.8;
  color: rgb(11 14 10 / 0.72);
}
.door-actions {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 14px 28px;
  margin-top: 36px;
}
.door-mail {
  display: inline-flex;
  align-items: center;
  gap: 10px;
  padding-bottom: 5px;
  border-bottom: 2px solid #0b0e0a;
  color: #0b0e0a;
  font-size: clamp(16px, 1.5vw, 22px);
  font-weight: 600;
  letter-spacing: -0.01em;
  text-decoration: none;
  transition: gap 0.16s ease;
}
.door-mail:hover { gap: 14px; }
.door-mail:focus-visible,
.door-link:focus-visible { outline: 2px solid #0b0e0a; outline-offset: 4px; }
.door-link {
  font-size: 13px;
  font-weight: 600;
  color: #0b0e0a;
  text-decoration: none;
  border-bottom: 1px solid rgb(11 14 10 / 0.4);
  padding-bottom: 3px;
}
.door-link:hover { border-color: #0b0e0a; }

/* --------------------------------------------------------------------------
   Responsive
   -------------------------------------------------------------------------- */
@media (max-width: 1080px) {
  .hero-grid { grid-template-columns: minmax(0, 1fr) minmax(0, 0.56fr); gap: 32px; }
  .door-row { grid-template-columns: max-content minmax(0, 0.5fr) auto auto; }
  .door-latest { display: none; }
  .proof-top { grid-template-columns: minmax(0, 1.15fr) minmax(0, 0.85fr); gap: 34px; }
  .works-grid { grid-template-columns: minmax(0, 1fr) minmax(0, 0.8fr); gap: 0 32px; }
}

@media (max-width: 900px) {
  .scene-hero { padding-top: 28px; min-height: auto; }
  .hero-grid { grid-template-columns: 1fr; gap: 34px; }
  .hero-title { font-size: clamp(78px, 22vw, 150px); }
  .hero-line--outline { left: clamp(10px, 5vw, 40px); }
  .hero-desc { margin-top: 24px; font-size: 14px; }
  .hero-actions { margin-top: 24px; }
  .hero-poster { justify-content: flex-start; padding-left: 6px; }
  .poster-card { width: min(62vw, 300px); }
  .hero-foot { margin-top: 26px; }
  .hero-foot span:last-child { display: none; }

  .door-row {
    grid-template-columns: max-content minmax(0, 1fr) auto;
    gap: 14px;
    padding: 18px 4px;
  }
  .door-desc { display: none; }
  .door-meta { display: none; }
  .door-name { font-size: clamp(32px, 8vw, 52px); }
  .door-en { font-size: 10px; }

  .scene-field { height: 240vh; }
  .field-sticky { padding-top: 76px; }
  .field-head {
    flex-direction: column;
    align-items: flex-start;
    gap: 8px;
    padding: 10px 20px 10px;
  }
  .field-head-side { align-items: flex-start; text-align: left; }
  .field-head-side .scene-sub { display: none; }
  .field-head-main .scene-title { font-size: clamp(24px, 6vw, 34px); }

  .proof-top { grid-template-columns: 1fr; gap: 26px; }
  .proof-cover { margin-top: 0; }
  .paper-sheet { padding-top: 56px; }
  .proof-side { grid-template-columns: 1fr; }
  .side-article { padding: 20px 0; border-left: 0; border-bottom: 1px solid var(--paper-line); }
  .side-article:last-child { border-bottom: 0; }
  .works-grid { grid-template-columns: 1fr; }
  .works-side { border-left: 0; padding-left: 0; border-top: 1px solid var(--paper-line); }
  .work-small { padding: 20px 28px 22px 0; }
  .labs-strip { grid-template-columns: 1fr; }
  .lab-cell { border-left: 0; padding: 18px 0; border-bottom: 1px solid var(--paper-line); }
  .lab-cell:last-child { border-bottom: 0; }
  .proof-works-head { flex-direction: column; align-items: flex-start; gap: 14px; }
  .labs-head { flex-direction: column; align-items: flex-start; gap: 12px; }

  .recent-article { grid-template-columns: 96px minmax(0, 1fr) auto; gap: 10px; }
  .recent-cat { display: none; }
  .recent-album-grid { grid-template-columns: repeat(2, minmax(0, 1fr)); }
  .recent-msg-list { grid-template-columns: 1fr; }
  .recent-series { grid-template-columns: 48px minmax(0, 1fr) auto; }
  .recent-series-cover { width: 48px; height: 48px; }
  .recent-series .recent-arrow { display: none; }
}

@media (max-width: 520px) {
  .hero-eyebrow { margin-top: 20px; font-size: 10px; }
  .btn { height: 44px; padding: 0 16px; font-size: 12px; }
  .poster-card { width: min(70vw, 280px); padding: 16px; }
  .hero-foot .hero-live { display: none; }
  .scene-title { font-size: clamp(34px, 10.5vw, 48px); }
  .scene-sub { font-size: 13px; }
  .door-row { grid-template-columns: max-content minmax(0, 1fr) auto; }
  .scene-field { height: 220vh; }
  .field-frame { margin: 0 10px 10px; }
  .recent-tabs { gap: 18px; }
  .recent-tab { font-size: 12px; }
  .recent-article strong { font-size: 16px; }
  .door-title { font-size: clamp(44px, 13.5vw, 70px); }
  .door-inner { padding-top: 64px; padding-bottom: 64px; }
}

@media (prefers-reduced-motion: reduce) {
  .poster-card,
  .poster-card > img,
  .door-mail,
  .btn,
  .recent-fade-enter-active,
  .recent-fade-leave-active {
    transition: none;
  }
}
</style>
