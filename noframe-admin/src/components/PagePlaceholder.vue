<template>
  <div>
    <h1 class="page-title">{{ title }}</h1>
    <p class="page-desc">{{ description }}</p>
    <n-card>
      <n-empty :description="`${title}功能建设中`" style="padding: 60px 0" />
    </n-card>
  </div>
</template>

<script setup lang="ts">
import { NCard, NEmpty } from 'naive-ui'

withDefaults(defineProps<{
  title: string
  description?: string
}>(), {
  description: '该模块将在后续阶段实现。',
})
</script>
