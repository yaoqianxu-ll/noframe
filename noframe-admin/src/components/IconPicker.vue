<template>
  <div class="icon-picker">
    <n-input
      :value="modelValue || ''"
      clearable
      placeholder="点击「图标库」选择，或直接输入 Iconify 图标名"
      @update:value="(value: string) => emit('update:modelValue', value)"
    >
      <template #prefix>
        <Icon v-if="modelValue" :icon="modelValue" width="16" />
      </template>
    </n-input>
    <n-button @click="openPicker">图标库</n-button>

    <n-modal v-model:show="visible" preset="card" title="选择图标" style="width: 780px">
      <div class="picker-toolbar">
        <n-input v-model:value="keyword" placeholder="搜索图标名称，例如 book、user、chart" clearable />
        <span class="picker-count">{{ total }} 个匹配</span>
      </div>
      <n-spin :show="loading">
        <div class="icon-grid">
          <button
            v-for="name in visibleIcons"
            :key="name"
            type="button"
            class="icon-item"
            :class="{ active: `carbon:${name}` === modelValue }"
            :title="`carbon:${name}`"
            @click="choose(name)"
          >
            <Icon :icon="`carbon:${name}`" width="22" />
            <span>{{ name }}</span>
          </button>
        </div>
        <n-empty
          v-if="!loading && visibleIcons.length === 0"
          description="没有匹配的图标"
          style="padding: 40px 0"
        />
        <p v-if="total > visibleIcons.length" class="picker-hint">
          共 {{ total }} 个匹配，仅展示前 {{ visibleIcons.length }} 个，输入关键词继续缩小范围。
        </p>
      </n-spin>
    </n-modal>
  </div>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue'
import { NButton, NEmpty, NInput, NModal, NSpin } from 'naive-ui'
import { Icon, addCollection } from '@iconify/vue'

defineProps<{ modelValue?: string | null }>()
const emit = defineEmits<{ 'update:modelValue': [value: string] }>()

const PAGE_SIZE = 160

const visible = ref(false)
const loading = ref(false)
const keyword = ref('')
const allIcons = ref<string[]>([])
let carbonPromise: Promise<void> | null = null

const filtered = computed(() => {
  const query = keyword.value.trim().toLowerCase()
  if (!query) return allIcons.value
  return allIcons.value.filter((name) => name.includes(query))
})

const total = computed(() => filtered.value.length)
const visibleIcons = computed(() => filtered.value.slice(0, PAGE_SIZE))

async function ensureCarbonLoaded() {
  if (!carbonPromise) {
    loading.value = true
    carbonPromise = import('@iconify-json/carbon').then((module) => {
      const data = module.icons
      addCollection(data)
      allIcons.value = Object.keys(data.icons ?? {}).sort()
    })
  }
  try {
    await carbonPromise
  } finally {
    loading.value = false
  }
}

async function openPicker() {
  visible.value = true
  await ensureCarbonLoaded()
}

function choose(name: string) {
  emit('update:modelValue', `carbon:${name}`)
  visible.value = false
}
</script>

<style scoped>
.icon-picker {
  display: flex;
  gap: 8px;
  width: 100%;
}
.picker-toolbar {
  display: flex;
  align-items: center;
  gap: 16px;
  margin-bottom: 16px;
}
.picker-count {
  flex: none;
  font-size: 12px;
  color: var(--a-muted);
}
.icon-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(112px, 1fr));
  gap: 8px;
  max-height: 440px;
  overflow-y: auto;
  padding-right: 4px;
}
.icon-item {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px 10px;
  border: 1px solid var(--a-border-soft);
  border-radius: 8px;
  background: transparent;
  color: var(--a-text);
  font-size: 12px;
  text-align: left;
  transition: border-color 0.2s, background 0.2s, color 0.2s;
}
.icon-item span {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.icon-item:hover,
.icon-item.active {
  border-color: var(--a-primary);
  color: var(--a-primary);
  background: rgb(var(--a-primary-rgb) / 0.06);
}
.picker-hint {
  margin: 12px 0 0;
  font-size: 12px;
  color: var(--a-muted);
}
</style>
