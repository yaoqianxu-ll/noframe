<template>
  <div>
    <section v-reveal class="container-nf page-hero">
      <LightRays />
      <p class="eyebrow mb-6">NOTES / LINKS / GRAPH</p>
      <div class="hero-row">
        <h1 class="display-title text-[clamp(48px,8vw,112px)]">GRAPH<span class="text-acid">.</span></h1>
        <div class="hero-side">
          <p>笔记之间的引用关系网络。点击节点进入笔记，拖拽调整布局。</p>
          <span class="count">{{ statsLabel }}</span>
        </div>
      </div>
    </section>

    <section v-reveal class="container-nf toolbar">
      <div class="filter-group">
        <button class="chip" :class="{ active: activeCategory === 'all' }" @click="activeCategory = 'all'">全部</button>
        <button
          v-for="category in categories"
          :key="category.key"
          class="chip"
          :class="{ active: activeCategory === category.key }"
          @click="activeCategory = category.key"
        >
          <span class="dot" :style="{ background: categoryColors.get(category.key) }" />
          {{ category.label }}
        </button>
      </div>
      <button class="chip toggle" :class="{ active: hideIsolated }" @click="hideIsolated = !hideIsolated">
        {{ hideIsolated ? '显示孤立笔记' : '隐藏孤立笔记' }}
        <span v-if="isolatedCount">({{ isolatedCount }})</span>
      </button>
    </section>

    <section v-reveal class="container-nf graph-section">
      <div v-if="loading" class="graph-placeholder">
        <p class="eyebrow mb-4">BUILDING GRAPH</p>
        <span>正在整理笔记链接…</span>
      </div>
      <div v-else-if="error" class="graph-placeholder">
        <p class="eyebrow mb-4">GRAPH UNAVAILABLE</p>
        <span>{{ error }}</span>
      </div>
      <div v-else-if="!graph || graph.nodes.length === 0" class="graph-placeholder">
        <p class="eyebrow mb-4">EMPTY GRAPH</p>
        <span>还没有已发布的笔记</span>
      </div>
      <div v-else-if="filteredNodes.length === 0" class="graph-placeholder">
        <p class="eyebrow mb-4">NO NODES</p>
        <span>当前筛选条件下没有节点</span>
      </div>
      <div v-show="showChart" class="graph-frame">
        <div ref="chartEl" class="graph-canvas" />
        <div class="graph-hint">点击节点进入笔记 · 悬停查看摘要 · 滚轮缩放</div>
      </div>
      <div v-if="!loading && !error && !hideIsolated && isolatedNodes.length" class="isolated">
        <span class="isolated-label">尚未建立链接的笔记</span>
        <RouterLink
          v-for="note in isolatedNodes"
          :key="note.id"
          :to="`/notes/${note.slug}`"
          class="isolated-link"
        >
          {{ note.title }}
        </RouterLink>
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { RouterLink, useRouter } from 'vue-router'
import * as echarts from 'echarts/core'
import { GraphChart } from 'echarts/charts'
import { TooltipComponent } from 'echarts/components'
import { CanvasRenderer } from 'echarts/renderers'
import type { EChartsCoreOption } from 'echarts/core'
import LightRays from '@/components/bits/LightRays.vue'
import { getNoteGraph, type NoteGraphNode, type NoteGraphVO } from '@/api/content'
import { useSeo } from '@/composables/useSeo'
import { useThemeStore } from '@/stores/theme'

echarts.use([GraphChart, TooltipComponent, CanvasRenderer])

const router = useRouter()
const themeStore = useThemeStore()
const graph = ref<NoteGraphVO | null>(null)
const loading = ref(true)
const error = ref('')
const activeCategory = ref('all')
const hideIsolated = ref(false)
const chartEl = ref<HTMLDivElement | null>(null)
let chart: echarts.ECharts | null = null
let observer: ResizeObserver | null = null

useSeo(() => ({
  title: 'Notes · 知识图谱',
  description: 'NOFRAME 笔记之间的双向链接与知识图谱。',
  keywords: '笔记,知识图谱,双向链接,知识管理',
  canonical: '/notes/graph',
}))

function categoryKeyOf(node: NoteGraphNode) {
  return node.categoryId != null ? String(node.categoryId) : 'none'
}

const categories = computed(() => {
  const map = new Map<string, string>()
  for (const node of graph.value?.nodes || []) {
    const key = categoryKeyOf(node)
    if (!map.has(key)) {
      map.set(key, node.categoryName || '未分类')
    }
  }
  return [...map.entries()].map(([key, label]) => ({ key, label }))
})

function cssRgba(name: string, alpha = 1, fallback = '#888888'): string {
  const raw = getComputedStyle(document.documentElement).getPropertyValue(name).trim()
  if (!raw) {
    return fallback
  }
  const parts = raw.replace(/\s+/g, ' ').trim().split(' ').map(Number)
  if (parts.length < 3 || parts.some((value) => Number.isNaN(value))) {
    return fallback
  }
  return `rgba(${parts[0]}, ${parts[1]}, ${parts[2]}, ${alpha})`
}

const palette = computed(() => {
  // 读取主题以在明暗切换时重新计算颜色
  void themeStore.theme
  return [
    cssRgba('--acid-rgb'),
    cssRgba('--fx-teal-rgb', 1, '#1fbf9a'),
    cssRgba('--fx-amber-rgb', 1, '#ffbe28'),
    cssRgba('--ember-rgb'),
    '#6f8cff',
    '#d47cff',
  ]
})

const categoryColors = computed(() => {
  const colors = new Map<string, string>()
  const list = palette.value
  categories.value.forEach((category, index) => {
    colors.set(category.key, list[index % list.length])
  })
  return colors
})

const filteredNodes = computed(() => {
  const nodes = graph.value?.nodes || []
  return nodes.filter((node) => {
    if (activeCategory.value !== 'all' && categoryKeyOf(node) !== activeCategory.value) {
      return false
    }
    if (hideIsolated.value && node.degree === 0) {
      return false
    }
    return true
  })
})

const filteredEdges = computed(() => {
  const ids = new Set(filteredNodes.value.map((node) => node.id))
  return (graph.value?.edges || []).filter((edge) => ids.has(edge.source) && ids.has(edge.target))
})

const isolatedNodes = computed(() => (graph.value?.nodes || []).filter((node) => {
  if (node.degree > 0) {
    return false
  }
  return activeCategory.value === 'all' || categoryKeyOf(node) === activeCategory.value
}))
const isolatedCount = computed(() => isolatedNodes.value.length)

const statsLabel = computed(() => {
  if (!graph.value) {
    return 'LOADING'
  }
  return `${graph.value.nodes.length} NOTES / ${graph.value.edges.length} LINKS`
})

const showChart = computed(() => !loading.value && !error.value && filteredNodes.value.length > 0)

function escapeHtml(value: string): string {
  return value
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&#39;')
}

function buildOption(): EChartsCoreOption {
  const paper = cssRgba('--paper-rgb', 1, '#f2efe9')
  const paperMuted = cssRgba('--paper-rgb', 0.55, '#999999')
  const paperFaint = cssRgba('--paper-rgb', 0.3, '#555555')
  const surface = cssRgba('--surface-rgb', 0.96, '#131315')
  const acid = cssRgba('--acid-rgb', 1, '#c8ff2e')
  const colors = categoryColors.value
  const nodes = filteredNodes.value
  const maxDegree = Math.max(1, ...nodes.map((node) => node.degree))

  const data = nodes.map((node) => {
    const color = colors.get(categoryKeyOf(node)) || acid
    const size = 12 + Math.min(28, (node.degree / maxDegree) * 28)
    return {
      id: String(node.id),
      name: node.title,
      slug: node.slug,
      summary: node.summary,
      degree: node.degree,
      symbolSize: size,
      itemStyle: {
        color,
        borderColor: paper,
        borderWidth: node.degree > 0 ? 1.5 : 0.5,
        shadowBlur: node.degree > 0 ? 14 : 0,
        shadowColor: color,
      },
    }
  })

  const links = filteredEdges.value.map((edge) => ({
    source: String(edge.source),
    target: String(edge.target),
    value: edge.weight,
    lineStyle: {
      width: 1 + Math.min(2, Math.max(0, edge.weight - 1)),
    },
  }))

  return {
    backgroundColor: 'transparent',
    tooltip: {
      trigger: 'item',
      backgroundColor: surface,
      borderColor: paperFaint,
      textStyle: { color: paper, fontSize: 12 },
      formatter(params: { dataType?: string; data?: { name?: string; summary?: string; degree?: number } }) {
        if (params.dataType !== 'node' || !params.data) {
          return ''
        }
        const data = params.data
        const summary = data.summary
          ? `<div style="margin-top:6px;max-width:260px;white-space:normal;line-height:1.6;opacity:.7">${escapeHtml(data.summary)}</div>`
          : ''
        return `<div style="font-weight:600">${escapeHtml(data.name || '')}</div>`
          + `<div style="margin-top:4px;font-size:11px;opacity:.55">${data.degree || 0} 条链接</div>`
          + summary
      },
    },
    series: [
      {
        type: 'graph',
        layout: 'force',
        roam: true,
        draggable: true,
        emphasis: {
          focus: 'adjacency',
          lineStyle: { opacity: 0.9, width: 2, color: acid },
        },
        force: {
          repulsion: Math.max(220, Math.min(700, 700 - nodes.length * 6)),
          edgeLength: [70, 160],
          gravity: 0.08,
          friction: 0.2,
          layoutAnimation: true,
        },
        label: {
          show: nodes.length <= 60,
          position: 'right',
          distance: 6,
          color: paperMuted,
          fontSize: 11,
          formatter: (params: { data?: { name?: string } }) => {
            const name = String(params.data?.name || '')
            return name.length > 16 ? `${name.slice(0, 16)}…` : name
          },
        },
        lineStyle: {
          color: paperFaint,
          opacity: 0.55,
          width: 1,
          curveness: 0.12,
        },
        data,
        links,
      },
    ],
  }
}

function ensureChart() {
  if (chart || !chartEl.value) {
    return
  }
  chart = echarts.init(chartEl.value, undefined, { renderer: 'canvas' })
  chart.on('click', (params) => {
    const event = params as unknown as { dataType?: string; data?: { slug?: string } }
    if (event.dataType === 'node' && event.data?.slug) {
      router.push(`/notes/${event.data.slug}`)
    }
  })
}

function renderChart() {
  if (!showChart.value) {
    return
  }
  ensureChart()
  if (!chart) {
    return
  }
  chart.resize()
  chart.setOption(buildOption(), true)
}

async function load() {
  loading.value = true
  error.value = ''
  try {
    graph.value = await getNoteGraph()
  } catch (e) {
    error.value = (e as Error).message
  } finally {
    loading.value = false
  }
  await nextTick()
  renderChart()
}

onMounted(async () => {
  await load()
  if (chartEl.value) {
    observer = new ResizeObserver(() => {
      if (showChart.value) {
        chart?.resize()
      }
    })
    observer.observe(chartEl.value)
  }
})

watch(
  () => [filteredNodes.value, filteredEdges.value, themeStore.theme, chartEl.value],
  async () => {
    await nextTick()
    renderChart()
  },
)

onBeforeUnmount(() => {
  observer?.disconnect()
  chart?.dispose()
  chart = null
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
  font-size: 13px;
  line-height: 1.8;
  color: rgb(var(--paper-rgb) / 0.45);
}
.count {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.24em;
  color: rgb(var(--acid-rgb));
}
.toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 24px;
  flex-wrap: wrap;
  padding: 20px 0;
  border-top: 1px solid rgb(var(--paper-rgb) / 0.1);
  border-bottom: 1px solid rgb(var(--paper-rgb) / 0.1);
}
.filter-group {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}
.chip {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 8px 16px;
  border: 1px solid rgb(var(--paper-rgb) / 0.14);
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  letter-spacing: 0.12em;
  color: rgb(var(--paper-rgb) / 0.55);
  transition: all 0.2s;
}
.chip:hover {
  border-color: rgb(var(--acid-rgb) / 0.5);
  color: rgb(var(--acid-rgb));
}
.chip.active {
  background: rgb(var(--acid-rgb));
  border-color: rgb(var(--acid-rgb));
  color: rgb(var(--on-acid-rgb));
}
.chip.toggle.active .dot {
  background: currentColor;
}
.dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: rgb(var(--paper-rgb) / 0.4);
}
.graph-section {
  padding-top: 28px;
  padding-bottom: 100px;
}
.graph-frame {
  position: relative;
  border: 1px solid rgb(var(--paper-rgb) / 0.1);
  background:
    radial-gradient(circle at 50% 45%, rgb(var(--acid-rgb) / 0.05), transparent 62%),
    rgb(var(--surface-rgb) / 0.45);
}
.graph-canvas {
  width: 100%;
  height: clamp(440px, 64vh, 680px);
}
.graph-hint {
  position: absolute;
  left: 16px;
  bottom: 14px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.14em;
  color: rgb(var(--paper-rgb) / 0.32);
  pointer-events: none;
}
.graph-placeholder {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  min-height: 360px;
  border: 1px dashed rgb(var(--paper-rgb) / 0.14);
  color: rgb(var(--paper-rgb) / 0.45);
  font-size: 13px;
  text-align: center;
}
.isolated {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 10px;
  margin-top: 20px;
}
.isolated-label {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.16em;
  color: rgb(var(--paper-rgb) / 0.3);
}
.isolated-link {
  padding: 5px 10px;
  border: 1px solid rgb(var(--paper-rgb) / 0.12);
  font-size: 11px;
  color: rgb(var(--paper-rgb) / 0.5);
  transition: all 0.2s;
}
.isolated-link:hover {
  border-color: rgb(var(--acid-rgb) / 0.5);
  color: rgb(var(--acid-rgb));
}
@media (max-width: 768px) {
  .hero-row {
    flex-direction: column;
    align-items: flex-start;
  }
  .page-hero {
    padding-top: 40px;
  }
  .graph-hint {
    display: none;
  }
}
</style>
