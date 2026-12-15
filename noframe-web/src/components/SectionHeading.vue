<template>
  <div class="section-heading">
    <div class="heading-left">
      <span class="heading-index">{{ index }}</span>
      <div>
        <p v-if="eyebrow" class="eyebrow mb-3">{{ eyebrow }}</p>
        <h2 class="display-title text-4xl md:text-6xl">{{ title }}</h2>
        <p v-if="description" class="mt-4 max-w-xl text-sm leading-relaxed text-fog">{{ description }}</p>
      </div>
    </div>
    <RouterLink v-if="linkTo" :to="linkTo" class="heading-link">
      {{ linkText || '查看全部' }}
      <ArrowUpRight :size="15" />
    </RouterLink>
  </div>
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
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 24px;
  margin-bottom: 48px;
}
.heading-left {
  display: flex;
  gap: 28px;
}
.heading-index {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 11px;
  color: rgb(var(--acid-rgb));
  padding-top: 6px;
}
.heading-link {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding-bottom: 8px;
  border-bottom: 1px solid rgb(var(--paper-rgb) / 0.25);
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  letter-spacing: 0.2em;
  text-transform: uppercase;
  color: rgb(var(--paper-rgb) / 0.6);
  transition: color 0.2s, border-color 0.2s;
  white-space: nowrap;
}
.heading-link:hover {
  color: rgb(var(--acid-rgb));
  border-color: rgb(var(--acid-rgb));
}
@media (max-width: 768px) {
  .section-heading {
    flex-direction: column;
    align-items: flex-start;
  }
  .heading-left {
    gap: 16px;
  }
}
</style>
