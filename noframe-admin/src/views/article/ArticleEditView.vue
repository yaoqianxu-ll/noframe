<template>
  <div>
    <div class="head-row">
      <div>
        <n-button text style="color: var(--a-muted); font-size: 12px" @click="router.push({ name: 'articles' })">← 返回文章列表</n-button>
        <h1 class="page-title" style="margin-top: 8px">{{ isEdit ? '编辑文章' : '写文章' }}</h1>
        <p class="page-desc">{{ isEdit ? `正在编辑：${form.title || '未命名'}` : 'Markdown 写作，支持代码高亮与实时预览。' }}</p>
      </div>
      <div class="head-actions">
        <n-button :loading="saving" @click="save(0)">存为草稿</n-button>
        <n-button type="primary" :loading="saving" @click="save(1)">发布文章</n-button>
      </div>
    </div>

    <n-spin :show="loading">
      <div class="edit-grid">
        <n-card class="main-card">
          <n-input v-model:value="form.title" placeholder="输入文章标题…" class="title-input" maxlength="200" />
          <n-input v-model:value="form.subtitle" placeholder="副标题（可选）" class="sub-input" maxlength="255" />
          <n-input
            v-model:value="form.summary"
            type="textarea"
            placeholder="文章摘要，用于列表与 SEO 描述"
            :autosize="{ minRows: 2, maxRows: 4 }"
            maxlength="500"
            show-count
            class="summary-input"
          />
          <MarkdownEditor v-model="form.content" :height="600" />
        </n-card>

        <div class="side">
          <n-card title="发布设置" size="small">
            <n-form label-placement="top">
              <n-form-item label="状态">
                <n-radio-group v-model:value="form.status">
                  <n-radio-button :value="0">草稿</n-radio-button>
                  <n-radio-button :value="1">已发布</n-radio-button>
                  <n-radio-button :value="2">已下线</n-radio-button>
                </n-radio-group>
              </n-form-item>
              <n-form-item label="封面">
                <ImageUploader v-model="form.cover" category="article" business="article-cover" />
              </n-form-item>
              <n-form-item label="分类">
                <n-select v-model:value="form.categoryId" :options="categoryOptions" placeholder="选择文章分类" clearable />
              </n-form-item>
              <n-form-item label="标签">
                <n-select v-model:value="form.tagIds" :options="tagOptions" multiple filterable placeholder="选择标签" />
              </n-form-item>
              <n-form-item label="Slug">
                <div class="slug-field">
                  <n-input v-model:value="form.slug" placeholder="留空自动生成" />
                  <n-button size="small" @click="generateSlug">生成</n-button>
                </div>
              </n-form-item>
              <div class="switch-row">
                <div>
                  <span>置顶</span>
                  <n-switch :value="form.isTop === 1" size="small" @update:value="(v: boolean) => (form.isTop = v ? 1 : 0)" />
                </div>
                <div>
                  <span>推荐</span>
                  <n-switch :value="form.isRecommend === 1" size="small" @update:value="(v: boolean) => (form.isRecommend = v ? 1 : 0)" />
                </div>
              </div>
            </n-form>
          </n-card>

          <n-card title="SEO 设置" size="small" style="margin-top: 16px">
            <n-form label-placement="top">
              <n-form-item label="SEO 标题">
                <n-input v-model:value="form.seoTitle" placeholder="默认使用文章标题" maxlength="200" />
              </n-form-item>
              <n-form-item label="SEO 描述">
                <n-input v-model:value="form.seoDescription" type="textarea" :autosize="{ minRows: 2, maxRows: 4 }" maxlength="500" />
              </n-form-item>
              <n-form-item label="SEO 关键词">
                <n-input v-model:value="form.seoKeywords" placeholder="使用英文逗号分隔" maxlength="255" />
              </n-form-item>
            </n-form>
          </n-card>
        </div>
      </div>
    </n-spin>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  NButton,
  NCard,
  NForm,
  NFormItem,
  NInput,
  NRadioButton,
  NRadioGroup,
  NSelect,
  NSpin,
  NSwitch,
  useMessage,
} from 'naive-ui'
import MarkdownEditor from '@/components/MarkdownEditor.vue'
import ImageUploader from '@/components/ImageUploader.vue'
import {
  createArticle,
  getArticle,
  listCategories,
  listTags,
  updateArticle,
  type ArticlePayload,
  type CategoryVO,
  type TagVO,
} from '@/api/content'

const route = useRoute()
const router = useRouter()
const message = useMessage()

const articleId = computed(() => {
  const id = route.params.id
  if (!id) return null
  const value = Array.isArray(id) ? id[0] : id
  return value ? Number(value) : null
})
const isEdit = computed(() => articleId.value !== null)
const loading = ref(false)
const saving = ref(false)
const categories = ref<CategoryVO[]>([])
const tags = ref<TagVO[]>([])

const categoryOptions = computed(() => categories.value.map((c) => ({ label: c.name, value: c.id })))
const tagOptions = computed(() => tags.value.map((t) => ({ label: t.name, value: t.id })))

const form = reactive<ArticlePayload>({
  title: '',
  subtitle: '',
  slug: '',
  cover: '',
  summary: '',
  content: '',
  categoryId: null,
  tagIds: [],
  status: 0,
  isTop: 0,
  isRecommend: 0,
  seoTitle: '',
  seoDescription: '',
  seoKeywords: '',
})

async function loadOptions() {
  try {
    const [categoryList, tagList] = await Promise.all([listCategories('ARTICLE'), listTags()])
    categories.value = categoryList
    tags.value = tagList
  } catch (e) {
    message.error((e as Error).message)
  }
}

async function loadArticle() {
  if (!articleId.value) return
  loading.value = true
  try {
    const article = await getArticle(articleId.value)
    Object.assign(form, {
      title: article.title,
      subtitle: article.subtitle,
      slug: article.slug,
      cover: article.cover,
      summary: article.summary,
      content: article.content || '',
      categoryId: article.categoryId ?? null,
      tagIds: (article.tags || []).map((tag) => tag.id),
      status: article.status,
      isTop: article.isTop,
      isRecommend: article.isRecommend,
      seoTitle: article.seoTitle,
      seoDescription: article.seoDescription,
      seoKeywords: article.seoKeywords,
    })
  } catch (e) {
    message.error((e as Error).message)
    await router.push({ name: 'articles' })
  } finally {
    loading.value = false
  }
}

function generateSlug() {
  const base = form.title
    .toLowerCase()
    .replace(/[^a-z0-9\s-]/g, '')
    .trim()
    .replace(/\s+/g, '-')
    .replace(/-+/g, '-')
  if (!base) {
    message.warning('标题中没有可用的英文字符，请手动填写 Slug 或留空由系统生成')
    return
  }
  form.slug = base
}

async function save(status: number) {
  if (!form.title.trim()) {
    message.error('请填写文章标题')
    return
  }
  saving.value = true
  try {
    const payload: ArticlePayload = {
      ...form,
      status,
      categoryId: form.categoryId ?? null,
      tagIds: form.tagIds ?? [],
    }
    if (articleId.value) {
      await updateArticle(articleId.value, payload)
    } else {
      await createArticle(payload)
    }
    message.success(status === 1 ? '文章已发布' : '文章已保存')
    await router.push({ name: 'articles' })
  } catch (e) {
    message.error((e as Error).message)
  } finally {
    saving.value = false
  }
}

onMounted(async () => {
  await loadOptions()
  await loadArticle()
})
</script>

<style scoped>
.head-row {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
}
.head-actions {
  display: flex;
  gap: 12px;
}
.edit-grid {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 340px;
  gap: 18px;
}
.title-input :deep(input) {
  font-size: 24px;
  font-weight: 600;
  height: 52px;
}
.sub-input {
  margin-top: 12px;
}
.summary-input {
  margin: 12px 0 18px;
}
.side {
  min-width: 0;
}
.slug-field {
  display: flex;
  gap: 8px;
  width: 100%;
}
.switch-row {
  display: flex;
  gap: 28px;
  font-size: 13px;
  color: var(--a-text-2);
}
.switch-row > div {
  display: flex;
  align-items: center;
  gap: 10px;
}
@media (max-width: 1200px) {
  .edit-grid {
    grid-template-columns: 1fr;
  }
}
</style>
