<template>
  <div>
    <div class="head-row">
      <div>
        <h1 class="page-title">相册管理</h1>
        <p class="page-desc">管理相册与照片，设置封面、排序与展示状态。</p>
      </div>
      <n-button type="primary" @click="openCreate">新建相册</n-button>
    </div>

    <n-card>
      <n-data-table
        :columns="columns"
        :data="rows"
        :loading="loading"
        :bordered="false"
        :row-key="(row: AdminAlbumVO) => row.id"
      />
    </n-card>

    <!-- 相册编辑 -->
    <n-modal
      v-model:show="modalVisible"
      preset="card"
      :title="editingId ? '编辑相册' : '新建相册'"
      style="width: 560px"
    >
      <n-form label-placement="top">
        <n-form-item label="相册名称">
          <n-input v-model:value="form.title" maxlength="128" placeholder="例如：城市漫步" />
        </n-form-item>
        <n-form-item label="Slug">
          <n-input v-model:value="form.slug" maxlength="128" placeholder="留空将根据名称自动生成" />
        </n-form-item>
        <n-form-item label="简介">
          <n-input
            v-model:value="form.description"
            type="textarea"
            maxlength="500"
            show-count
            :autosize="{ minRows: 2, maxRows: 4 }"
          />
        </n-form-item>
        <n-form-item label="封面">
          <ImageUploader v-model="form.cover" category="article" business="album-cover" />
        </n-form-item>
        <div class="row-2">
          <n-form-item label="排序">
            <n-input-number v-model:value="form.sort" :min="0" style="width: 100%" />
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

    <!-- 照片管理 -->
    <n-drawer v-model:show="drawerVisible" :width="760" placement="right">
      <n-drawer-content :title="activeAlbum ? `管理照片 · ${activeAlbum.title}` : '管理照片'" closable>
        <div class="photo-add">
          <div class="add-row">
            <ImageUploader v-model="photoForm.url" category="article" business="album-photo" />
          </div>
          <div class="add-row">
            <n-input v-model:value="photoForm.caption" maxlength="255" placeholder="照片说明（可选）" />
            <n-input-number v-model:value="photoForm.sort" :min="0" placeholder="排序" style="width: 120px" />
            <n-button type="primary" :loading="addingPhoto" :disabled="!photoForm.url" @click="addPhoto">
              添加
            </n-button>
          </div>
        </div>

        <div v-if="photosLoading" class="state-text">照片加载中…</div>
        <n-empty v-else-if="photos.length === 0" description="还没有照片，先添加一张吧" style="padding: 48px 0" />
        <div v-else class="photo-grid">
          <div v-for="photo in photos" :key="photo.id" class="photo-card">
            <div class="photo-thumb">
              <img :src="photo.url" :alt="photo.caption || '照片'" />
            </div>
            <div class="photo-meta">
              <span class="photo-caption">{{ photo.caption || '无说明' }}</span>
              <span class="photo-sort">排序 {{ photo.sort }}</span>
            </div>
            <div class="photo-actions">
              <n-button size="tiny" quaternary @click="openEditPhoto(photo)">编辑</n-button>
              <n-popconfirm @positive-click="removePhoto(photo)">
                <template #trigger>
                  <n-button size="tiny" quaternary type="error">删除</n-button>
                </template>
                确定删除这张照片吗？
              </n-popconfirm>
            </div>
          </div>
        </div>
      </n-drawer-content>
    </n-drawer>

    <!-- 单张照片编辑 -->
    <n-modal v-model:show="photoModalVisible" preset="card" title="编辑照片" style="width: 480px">
      <n-form label-placement="top">
        <n-form-item label="照片">
          <ImageUploader v-model="photoEditForm.url" category="article" business="album-photo" />
        </n-form-item>
        <n-form-item label="说明">
          <n-input v-model:value="photoEditForm.caption" maxlength="255" placeholder="照片说明" />
        </n-form-item>
        <n-form-item label="排序">
          <n-input-number v-model:value="photoEditForm.sort" :min="0" style="width: 100%" />
        </n-form-item>
      </n-form>
      <template #footer>
        <div class="modal-footer">
          <n-button @click="photoModalVisible = false">取消</n-button>
          <n-button type="primary" :loading="savingPhoto" @click="savePhoto">保存</n-button>
        </div>
      </template>
    </n-modal>
  </div>
</template>

<script setup lang="ts">
import { h, onMounted, reactive, ref } from 'vue'
import {
  NButton,
  NCard,
  NDataTable,
  NDrawer,
  NDrawerContent,
  NEmpty,
  NForm,
  NFormItem,
  NImage,
  NInput,
  NInputNumber,
  NModal,
  NPopconfirm,
  NSwitch,
  NTag,
  useMessage,
  type DataTableColumns,
} from 'naive-ui'
import ImageUploader from '@/components/ImageUploader.vue'
import {
  addAlbumPhoto,
  createAlbum,
  deleteAlbum,
  deleteAlbumPhoto,
  getAlbumDetail,
  listAlbums,
  updateAlbum,
  updateAlbumPhoto,
  type AdminAlbumVO,
  type PhotoVO,
} from '@/api/albums'

const message = useMessage()
const loading = ref(false)
const saving = ref(false)
const rows = ref<AdminAlbumVO[]>([])

const modalVisible = ref(false)
const editingId = ref<number | null>(null)
const form = reactive({
  title: '',
  slug: '',
  description: '',
  cover: '',
  sort: 0,
  status: 1,
})

// 照片管理
const drawerVisible = ref(false)
const activeAlbum = ref<AdminAlbumVO | null>(null)
const photos = ref<PhotoVO[]>([])
const photosLoading = ref(false)
const addingPhoto = ref(false)
const photoForm = reactive<{ url: string; caption: string; sort: number | null }>({
  url: '',
  caption: '',
  sort: null,
})

const photoModalVisible = ref(false)
const editingPhotoId = ref<number | null>(null)
const savingPhoto = ref(false)
const photoEditForm = reactive<{ url: string; caption: string; sort: number | null }>({
  url: '',
  caption: '',
  sort: 0,
})

function formatTime(value?: string | null) {
  if (!value) return '—'
  return value.replace('T', ' ').slice(0, 16)
}

async function load() {
  loading.value = true
  try {
    rows.value = await listAlbums()
  } catch (e) {
    message.error((e as Error).message)
  } finally {
    loading.value = false
  }
}

function openCreate() {
  editingId.value = null
  Object.assign(form, { title: '', slug: '', description: '', cover: '', sort: 0, status: 1 })
  modalVisible.value = true
}

function openEdit(row: AdminAlbumVO) {
  editingId.value = row.id
  Object.assign(form, {
    title: row.title,
    slug: row.slug,
    description: row.description,
    cover: row.cover,
    sort: row.sort,
    status: row.status,
  })
  modalVisible.value = true
}

async function save() {
  if (!form.title.trim()) {
    message.error('请填写相册名称')
    return
  }
  saving.value = true
  try {
    if (editingId.value) {
      await updateAlbum(editingId.value, { ...form })
    } else {
      await createAlbum({ ...form })
    }
    message.success('相册已保存')
    modalVisible.value = false
    await load()
  } catch (e) {
    message.error((e as Error).message)
  } finally {
    saving.value = false
  }
}

async function remove(row: AdminAlbumVO) {
  try {
    await deleteAlbum(row.id)
    message.success('相册已删除')
    await load()
  } catch (e) {
    message.error((e as Error).message)
  }
}

async function loadPhotos(albumId: number) {
  photosLoading.value = true
  try {
    const detail = await getAlbumDetail(albumId)
    photos.value = detail.photos
  } catch (e) {
    message.error((e as Error).message)
    photos.value = []
  } finally {
    photosLoading.value = false
  }
}

async function openPhotos(row: AdminAlbumVO) {
  activeAlbum.value = row
  photos.value = []
  Object.assign(photoForm, { url: '', caption: '', sort: null })
  drawerVisible.value = true
  await loadPhotos(row.id)
}

async function addPhoto() {
  if (!activeAlbum.value || !photoForm.url.trim()) return
  addingPhoto.value = true
  try {
    await addAlbumPhoto(activeAlbum.value.id, {
      url: photoForm.url.trim(),
      caption: photoForm.caption,
      sort: photoForm.sort,
    })
    message.success('照片已添加')
    Object.assign(photoForm, { url: '', caption: '', sort: null })
    await loadPhotos(activeAlbum.value.id)
    await load()
  } catch (e) {
    message.error((e as Error).message)
  } finally {
    addingPhoto.value = false
  }
}

function openEditPhoto(photo: PhotoVO) {
  editingPhotoId.value = photo.id
  Object.assign(photoEditForm, { url: photo.url, caption: photo.caption, sort: photo.sort })
  photoModalVisible.value = true
}

async function savePhoto() {
  if (!activeAlbum.value || editingPhotoId.value == null) return
  if (!photoEditForm.url.trim()) {
    message.error('照片地址不能为空')
    return
  }
  savingPhoto.value = true
  try {
    await updateAlbumPhoto(activeAlbum.value.id, editingPhotoId.value, {
      url: photoEditForm.url.trim(),
      caption: photoEditForm.caption,
      sort: photoEditForm.sort,
    })
    message.success('照片已保存')
    photoModalVisible.value = false
    await loadPhotos(activeAlbum.value.id)
  } catch (e) {
    message.error((e as Error).message)
  } finally {
    savingPhoto.value = false
  }
}

async function removePhoto(photo: PhotoVO) {
  if (!activeAlbum.value) return
  try {
    await deleteAlbumPhoto(activeAlbum.value.id, photo.id)
    message.success('照片已删除')
    await loadPhotos(activeAlbum.value.id)
    await load()
  } catch (e) {
    message.error((e as Error).message)
  }
}

const columns: DataTableColumns<AdminAlbumVO> = [
  { title: 'ID', key: 'id', width: 70 },
  {
    title: '相册',
    key: 'title',
    width: 220,
    render: (row) =>
      h('div', { class: 'name-cell' }, [
        h('div', { class: 'name-title' }, row.title),
        h('div', { class: 'name-slug' }, `/${row.slug}`),
      ]),
  },
  {
    title: '封面',
    key: 'cover',
    width: 90,
    render: (row) =>
      row.cover
        ? h(NImage, {
            src: row.cover,
            width: 52,
            height: 38,
            objectFit: 'cover',
            style: 'border-radius: 4px',
          })
        : h('span', { style: 'color:#999' }, '—'),
  },
  { title: '照片数', key: 'photoCount', width: 90 },
  { title: '排序', key: 'sort', width: 80 },
  {
    title: '状态',
    key: 'status',
    width: 90,
    render: (row) =>
      h(
        NTag,
        { size: 'small', bordered: false, type: row.status === 1 ? 'success' : 'default' },
        { default: () => (row.status === 1 ? '展示' : '隐藏') },
      ),
  },
  {
    title: '创建时间',
    key: 'createTime',
    width: 150,
    render: (row) => formatTime(row.createTime),
  },
  {
    title: '操作',
    key: 'actions',
    width: 200,
    render: (row) =>
      h('div', { style: 'display:flex;gap:4px;flex-wrap:wrap' }, [
        h(NButton, { size: 'tiny', quaternary: true, type: 'primary', onClick: () => openEdit(row) }, {
          default: () => '编辑',
        }),
        h(NButton, { size: 'tiny', quaternary: true, onClick: () => openPhotos(row) }, {
          default: () => '管理照片',
        }),
        h(NPopconfirm, { onPositiveClick: () => remove(row) }, {
          trigger: () => h(NButton, { size: 'tiny', quaternary: true, type: 'error' }, { default: () => '删除' }),
          default: () => '确定删除该相册及其全部照片？',
        }),
      ]),
  },
]

onMounted(load)
</script>

<style scoped>
.head-row {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  margin-bottom: 16px;
}
.row-2 {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 16px;
}
.modal-footer {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
}
:deep(.name-cell) {
  line-height: 1.3;
}
:deep(.name-title) {
  font-weight: 600;
}
:deep(.name-slug) {
  font-size: 12px;
  color: #999;
}
.photo-add {
  padding: 14px;
  margin-bottom: 18px;
  border: 1px solid #eee;
  border-radius: 8px;
  background: #fafafa;
}
.add-row {
  display: flex;
  align-items: center;
  gap: 10px;
}
.add-row + .add-row {
  margin-top: 10px;
}
.state-text {
  padding: 40px 0;
  text-align: center;
  color: #999;
}
.photo-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(200px, 1fr));
  gap: 14px;
}
.photo-card {
  border: 1px solid #eee;
  border-radius: 8px;
  overflow: hidden;
  background: #fff;
}
.photo-thumb {
  aspect-ratio: 4 / 3;
  background: #f2f2f2;
  overflow: hidden;
}
.photo-thumb img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.photo-meta {
  display: flex;
  flex-direction: column;
  gap: 2px;
  padding: 8px 10px 4px;
}
.photo-caption {
  font-size: 13px;
  color: #333;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.photo-sort {
  font-size: 11px;
  color: #999;
}
.photo-actions {
  display: flex;
  gap: 4px;
  padding: 0 8px 8px;
}
</style>
