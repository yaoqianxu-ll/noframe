<template>
  <Teleport to="body">
    <Transition name="fade">
      <div v-if="open" class="preview-mask" @click.self="emit('close')">
        <div class="preview-shell" role="dialog" aria-modal="true" aria-label="图片预览">
          <header class="preview-head">
            <div>
              <p class="eyebrow">IMAGE PREVIEW</p>
              <span class="preview-name">{{ fileName }}</span>
            </div>
            <div class="preview-actions">
              <button type="button" class="preview-action" :disabled="downloading" @click="download">
                <Download :size="16" />
                {{ downloading ? '下载中…' : '下载图片' }}
              </button>
              <button type="button" class="preview-close" aria-label="关闭" @click="emit('close')">
                <X :size="18" />
              </button>
            </div>
          </header>
          <div class="preview-body">
            <img :src="src" :alt="alt || '聊天图片'" @error="loadError = true" />
            <p v-if="loadError" class="preview-error">图片加载失败，请尝试重新发送或检查图片地址。</p>
          </div>
        </div>
      </div>
    </Transition>
  </Teleport>
</template>

<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { Download, X } from 'lucide-vue-next'
import { useBodyScrollLock } from '@/composables/useBodyScrollLock'

const props = defineProps<{
  open: boolean
  src: string
  alt?: string
}>()
const emit = defineEmits<{ (e: 'close'): void }>()

const downloading = ref(false)
const loadError = ref(false)

useBodyScrollLock(() => props.open)

const fileName = computed(() => {
  if (!props.src) return 'image'
  const clean = props.src.split('?')[0].split('#')[0]
  const name = clean.slice(clean.lastIndexOf('/') + 1)
  return decodeURIComponent(name || 'image')
})

watch(
  () => props.open,
  (open) => {
    if (open) loadError.value = false
  },
)

function fallbackOpen() {
  window.open(props.src, '_blank', 'noopener,noreferrer')
}

async function download() {
  if (!props.src || downloading.value) return
  downloading.value = true
  try {
    const response = await fetch(props.src)
    if (!response.ok) throw new Error('download failed')
    const blob = await response.blob()
    const objectUrl = URL.createObjectURL(blob)
    const anchor = document.createElement('a')
    anchor.href = objectUrl
    anchor.download = fileName.value
    document.body.appendChild(anchor)
    anchor.click()
    anchor.remove()
    URL.revokeObjectURL(objectUrl)
  } catch {
    // 跨域不允许 fetch 时退化为打开原图，用户仍可右键保存
    fallbackOpen()
  } finally {
    downloading.value = false
  }
}
</script>

<style scoped>
.preview-mask {
  position: fixed;
  inset: 0;
  z-index: 210;
  display: grid;
  place-items: center;
  padding: 20px;
  background: rgb(0 0 0 / 0.86);
  backdrop-filter: blur(8px);
  overscroll-behavior: contain;
}
.preview-shell {
  display: flex;
  width: min(1080px, 96vw);
  max-height: 92vh;
  flex-direction: column;
  border: 1px solid rgb(var(--paper-rgb) / 0.18);
  background: rgb(var(--ink-rgb));
  box-shadow: 0 30px 120px rgb(0 0 0 / 0.6);
}
.preview-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  padding: 14px 18px;
  border-bottom: 1px solid rgb(var(--paper-rgb) / 0.1);
}
.preview-name {
  display: block;
  max-width: 54vw;
  margin-top: 4px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  letter-spacing: 0.08em;
  color: rgb(var(--paper-rgb) / 0.45);
}
.preview-actions {
  display: flex;
  align-items: center;
  gap: 10px;
}
.preview-action,
.preview-close {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  color: rgb(var(--paper-rgb) / 0.62);
  transition: color 0.2s, border-color 0.2s;
}
.preview-action {
  height: 34px;
  padding: 0 12px;
  border: 1px solid rgb(var(--paper-rgb) / 0.18);
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.1em;
}
.preview-action:hover {
  color: rgb(var(--acid-rgb));
  border-color: rgb(var(--acid-rgb) / 0.5);
}
.preview-action:disabled {
  opacity: 0.5;
}
.preview-close {
  display: grid;
  place-items: center;
  width: 34px;
  height: 34px;
  border: 1px solid rgb(var(--paper-rgb) / 0.14);
}
.preview-close:hover {
  color: rgb(var(--acid-rgb));
  border-color: rgb(var(--acid-rgb) / 0.5);
}
.preview-body {
  display: grid;
  min-height: 200px;
  flex: 1;
  place-items: center;
  overflow: auto;
  padding: 18px;
}
.preview-body img {
  display: block;
  max-width: 100%;
  max-height: calc(92vh - 120px);
  object-fit: contain;
}
.preview-error {
  color: rgb(var(--ember-rgb));
  font-size: 12px;
}
.fade-enter-active,
.fade-leave-active {
  transition: opacity 0.2s;
}
.fade-enter-from,
.fade-leave-to {
  opacity: 0;
}
@media (max-width: 640px) {
  .preview-mask {
    padding: 10px;
  }
  .preview-shell {
    width: 100%;
    max-height: 94vh;
  }
  .preview-head {
    align-items: flex-start;
    flex-direction: column;
  }
  .preview-name {
    max-width: 80vw;
  }
  .preview-body img {
    max-height: calc(94vh - 150px);
  }
}
</style>
