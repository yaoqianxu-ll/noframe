<template>
  <div class="uploader">
    <n-input :value="modelValue" placeholder="图片地址" @update:value="(value: string) => emit('update:modelValue', value)" />
    <n-button size="small" :loading="uploading" @click="pick">上传</n-button>
    <n-image
      v-if="modelValue"
      :src="modelValue"
      :width="previewWidth"
      :height="previewHeight"
      object-fit="cover"
      class="preview"
    />
    <n-button v-if="modelValue" size="tiny" quaternary type="error" @click="emit('update:modelValue', '')">清除</n-button>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { NButton, NImage, NInput, useMessage } from 'naive-ui'
import { uploadFile } from '@/api/files'

const props = withDefaults(defineProps<{
  modelValue?: string
  category?: string
  business?: string
  previewWidth?: number
  previewHeight?: number
}>(), {
  modelValue: '',
  category: 'article',
  business: '',
  previewWidth: 56,
  previewHeight: 40,
})

const emit = defineEmits<{ (e: 'update:modelValue', value: string): void }>()
const message = useMessage()
const uploading = ref(false)

function pick() {
  const input = document.createElement('input')
  input.type = 'file'
  input.accept = 'image/*'
  input.onchange = async () => {
    const file = input.files?.[0]
    if (!file) return
    uploading.value = true
    try {
      const result = await uploadFile(file, props.category, props.business)
      emit('update:modelValue', result.url)
      message.success('图片上传成功')
    } catch (e) {
      message.error((e as Error).message)
    } finally {
      uploading.value = false
    }
  }
  input.click()
}
</script>

<style scoped>
.uploader {
  display: flex;
  align-items: center;
  gap: 8px;
  width: 100%;
}
.preview {
  flex: none;
  border-radius: 6px;
}
</style>
