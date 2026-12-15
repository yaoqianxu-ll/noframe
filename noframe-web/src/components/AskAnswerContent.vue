<template>
  <div class="answer-content prose-noframe" v-html="html" />
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { useMarkdown } from '@/composables/useMarkdown'

const props = defineProps<{ content: string }>()
const source = computed(() => props.content)
const { html } = useMarkdown(source)
</script>

<style scoped>
.answer-content {
  max-width: 780px;
}
</style>
