<template>
  <div>
    <section v-reveal class="container-nf page-hero">
      <LightRays />
      <p class="eyebrow mb-6">EXPERIMENTS / DEMOS / FAILURES</p>
      <div class="hero-row">
        <h1 class="display-title text-[clamp(64px,11vw,160px)]">LAB<span class="text-acid">.</span></h1>
        <div class="hero-side">
          <p>这里是实验场。动画、交互、图形与那些没有名字的想法。</p>
          <span class="count">{{ labs.length }} EXPERIMENTS</span>
          <RouterLink to="/tools" class="tools-entry">TOOLKIT / 访客小工具 →</RouterLink>
        </div>
      </div>
    </section>

    <section v-reveal class="container-nf lab-toolbar">
      <div class="filter-group">
        <button class="chip" :class="{ active: activeCategory === '' }" @click="activeCategory = ''">全部</button>
        <button
          v-for="category in categories"
          :key="category"
          class="chip"
          :class="{ active: activeCategory === category }"
          @click="activeCategory = category"
        >
          {{ category }}
        </button>
      </div>
      <span class="eyebrow">{{ filtered.length }} VISIBLE</span>
    </section>

    <section v-reveal class="container-nf lab-list">
      <div v-if="loading" class="loading-grid">
        <div v-for="i in 4" :key="i" class="skeleton-card" />
      </div>
      <div v-else-if="filtered.length" class="lab-grid">
        <LabCard v-for="(lab, index) in filtered" :key="lab.id" :lab="lab" :index="index" />
      </div>
      <div v-else class="empty">
        <p class="eyebrow mb-4">NO EXPERIMENTS</p>
        <h2 class="display-title text-4xl">实验室暂时安静</h2>
        <p class="mt-4 text-sm text-fog">新的实验正在酝酿中。</p>
      </div>
    </section>

    <section class="container-nf lab-note">
      <div class="note-inner">
        <span class="note-index">*</span>
        <p>
          这里的项目大多是探索性的：它们可能不完美，可能随时被重构，也可能某天突然长出新的枝桠。
          实验的意义在于过程本身。
        </p>
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import LabCard from '@/components/LabCard.vue'
import { pageLabs, type LabVO } from '@/api/content'
import LightRays from '@/components/bits/LightRays.vue'
import { useSeo } from '@/composables/useSeo'

const loading = ref(true)
const labs = ref<LabVO[]>([])
const activeCategory = ref('')

const categories = computed(() => {
  const set = new Set<string>()
  labs.value.forEach((lab) => {
    if (lab.category) set.add(lab.category)
  })
  return Array.from(set)
})

const filtered = computed(() => {
  if (!activeCategory.value) return labs.value
  return labs.value.filter((lab) => lab.category === activeCategory.value)
})

useSeo(() => ({
  title: 'Lab · 实验室',
  description: 'NOFRAME 的技术实验与创意 Demo。',
  keywords: '实验室,实验项目,创意 Demo,交互实验',
  canonical: '/lab',
}))

onMounted(async () => {
  try {
    const data = await pageLabs({ page: 1, pageSize: 100 })
    labs.value = data.records
  } catch {
    // 保持空状态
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
.tools-entry {
  display: inline-block;
  margin-top: 14px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.12em;
  color: rgb(var(--paper-rgb) / 0.5);
}
.tools-entry:hover {
  color: rgb(var(--acid-rgb));
}
.lab-toolbar {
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
.lab-list {
  margin-top: 36px;
}
.lab-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 20px;
}
.loading-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 20px;
}
.skeleton-card {
  aspect-ratio: 4 / 3;
  background: linear-gradient(90deg, rgb(var(--paper-rgb) / 0.04), rgb(var(--paper-rgb) / 0.08), rgb(var(--paper-rgb) / 0.04));
  background-size: 200% 100%;
  animation: shimmer 1.6s infinite;
}
@keyframes shimmer {
  0% { background-position: 200% 0; }
  100% { background-position: -200% 0; }
}
.empty {
  padding: 100px 0;
  text-align: center;
  border-top: 1px solid rgb(var(--paper-rgb) / 0.1);
}
.lab-note {
  margin-top: 80px;
}
.note-inner {
  display: flex;
  gap: 20px;
  padding: 28px 0;
  border-top: 1px solid rgb(var(--paper-rgb) / 0.1);
  border-bottom: 1px solid rgb(var(--paper-rgb) / 0.1);
}
.note-index {
  color: rgb(var(--acid-rgb));
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
}
.note-inner p {
  margin: 0;
  max-width: 640px;
  font-size: 13px;
  line-height: 1.9;
  color: rgb(var(--paper-rgb) / 0.4);
}
@media (max-width: 960px) {
  .lab-grid,
  .loading-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
  .hero-row {
    flex-direction: column;
    align-items: flex-start;
  }
  .page-hero {
    padding-top: 40px;
  }
}
@media (max-width: 640px) {
  .lab-grid,
  .loading-grid {
    grid-template-columns: 1fr;
  }
}
</style>
