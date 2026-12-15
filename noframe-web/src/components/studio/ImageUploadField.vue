<template>
  <div class="image-field">
    <div class="image-row">
      <BaseInput :model-value="modelValue" placeholder="图片地址 / 点击上传" @update:model-value="emit('update:modelValue', $event)" />
      <BaseButton variant="outline" size="sm" :loading="uploading" @click="pick">上传</BaseButton>
    </div>
    <div v-if="modelValue" class="preview-wrap">
      <img :src="modelValue" alt="预览" />
      <button type="button" aria-label="清除图片" @click="emit('update:modelValue', '')">移除</button>
    </div>
    <input ref="inputRef" type="file" accept="image/*" class="hidden-input" @change="onChange" />
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import BaseInput from '@/components/ui/BaseInput.vue'
import BaseButton from '@/components/ui/BaseButton.vue'
import { uploadFile } from '@/api/studio'

const props = withDefaults(defineProps<{
  modelValue?: string
  category?: string
  business?: string
}>(), {
  modelValue: '',
  category: 'article',
  business: 'article-cover',
})

const emit = defineEmits<{ (e: 'update:modelValue', value: string): void }>()
const inputRef = ref<HTMLInputElement>()
const uploading = ref(false)

function pick() {
  inputRef.value?.click()
}

async function onChange(event: Event) {
  const file = (event.target as HTMLInputElement).files?.[0]
  if (!file) return
  uploading.value = true
  try {
    const result = await uploadFile(file, props.category, props.business)
    emit('update:modelValue', result.url)
  } finally {
    uploading.value = false
    if (inputRef.value) inputRef.value.value = ''
  }
}
</script>

<style scoped>
.image-field {
  width: 100%;
}
.image-row {
  display: flex;
  gap: 8px;
}
.image-row :deep(input) {
  height: 40px;
}
.preview-wrap {
  position: relative;
  margin-top: 10px;
  border: 1px solid rgb(var(--paper-rgb) / 0.12);
  overflow: hidden;
}
.preview-wrap img {
  display: block;
  width: 100%;
  max-height: 180px;
  object-fit: cover;
}
.preview-wrap button {
  position: absolute;
  top: 8px;
  right: 8px;
  padding: 4px 8px;
  background: rgb(var(--ink-rgb) / 0.7);
  color: rgb(var(--paper-rgb) / 0.7);
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.1em;
  border: 1px solid rgb(var(--paper-rgb) / 0.2);
}
.hidden-input {
  display: none;
}
</style>
