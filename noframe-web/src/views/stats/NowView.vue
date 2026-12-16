<template>
  <div>
    <section v-reveal class="container-nf now-hero">
      <p class="eyebrow mb-6">NOW / {{ currentYear }}</p>
      <div class="hero-row">
        <h1 class="display-title text-[clamp(56px,10vw,144px)]">NOW<span class="text-acid">.</span></h1>
        <div class="hero-side">
          <p>此刻正在做的事。它会被不断改写，而不是一份长期不变的简介。</p>
          <span v-if="updatedAt" class="updated">LAST UPDATED · {{ updatedAt }}</span>
        </div>
      </div>
    </section>

    <section v-reveal class="container-nf now-layout">
      <article class="now-content prose-noframe" v-html="html" />
      <aside class="now-aside">
        <p class="aside-label">WHAT IS THIS</p>
        <p>
          这是一个 Now 页面，记录当下关注的方向、正在进行的实验与未完成的想法。
          它比「关于」更短暂，也比时间线更具体。
        </p>
        <RouterLink to="/stats" class="aside-link">公开数据面板 <span>→</span></RouterLink>
        <RouterLink to="/notes/graph" class="aside-link">笔记知识图谱 <span>→</span></RouterLink>
        <RouterLink to="/about" class="aside-link">关于 NOFRAME <span>→</span></RouterLink>
      </aside>
    </section>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { RouterLink } from 'vue-router'
import { useSiteStore } from '@/stores/site'
import { useMarkdown } from '@/composables/useMarkdown'
import { useSeo } from '@/composables/useSeo'

const site = useSiteStore()
const currentYear = new Date().getFullYear()
const nowConfig = computed<Record<string, string>>(() => site.config.now || {})
const updatedAt = computed(() => nowConfig.value.now_updated_at || '')
const contentRef = computed(() => nowConfig.value.now_content || '')
const { html } = useMarkdown(contentRef)

useSeo(() => ({
  title: 'Now · 现在',
  description: 'NOFRAME 此刻正在关注、构建与思考的事情。',
  keywords: 'Now,现在,个人状态,NOFRAME',
  canonical: '/now',
}))
</script>

<style scoped>
.now-hero {
  padding-top: 88px;
  padding-bottom: 52px;
}
.hero-row {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 32px;
  flex-wrap: wrap;
}
.hero-row h1 {
  margin: 0;
}
.hero-side {
  max-width: 300px;
  padding-bottom: 14px;
}
.hero-side p {
  margin: 0 0 16px;
  font-size: 14px;
  line-height: 1.8;
  color: rgb(var(--paper-rgb) / 0.55);
}
.updated {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.16em;
  color: rgb(var(--acid-rgb));
}
.now-layout {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 240px;
  gap: 72px;
  align-items: start;
  padding-top: 36px;
  border-top: 1px solid rgb(var(--paper-rgb) / 0.1);
}
.now-content {
  max-width: 760px;
  padding-bottom: 80px;
}
.now-aside {
  position: sticky;
  top: 108px;
  display: flex;
  flex-direction: column;
  gap: 14px;
  padding-top: 8px;
}
.aside-label {
  margin: 0 0 4px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.24em;
  color: rgb(var(--paper-rgb) / 0.3);
}
.now-aside > p:not(.aside-label) {
  margin: 0 0 12px;
  font-size: 12px;
  line-height: 1.8;
  color: rgb(var(--paper-rgb) / 0.42);
}
.aside-link {
  display: inline-flex;
  justify-content: space-between;
  gap: 12px;
  padding: 10px 0;
  border-top: 1px solid rgb(var(--paper-rgb) / 0.08);
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  letter-spacing: 0.1em;
  color: rgb(var(--paper-rgb) / 0.45);
  transition: color 0.2s;
}
.aside-link:hover {
  color: rgb(var(--acid-rgb));
}
@media (max-width: 960px) {
  .now-layout {
    grid-template-columns: 1fr;
  }
  .now-aside {
    position: static;
    padding-bottom: 60px;
  }
  .now-hero {
    padding-top: 48px;
  }
}
</style>
