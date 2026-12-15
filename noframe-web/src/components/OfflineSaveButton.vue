<template>
  <button
    type="button"
    class="offline-save"
    :class="{ saved, failed }"
    :disabled="busy || !content"
    :title="saved ? '点击移除离线副本' : '保存到本地，离线也能阅读'"
    @click.stop="toggle"
  >
    <Check v-if="saved" :size="13" />
    <Download v-else :size="13" />
    <span>{{ busy ? '处理中…' : failed ? '保存失败' : saved ? '已离线' : '离线保存' }}</span>
  </button>
</template>

<script setup lang="ts">
import { onMounted, ref, watch } from 'vue'
import { Check, Download } from 'lucide-vue-next'
import {
  getOfflineItem,
  offlineKey,
  removeOfflineItem,
  saveOfflineItem,
  type OfflineContentType,
  type OfflineItem,
} from '@/utils/offline'

const props = defineProps<{
  type: OfflineContentType
  id: number
  slug: string
  title: string
  summary?: string
  content?: string
  publishTime?: string
  payload: unknown
}>()

const saved = ref(false)
const busy = ref(false)
const failed = ref(false)

async function refresh() {
  if (!props.slug) {
    return
  }
  try {
    saved.value = !!(await getOfflineItem(props.type, props.slug))
  } catch {
    saved.value = false
  }
}

async function toggle() {
  if (busy.value || !props.content) {
    return
  }
  busy.value = true
  failed.value = false
  try {
    if (saved.value) {
      await removeOfflineItem(offlineKey(props.type, props.slug))
      saved.value = false
    } else {
      const payload = JSON.parse(JSON.stringify(props.payload)) as unknown
      const item: OfflineItem = {
        key: offlineKey(props.type, props.slug),
        type: props.type,
        id: props.id,
        slug: props.slug,
        title: props.title,
        summary: props.summary || '',
        content: props.content,
        publishTime: props.publishTime,
        savedAt: new Date().toISOString(),
        payload,
      }
      await saveOfflineItem(item)
      saved.value = true
    }
  } catch {
    failed.value = true
    window.setTimeout(() => {
      failed.value = false
    }, 2400)
  } finally {
    busy.value = false
  }
}

onMounted(refresh)
watch(() => props.slug, refresh)
</script>

<style scoped>
.offline-save {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  padding: 6px 12px;
  border: 1px solid rgb(var(--paper-rgb) / 0.16);
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  letter-spacing: 0.08em;
  color: rgb(var(--paper-rgb) / 0.5);
  transition: all 0.2s;
}
.offline-save:hover:not(:disabled) {
  border-color: rgb(var(--acid-rgb) / 0.5);
  color: rgb(var(--acid-rgb));
}
.offline-save.saved {
  border-color: rgb(var(--acid-rgb) / 0.45);
  color: rgb(var(--acid-rgb));
}
.offline-save.failed {
  border-color: rgb(var(--ember-rgb) / 0.55);
  color: rgb(var(--ember-rgb));
}
.offline-save:disabled {
  opacity: 0.45;
  cursor: not-allowed;
}
</style>
