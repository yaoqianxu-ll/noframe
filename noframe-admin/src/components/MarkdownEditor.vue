<template>
  <MdEditor
    :model-value="modelValue"
    :theme="theme.isDark ? 'dark' : 'light'"
    preview-theme="github"
    language="zh-CN"
    :style="{ height: `${height}px` }"
    :toolbars="toolbars"
    @update:model-value="(value: string | undefined) => emit('update:modelValue', value ?? '')"
  />
</template>

<script setup lang="ts">
import { MdEditor, type ToolbarNames } from 'md-editor-v3'
import 'md-editor-v3/lib/style.css'
import { useAdminThemeStore } from '@/stores/theme'

const theme = useAdminThemeStore()

withDefaults(defineProps<{
  modelValue?: string
  height?: number
}>(), {
  modelValue: '',
  height: 520,
})

const emit = defineEmits<{ (e: 'update:modelValue', value: string): void }>()

const toolbars: ToolbarNames[] = [
  'bold', 'underline', 'italic', 'strikeThrough', '-', 'title', 'sub', 'sup', 'quote', 'unorderedList',
  'orderedList', 'task', '-', 'code', 'codeRow', 'link', 'image', 'table', '-', 'revoke', 'next', 'save', 'preview', 'catalog',
]
</script>
