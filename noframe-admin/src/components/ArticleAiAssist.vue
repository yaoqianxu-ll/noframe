<template>
  <div class="article-ai-assist">
    <div class="trigger">
      <n-button type="primary" secondary :loading="loading" :disabled="disabled" @click="generate">
        AI 生成摘要 / 标签
      </n-button>
      <span v-if="disabled" class="hint">请先填写标题和正文</span>
    </div>

    <n-modal
      v-model:show="visible"
      preset="card"
      title="AI 写作辅助结果"
      class="assist-modal"
      :style="{ width: '560px', maxWidth: '92vw' }"
      :mask-closable="false"
    >
      <n-spin :show="loading">
        <div class="result">
          <div class="field">
            <div class="label">摘要</div>
            <n-input
              v-model:value="result.summary"
              type="textarea"
              :autosize="{ minRows: 2, maxRows: 6 }"
              placeholder="暂无摘要"
            />
          </div>
          <div class="field">
            <div class="label">SEO 描述</div>
            <n-input
              v-model:value="result.seoDescription"
              type="textarea"
              :autosize="{ minRows: 2, maxRows: 6 }"
              placeholder="暂无 SEO 描述"
            />
          </div>
          <div class="field">
            <div class="label">SEO 关键词</div>
            <n-input v-model:value="result.seoKeywords" placeholder="暂无关键词" />
          </div>
          <div class="field">
            <div class="label">标签建议</div>
            <n-dynamic-tags v-model:value="result.tags" />
          </div>
        </div>
      </n-spin>
      <template #footer>
        <div class="footer">
          <n-button @click="visible = false">取消</n-button>
          <n-button :loading="loading" @click="generate">重新生成</n-button>
          <n-button type="primary" :disabled="!responded" @click="apply">应用到表单</n-button>
        </div>
      </template>
    </n-modal>
  </div>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue'
import { NButton, NDynamicTags, NInput, NModal, NSpin, useMessage } from 'naive-ui'
import { assistArticle, type ArticleAssistVO } from '@/api/aiAssist'

const props = withDefaults(
  defineProps<{
    title?: string
    content?: string
  }>(),
  {
    title: '',
    content: '',
  },
)

const emit = defineEmits<{
  (e: 'apply', payload: { summary: string; seoDescription: string; seoKeywords: string; tags: string[] }): void
}>()

const message = useMessage()
const loading = ref(false)
const visible = ref(false)
const responded = ref(false)

const result = ref<ArticleAssistVO>({
  summary: '',
  seoDescription: '',
  seoKeywords: '',
  tags: [],
})

// 标题或正文为空时禁用，父组件未传值时同样视为空
const disabled = computed(() => !props.title.trim() || !props.content.trim())

function normalize(data: ArticleAssistVO): ArticleAssistVO {
  return {
    summary: data.summary ?? '',
    seoDescription: data.seoDescription ?? '',
    seoKeywords: data.seoKeywords ?? '',
    tags: Array.isArray(data.tags) ? [...data.tags] : [],
  }
}

async function generate() {
  if (disabled.value || loading.value) {
    return
  }
  loading.value = true
  try {
    const data = await assistArticle({ title: props.title, content: props.content })
    result.value = normalize(data)
    responded.value = true
    visible.value = true
  } catch (e) {
    message.error((e as Error).message)
  } finally {
    loading.value = false
  }
}

function apply() {
  emit('apply', {
    summary: result.value.summary,
    seoDescription: result.value.seoDescription,
    seoKeywords: result.value.seoKeywords,
    tags: [...result.value.tags],
  })
  visible.value = false
}
</script>

<style scoped>
.article-ai-assist .trigger {
  display: flex;
  align-items: center;
  gap: 12px;
}
.article-ai-assist .hint {
  font-size: 12px;
  color: #909399;
}
.assist-modal .result {
  display: flex;
  flex-direction: column;
  gap: 16px;
}
.assist-modal .field {
  display: flex;
  flex-direction: column;
  gap: 6px;
}
.assist-modal .label {
  font-size: 13px;
  font-weight: 500;
  color: #606266;
}
.assist-modal .footer {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
}
</style>
