<template>
  <header class="section-heading">
    <div class="heading-meta">
      <span class="heading-index">{{ index }}</span>
      <span class="heading-rule" aria-hidden="true" />
      <span class="eyebrow heading-eyebrow">{{ eyebrow }}</span>
      <RouterLink v-if="linkTo" :to="linkTo" class="heading-link">
        {{ linkText || '查看全部' }}
        <ArrowUpRight :size="14" />
      </RouterLink>
    </div>
    <div class="heading-main">
      <h2 class="display-title heading-title">{{ title }}</h2>
      <p v-if="description" class="heading-desc">{{ description }}</p>
    </div>
  </header>
</template>

<script setup lang="ts">
import { RouterLink } from 'vue-router'
import { ArrowUpRight } from 'lucide-vue-next'

withDefaults(defineProps<{
  index: string
  title: string
  eyebrow?: string
  description?: string
  linkTo?: string
  linkText?: string
}>(), {
  eyebrow: '',
  description: '',
  linkTo: '',
  linkText: '查看全部',
})
</script>

<style scoped>
.section-heading {
  margin-bottom: clamp(32px, 4vw, 48px);
}
.heading-meta {
  display: flex;
  align-items: center;
  gap: 14px;
  padding-bottom: 14px;
  margin-bottom: clamp(18px, 2.4vw, 28px);
  border-bottom: 1px solid rgb(var(--paper-rgb) / 0.12);
}
.heading-index {
  flex: none;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 11px;
  letter-spacing: 0.08em;
  color: rgb(var(--acid-rgb));
}
.heading-rule {
  width: 30px;
  height: 1px;
  flex: none;
  background: rgb(var(--paper-rgb) / 0.22);
}
.heading-eyebrow {
  min-width: 0;
  margin: 0;
  overflow: hidden;
  font-size: 11px;
  letter-spacing: 0.2em;
  color: rgb(var(--paper-rgb) / 0.52);
  text-overflow: ellipsis;
  white-space: nowrap;
}
.heading-link {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  flex: none;
  margin-left: auto;
  padding-bottom: 4px;
  border-bottom: 1px solid rgb(var(--paper-rgb) / 0.25);
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  letter-spacing: 0.16em;
  text-transform: uppercase;
  color: rgb(var(--paper-rgb) / 0.6);
  transition: color 0.2s, border-color 0.2s;
  white-space: nowrap;
}
.heading-link:hover {
  color: rgb(var(--acid-rgb));
  border-color: rgb(var(--acid-rgb));
}
.heading-main {
  display: grid;
  grid-template-columns: minmax(0, 1fr) minmax(0, 0.58fr);
  align-items: end;
  gap: 40px;
}
.heading-title {
  margin: 0;
  font-size: clamp(36px, 4.4vw, 56px);
  letter-spacing: -0.025em;
}
.heading-desc {
  max-width: 44ch;
  margin: 0 0 6px;
  font-size: 14px;
  line-height: 1.8;
  color: rgb(var(--paper-rgb) / 0.56);
  text-wrap: pretty;
}
[data-theme='light'] .heading-desc {
  color: rgb(var(--paper-rgb) / 0.62);
}
@media (max-width: 960px) {
  .heading-main {
    grid-template-columns: minmax(0, 1fr);
    gap: 10px;
  }
  .heading-desc {
    margin: 2px 0 0;
    max-width: 52ch;
  }
}
@media (max-width: 640px) {
  .heading-rule {
    display: none;
  }
  .heading-meta {
    gap: 10px;
  }
  .heading-link {
    font-size: 9px;
    letter-spacing: 0.12em;
  }
}
</style>
