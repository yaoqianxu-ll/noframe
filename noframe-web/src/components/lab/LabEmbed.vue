<template>
  <div class="lab-embed">
    <div v-if="loading" class="lab-embed-state">正在加载交互实验…</div>
    <div v-else-if="error" class="lab-embed-state error">
      <span>实验暂时无法加载：{{ error }}</span>
      <a :href="`/lab/${slug}`">前往实验室 →</a>
    </div>
    <LabPlayground
      v-else-if="data?.demo"
      :slug="slug"
      :title="data.title"
      :summary="data.summary"
      :runtime="data.runtime"
      :demo="data.demo"
      compact
    />
    <div v-else class="lab-embed-state">
      <span>该实验暂未提供内嵌演示。</span>
      <a :href="`/lab/${slug}`">打开实验 →</a>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref, watch } from 'vue'
import LabPlayground from '@/components/lab/LabPlayground.vue'
import { getLabDemo, type LabDemoVO } from '@/api/content'

const props = defineProps<{ slug: string }>()

const data = ref<LabDemoVO | null>(null)
const loading = ref(true)
const error = ref('')

const demoCache = new Map<string, LabDemoVO>()

async function load() {
  loading.value = true
  error.value = ''
  const cached = demoCache.get(props.slug)
  if (cached) {
    data.value = cached
    loading.value = false
    return
  }
  try {
    const result = await getLabDemo(props.slug)
    demoCache.set(props.slug, result)
    data.value = result
  } catch (e) {
    error.value = (e as Error).message
  } finally {
    loading.value = false
  }
}

onMounted(load)
watch(() => props.slug, load)
</script>

<style scoped>
.lab-embed {
  margin: 28px 0;
}
.lab-embed-state {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  padding: 18px 20px;
  font-size: 12px;
  color: rgb(var(--paper-rgb) / 0.5);
  border: 1px dashed rgb(var(--paper-rgb) / 0.18);
  background: rgb(var(--paper-rgb) / 0.02);
}
.lab-embed-state.error {
  color: rgb(var(--ember-rgb));
  border-color: rgb(var(--ember-rgb) / 0.35);
}
.lab-embed-state a {
  color: rgb(var(--acid-rgb));
}
</style>
