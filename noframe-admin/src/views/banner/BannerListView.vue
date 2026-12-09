<template>
  <div>
    <div class="head-row">
      <div>
        <h1 class="page-title">Banner 管理</h1>
        <p class="page-desc">拖拽卡片调整展示顺序，配置定时上下线与点击统计。</p>
      </div>
      <n-button type="primary" @click="openCreate">新建 Banner</n-button>
    </div>

    <n-card>
      <div class="toolbar">
        <n-select
          v-model:value="filters.position"
          :options="positionOptions"
          placeholder="全部位置"
          clearable
          style="width: 160px"
          @update:value="load"
        />
        <n-select
          v-model:value="filters.status"
          :options="[{ label: '启用', value: 1 }, { label: '禁用', value: 0 }]"
          placeholder="全部状态"
          clearable
          style="width: 140px"
          @update:value="load"
        />
        <n-button quaternary @click="load">刷新</n-button>
        <span class="hint">共 {{ banners.length }} 条</span>
      </div>

      <n-empty v-if="!loading && banners.length === 0" description="暂无 Banner，点击右上角新建" style="padding: 60px 0" />

      <div class="banner-grid">
        <div
          v-for="(banner, index) in banners"
          :key="banner.id"
          class="banner-card"
          :class="{ dragging: dragIndex === index }"
          draggable="true"
          @dragstart="onDragStart(index)"
          @dragover.prevent="onDragOver(index)"
          @dragend="onDragEnd"
        >
          <div class="thumb" :style="banner.imageUrl ? { backgroundImage: `url(${banner.imageUrl})` } : {}">
            <div class="thumb-mask" />
            <span class="drag-handle" title="拖拽排序">⠿</span>
            <n-tag class="status-tag" size="small" :type="banner.status ? 'success' : 'default'" :bordered="false">
              {{ banner.status ? '展示中' : '已停用' }}
            </n-tag>
            <span class="click-info">点击 {{ banner.clickCount }}</span>
          </div>
          <div class="card-body">
            <h3>{{ banner.title }}</h3>
            <p>{{ banner.subtitle || '—' }}</p>
            <div class="meta">
              <span>{{ banner.position }}</span>
              <span>排序 {{ banner.sort }}</span>
            </div>
            <div class="time-info">
              {{ banner.startTime || '立即开始' }} ~ {{ banner.endTime || '长期' }}
            </div>
            <div class="card-actions">
              <n-switch
                :value="banner.status === 1"
                size="small"
                @update:value="(value: boolean) => toggleStatus(banner, value)"
              />
              <n-button size="tiny" quaternary @click="openEdit(banner)">编辑</n-button>
              <n-popconfirm @positive-click="remove(banner)">
                <template #trigger>
                  <n-button size="tiny" quaternary type="error">删除</n-button>
                </template>
                确定删除这个 Banner 吗？
              </n-popconfirm>
              <span class="link-preview">{{ banner.linkUrl || '无跳转' }}</span>
            </div>
          </div>
        </div>
      </div>
    </n-card>

    <n-modal v-model:show="modalVisible" preset="card" :title="editingId ? '编辑 Banner' : '新建 Banner'" style="width: 620px">
      <n-form label-placement="top" :model="form">
        <div class="form-grid">
          <n-form-item label="标题">
            <n-input v-model:value="form.title" maxlength="128" placeholder="Banner 标题" />
          </n-form-item>
          <n-form-item label="副标题">
            <n-input v-model:value="form.subtitle" maxlength="255" placeholder="Banner 副标题" />
          </n-form-item>
          <n-form-item label="PC 图片" class="span-2">
            <div class="image-field">
              <n-input v-model:value="form.imageUrl" placeholder="图片地址" />
              <n-button size="small" :loading="uploading === 'pc'" @click="uploadImage('pc')">上传</n-button>
              <n-image v-if="form.imageUrl" :src="form.imageUrl" width="54" height="36" object-fit="cover" class="preview" />
            </div>
          </n-form-item>
          <n-form-item label="移动端图片" class="span-2">
            <div class="image-field">
              <n-input v-model:value="form.mobileImageUrl" placeholder="移动端图片地址（可选）" />
              <n-button size="small" :loading="uploading === 'mobile'" @click="uploadImage('mobile')">上传</n-button>
              <n-image v-if="form.mobileImageUrl" :src="form.mobileImageUrl" width="36" height="48" object-fit="cover" class="preview" />
            </div>
          </n-form-item>
          <n-form-item label="跳转地址">
            <n-input v-model:value="form.linkUrl" placeholder="/journal 或 https://..." />
          </n-form-item>
          <n-form-item label="跳转方式">
            <n-select v-model:value="form.linkTarget" :options="[{ label: '当前窗口', value: '_self' }, { label: '新窗口', value: '_blank' }]" />
          </n-form-item>
          <n-form-item label="展示位置">
            <n-select v-model:value="form.position" :options="positionOptions" />
          </n-form-item>
          <n-form-item label="排序值">
            <n-input-number v-model:value="form.sort" style="width: 100%" :min="0" />
          </n-form-item>
          <n-form-item label="展示时间" class="span-2">
            <n-date-picker v-model:value="dateRange" type="datetimerange" clearable style="width: 100%" />
          </n-form-item>
          <n-form-item label="状态">
            <n-switch :value="form.status === 1" @update:value="(v: boolean) => (form.status = v ? 1 : 0)" />
          </n-form-item>
        </div>
      </n-form>
      <template #footer>
        <div class="modal-footer">
          <n-button @click="modalVisible = false">取消</n-button>
          <n-button type="primary" :loading="saving" @click="save">保存</n-button>
        </div>
      </template>
    </n-modal>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import {
  NButton,
  NCard,
  NDatePicker,
  NEmpty,
  NForm,
  NFormItem,
  NImage,
  NInput,
  NInputNumber,
  NModal,
  NPopconfirm,
  NSelect,
  NSwitch,
  NTag,
  useMessage,
} from 'naive-ui'
import {
  createBanner,
  deleteBanner,
  pageBanners,
  sortBanners,
  updateBanner,
  updateBannerStatus,
  type BannerPayload,
  type BannerVO,
} from '@/api/site'
import { uploadFile } from '@/api/files'

const message = useMessage()
const loading = ref(false)
const banners = ref<BannerVO[]>([])
const filters = reactive<{ position: string | null; status: number | null }>({ position: null, status: null })

const positionOptions = [
  { label: '首页 home', value: 'home' },
  { label: '文章页 journal', value: 'journal' },
  { label: '作品页 works', value: 'works' },
  { label: '实验室 lab', value: 'lab' },
  { label: '笔记页 notes', value: 'notes' },
]

async function load() {
  loading.value = true
  try {
    const data = await pageBanners({
      page: 1,
      pageSize: 100,
      position: filters.position || undefined,
      status: filters.status,
    })
    banners.value = data.records
  } catch (e) {
    message.error((e as Error).message)
  } finally {
    loading.value = false
  }
}

/* ---------------- 拖拽排序 ---------------- */
const dragIndex = ref(-1)

function onDragStart(index: number) {
  dragIndex.value = index
}

function onDragOver(index: number) {
  if (dragIndex.value < 0 || dragIndex.value === index) return
  const item = banners.value.splice(dragIndex.value, 1)[0]
  banners.value.splice(index, 0, item)
  dragIndex.value = index
}

async function onDragEnd() {
  dragIndex.value = -1
  try {
    await sortBanners(banners.value.map((item) => item.id))
    banners.value.forEach((item, index) => (item.sort = index + 1))
    message.success('排序已保存')
  } catch (e) {
    message.error((e as Error).message)
    await load()
  }
}

async function toggleStatus(banner: BannerVO, value: boolean) {
  try {
    await updateBannerStatus(banner.id, value ? 1 : 0)
    banner.status = value ? 1 : 0
    message.success(value ? 'Banner 已启用' : 'Banner 已停用')
  } catch (e) {
    message.error((e as Error).message)
  }
}

async function remove(banner: BannerVO) {
  try {
    await deleteBanner(banner.id)
    message.success('Banner 已删除')
    await load()
  } catch (e) {
    message.error((e as Error).message)
  }
}

/* ---------------- 编辑 ---------------- */
const modalVisible = ref(false)
const editingId = ref<number | null>(null)
const saving = ref(false)
const uploading = ref('')
const dateRange = ref<[number, number] | null>(null)

const form = reactive<BannerPayload>({
  title: '',
  subtitle: '',
  imageUrl: '',
  mobileImageUrl: '',
  linkUrl: '',
  linkTarget: '_self',
  position: 'home',
  sort: 0,
  status: 0,
})

function resetForm() {
  Object.assign(form, {
    title: '',
    subtitle: '',
    imageUrl: '',
    mobileImageUrl: '',
    linkUrl: '',
    linkTarget: '_self',
    position: 'home',
    sort: 0,
    status: 0,
  })
  dateRange.value = null
}

function openCreate() {
  editingId.value = null
  resetForm()
  modalVisible.value = true
}

function parseDateTime(value?: string | null): number | null {
  if (!value) return null
  const time = new Date(value.replace(' ', 'T')).getTime()
  return Number.isNaN(time) ? null : time
}

function openEdit(banner: BannerVO) {
  editingId.value = banner.id
  Object.assign(form, {
    title: banner.title,
    subtitle: banner.subtitle,
    imageUrl: banner.imageUrl,
    mobileImageUrl: banner.mobileImageUrl,
    linkUrl: banner.linkUrl,
    linkTarget: banner.linkTarget,
    position: banner.position,
    sort: banner.sort,
    status: banner.status,
  })
  const start = parseDateTime(banner.startTime)
  const end = parseDateTime(banner.endTime)
  dateRange.value = start && end ? [start, end] : null
  modalVisible.value = true
}

function formatDateTime(timestamp: number): string {
  const d = new Date(timestamp)
  const pad = (n: number) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}:${pad(d.getSeconds())}`
}

async function save() {
  if (!form.title.trim()) {
    message.error('请填写标题')
    return
  }
  if (!form.position) {
    message.error('请选择展示位置')
    return
  }
  const payload: BannerPayload = {
    ...form,
    startTime: dateRange.value ? formatDateTime(dateRange.value[0]) : null,
    endTime: dateRange.value ? formatDateTime(dateRange.value[1]) : null,
  }
  saving.value = true
  try {
    if (editingId.value) {
      await updateBanner(editingId.value, payload)
      message.success('Banner 已更新')
    } else {
      await createBanner(payload)
      message.success('Banner 已创建')
    }
    modalVisible.value = false
    await load()
  } catch (e) {
    message.error((e as Error).message)
  } finally {
    saving.value = false
  }
}

function uploadImage(target: 'pc' | 'mobile') {
  const input = document.createElement('input')
  input.type = 'file'
  input.accept = 'image/*'
  input.onchange = async () => {
    const file = input.files?.[0]
    if (!file) return
    uploading.value = target
    try {
      const result = await uploadFile(file, 'banner', 'banner')
      if (target === 'pc') form.imageUrl = result.url
      else form.mobileImageUrl = result.url
      message.success('图片上传成功')
    } catch (e) {
      message.error((e as Error).message)
    } finally {
      uploading.value = ''
    }
  }
  input.click()
}

onMounted(load)
</script>

<style scoped>
.head-row {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
}
.toolbar {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 18px;
}
.hint {
  margin-left: auto;
  color: var(--a-muted);
  font-size: 12px;
}
.banner-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(300px, 1fr));
  gap: 18px;
}
.banner-card {
  border: 1px solid var(--a-border);
  border-radius: 12px;
  overflow: hidden;
  background: var(--a-panel);
  cursor: grab;
  transition: border-color 0.2s, opacity 0.2s, transform 0.2s;
}
.banner-card:hover {
  border-color: var(--a-border-3);
}
.banner-card.dragging {
  opacity: 0.55;
  border-color: var(--a-primary);
  transform: scale(0.99);
}
.thumb {
  position: relative;
  height: 150px;
  background: linear-gradient(135deg, var(--a-panel-3), var(--a-panel-3)) center/cover no-repeat;
}
.thumb-mask {
  position: absolute;
  inset: 0;
  background: linear-gradient(180deg, rgba(0, 0, 0, 0.1), rgba(0, 0, 0, 0.55));
}
.drag-handle {
  position: absolute;
  top: 10px;
  left: 12px;
  color: rgba(255, 255, 255, 0.7);
  font-size: 18px;
  letter-spacing: -2px;
}
.status-tag {
  position: absolute;
  top: 10px;
  right: 12px;
}
.click-info {
  position: absolute;
  bottom: 10px;
  right: 12px;
  font-size: 11px;
  color: rgba(255, 255, 255, 0.75);
}
.card-body {
  padding: 14px 16px 16px;
}
.card-body h3 {
  margin: 0 0 4px;
  font-size: 15px;
  color: var(--a-text);
}
.card-body p {
  margin: 0 0 10px;
  font-size: 12px;
  color: var(--a-muted);
}
.meta {
  display: flex;
  gap: 14px;
  font-size: 11px;
  color: var(--a-muted-2);
}
.time-info {
  margin-top: 4px;
  font-size: 10px;
  color: var(--a-muted-3);
}
.card-actions {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-top: 12px;
  padding-top: 12px;
  border-top: 1px solid var(--a-border-soft);
}
.link-preview {
  margin-left: auto;
  max-width: 120px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: 10px;
  color: var(--a-muted-3);
}
.form-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 0 18px;
}
.span-2 {
  grid-column: span 2;
}
.image-field {
  display: flex;
  align-items: center;
  gap: 8px;
  width: 100%;
}
.preview {
  border-radius: 6px;
  flex: none;
}
.modal-footer {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
}
</style>
