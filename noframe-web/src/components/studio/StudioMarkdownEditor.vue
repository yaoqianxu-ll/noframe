<template>
  <MdEditor
    :model-value="modelValue"
    :theme="theme.isDark ? 'dark' : 'light'"
    preview-theme="github"
    language="zh-CN"
    :style="{ height: `${height}px` }"
    :toolbars="toolbars"
    :on-upload-img="handleUpload"
    :placeholder="placeholder"
    @update:model-value="(value: string | undefined) => emit('update:modelValue', value ?? '')"
  />
</template>

<script setup lang="ts">
import { onMounted } from 'vue'
import { MdEditor, type ToolbarNames, type UploadImgCallBack } from 'md-editor-v3'
import 'md-editor-v3/lib/style.css'
import { useThemeStore } from '@/stores/theme'
import { uploadFile } from '@/api/studio'

onMounted(async () => {
  const win = window as unknown as { mermaid?: unknown }
  if (!win.mermaid) {
    try {
      const { default: mermaid } = await import('mermaid')
      win.mermaid = mermaid
      mermaid.initialize({ startOnLoad: false, securityLevel: 'strict' })
    } catch {
      // 图表库加载失败不影响编辑器
    }
  }
})

withDefaults(defineProps<{
  modelValue?: string
  height?: number
  placeholder?: string
}>(), {
  modelValue: '',
  height: 560,
  placeholder: '开始写作… 支持 Markdown、图片、链接、表格与代码块',
})

const emit = defineEmits<{ (e: 'update:modelValue', value: string): void }>()
const theme = useThemeStore()

const toolbars: ToolbarNames[] = [
  'bold', 'underline', 'italic', 'strikeThrough', '-', 'title', 'sub', 'sup', 'quote', 'unorderedList',
  'orderedList', 'task', '-', 'code', 'codeRow', 'link', 'image', 'table', '-', 'revoke', 'next', 'preview', 'catalog',
]

async function handleUpload(files: File[], callback: UploadImgCallBack) {
  const uploaded = await Promise.all(
    files.map((file) => uploadFile(file, 'article', 'studio-inline')),
  )
  callback(uploaded.map((item, index) => ({
    url: item.url,
    alt: files[index]?.name || '图片',
    title: files[index]?.name || '图片',
  })))
}
</script>

<style scoped>
:deep(.md-editor) {
  --md-bk-color: rgb(var(--surface-rgb));
  --md-border-color: rgb(var(--paper-rgb) / 0.12);
  background: transparent;
  color: rgb(var(--paper-rgb));
  border: 1px solid rgb(var(--paper-rgb) / 0.12);
}
:deep(.md-editor-toolbar-wrapper) {
  background: rgb(var(--ink-rgb));
  border-bottom: 1px solid rgb(var(--paper-rgb) / 0.1);
}
:deep(.md-editor-toolbar) {
  background: transparent;
}
:deep(.md-editor-toolbar-item) {
  color: rgb(var(--paper-rgb) / 0.6);
}
:deep(.md-editor-toolbar-item:hover) {
  color: rgb(var(--acid-rgb));
  background: rgb(var(--acid-rgb) / 0.08);
}
:deep(.md-editor-input-wrapper),
:deep(.cm-editor) {
  background: transparent;
  color: rgb(var(--paper-rgb));
}
:deep(.cm-content) {
  caret-color: rgb(var(--acid-rgb));
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', ui-monospace, monospace;
  font-size: 13px;
}
:deep(.cm-gutters) {
  background: transparent;
  border-right: 1px solid rgb(var(--paper-rgb) / 0.08);
  color: rgb(var(--paper-rgb) / 0.25);
}
:deep(.md-editor-preview-wrapper) {
  background: rgb(var(--surface-2-rgb));
}
:deep(.md-editor-preview) {
  color: rgb(var(--paper-rgb) / 0.82);
}
:deep(.md-editor-footer) {
  border-top: 1px solid rgb(var(--paper-rgb) / 0.1);
  color: rgb(var(--paper-rgb) / 0.35);
}
</style>
