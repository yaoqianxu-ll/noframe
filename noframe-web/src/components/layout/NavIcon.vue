<template>
  <Icon v-if="iconName" :icon="iconName" :width="size" :height="size" aria-hidden="true" />
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { Icon } from '@iconify/vue'

const props = withDefaults(defineProps<{ name?: string; size?: number }>(), { size: 13 })

// 兼容旧版裸图标键（lucide 时代）；新数据统一存 carbon:xxx
const LEGACY_MAP: Record<string, string> = {
  'book-open': 'carbon:book',
  briefcase: 'carbon:portfolio',
  flask: 'carbon:chemistry',
  notebook: 'carbon:notebook',
  sparkles: 'carbon:pen',
  user: 'carbon:user',
  home: 'carbon:home',
  search: 'carbon:search',
  message: 'carbon:chat',
  code: 'carbon:code',
  palette: 'carbon:color-palette',
  'file-text': 'carbon:document',
  image: 'carbon:image',
  link: 'carbon:link',
  star: 'carbon:star',
  rss: 'carbon:rss',
  mail: 'carbon:email',
  tag: 'carbon:tag',
  folder: 'carbon:folder',
  compass: 'carbon:explore',
  zap: 'carbon:flash',
  globe: 'carbon:earth',
  graduation: 'carbon:education',
  layers: 'carbon:layers',
  camera: 'carbon:camera',
  music: 'carbon:music',
  play: 'carbon:play',
}

const iconName = computed(() => {
  if (!props.name) return ''
  return props.name.includes(':') ? props.name : LEGACY_MAP[props.name] || ''
})
</script>
