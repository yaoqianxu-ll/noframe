<template>
  <div>
    <div class="head-row">
      <div>
        <h1 class="page-title">前台导航</h1>
        <p class="page-desc">管理前台顶部导航：名称、跳转地址、图标、排序与显隐。本页只影响前台站点，后台侧边栏请前往「后台菜单」。</p>
      </div>
      <n-button type="primary" @click="openCreate">新建菜单</n-button>
    </div>

    <n-card>
      <n-spin :show="loading">
        <n-empty
          v-if="!loading && menus.length === 0"
          description="暂无导航菜单，点击右上角新建"
          style="padding: 60px 0"
        />
        <n-data-table
          v-else
          :columns="columns"
          :data="menus"
          :row-key="(row: NavMenuVO) => row.id"
          :bordered="false"
        />
      </n-spin>
    </n-card>

    <n-modal
      v-model:show="modalVisible"
      preset="card"
      :title="editingId ? '编辑菜单' : '新建菜单'"
      style="width: 560px"
    >
      <n-form label-placement="top" :model="form">
        <n-form-item label="菜单名称">
          <n-input v-model:value="form.label" maxlength="32" show-count placeholder="例如 Journal" />
        </n-form-item>
        <n-form-item label="跳转地址">
          <n-input v-model:value="form.path" maxlength="255" placeholder="/journal、https://... 或 mailto:..." />
        </n-form-item>
        <n-form-item label="导航图标">
          <n-select v-model:value="form.icon" :options="iconOptions" :render-label="renderIconLabel" />
        </n-form-item>
        <div class="form-row">
          <n-form-item label="排序值">
            <n-input-number v-model:value="form.sort" :min="1" style="width: 100%" />
          </n-form-item>
          <n-form-item label="前台展示">
            <n-switch :value="form.status === 1" @update:value="(value: boolean) => (form.status = value ? 1 : 0)" />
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
import { computed, h, onMounted, reactive, ref, type VNodeChild } from 'vue'
import {
  NButton,
  NCard,
  NDataTable,
  NEmpty,
  NForm,
  NFormItem,
  NIcon,
  NInput,
  NInputNumber,
  NModal,
  NPopconfirm,
  NSelect,
  NSpin,
  NSwitch,
  NTag,
  useMessage,
  type DataTableColumns,
  type SelectOption,
} from 'naive-ui'
import { Icon } from '@iconify/vue'
import {
  createNavMenu,
  deleteNavMenu,
  listNavMenus,
  sortNavMenus,
  updateNavMenu,
  updateNavMenuStatus,
  type NavMenuVO,
} from '@/api/site'
import { NAV_ICONS } from '@/constants/navIcons'

const message = useMessage()
const loading = ref(false)
const saving = ref(false)
const menus = ref<NavMenuVO[]>([])
const modalVisible = ref(false)
const editingId = ref<number | null>(null)

const form = reactive({ label: '', path: '', icon: '', sort: 1, status: 1 })

const carbonByValue = computed<Record<string, string>>(() =>
  Object.fromEntries(NAV_ICONS.map((item) => [item.value, item.carbon])),
)
const iconOptions = [
  { label: '不设置图标', value: '' },
  ...NAV_ICONS.map((item) => ({ label: item.label, value: item.value })),
]

function renderIconLabel(option: SelectOption): VNodeChild {
  const carbon = carbonByValue.value[String(option.value)]
  return h('div', { class: 'icon-option' }, [
    carbon ? h(Icon, { icon: carbon, width: 16 }) : h('span', { class: 'icon-placeholder' }, '—'),
    h('span', String(option.label ?? '')),
  ])
}

const columns = computed<DataTableColumns<NavMenuVO>>(() => [
  {
    title: '排序',
    key: 'sort',
    width: 96,
    render: (_row, index) =>
      h('div', { class: 'sort-actions' }, [
        h(
          NButton,
          {
            size: 'tiny',
            quaternary: true,
            disabled: index === 0,
            title: '上移',
            onClick: () => move(index, -1),
          },
          { default: () => h(NIcon, { size: 14 }, { default: () => h(Icon, { icon: 'carbon:chevron-up' }) }) },
        ),
        h(
          NButton,
          {
            size: 'tiny',
            quaternary: true,
            disabled: index === menus.value.length - 1,
            title: '下移',
            onClick: () => move(index, 1),
          },
          { default: () => h(NIcon, { size: 14 }, { default: () => h(Icon, { icon: 'carbon:chevron-down' }) }) },
        ),
      ]),
  },
  {
    title: '菜单名称',
    key: 'label',
    width: 180,
    render: (row) => h('span', { class: 'menu-label' }, row.label),
  },
  {
    title: '图标',
    key: 'icon',
    width: 180,
    render: (row) => {
      const carbon = carbonByValue.value[row.icon]
      return h('div', { class: 'icon-cell' }, [
        carbon ? h(Icon, { icon: carbon, width: 18 }) : h('span', { class: 'icon-empty' }, '—'),
        h('code', row.icon || '未设置'),
      ])
    },
  },
  {
    title: '跳转地址',
    key: 'path',
    render: (row) =>
      h('div', { class: 'path-cell' }, [
        h('code', row.path),
        row.path.startsWith('/')
          ? null
          : h(NTag, { size: 'tiny', bordered: false, type: 'info' }, { default: () => '外链' }),
      ]),
  },
  {
    title: '状态',
    key: 'status',
    width: 100,
    render: (row) =>
      h(NSwitch, {
        value: row.status === 1,
        size: 'small',
        'onUpdate:value': (value: boolean) => toggleStatus(row, value),
      }),
  },
  {
    title: '操作',
    key: 'actions',
    width: 150,
    render: (row) =>
      h('div', { class: 'row-actions' }, [
        h(NButton, { size: 'tiny', quaternary: true, onClick: () => openEdit(row) }, { default: () => '编辑' }),
        h(
          NPopconfirm,
          { onPositiveClick: () => remove(row) },
          {
            trigger: () => h(NButton, { size: 'tiny', quaternary: true, type: 'error' }, { default: () => '删除' }),
            default: () => '确定删除该导航菜单吗？',
          },
        ),
      ]),
  },
])

async function load() {
  loading.value = true
  try {
    menus.value = await listNavMenus()
  } catch (e) {
    message.error((e as Error).message)
  } finally {
    loading.value = false
  }
}

function openCreate() {
  editingId.value = null
  form.label = ''
  form.path = ''
  form.icon = ''
  form.sort = menus.value.length + 1
  form.status = 1
  modalVisible.value = true
}

function openEdit(row: NavMenuVO) {
  editingId.value = row.id
  form.label = row.label
  form.path = row.path
  form.icon = row.icon || ''
  form.sort = row.sort
  form.status = row.status
  modalVisible.value = true
}

async function save() {
  const label = form.label.trim()
  const path = form.path.trim()
  if (!label) {
    message.warning('请填写菜单名称')
    return
  }
  if (!/^(\/|https?:\/\/|mailto:)/.test(path)) {
    message.warning('跳转地址需以 /、http(s):// 或 mailto: 开头')
    return
  }
  saving.value = true
  try {
    const payload = { label, path, icon: form.icon, sort: form.sort, status: form.status }
    if (editingId.value) {
      await updateNavMenu(editingId.value, payload)
    } else {
      await createNavMenu(payload)
    }
    modalVisible.value = false
    message.success('菜单已保存，前台刷新即可生效')
    await load()
  } catch (e) {
    message.error((e as Error).message)
  } finally {
    saving.value = false
  }
}

async function toggleStatus(row: NavMenuVO, value: boolean) {
  try {
    await updateNavMenuStatus(row.id, value ? 1 : 0)
    row.status = value ? 1 : 0
  } catch (e) {
    message.error((e as Error).message)
  }
}

async function move(index: number, delta: number) {
  const target = index + delta
  if (target < 0 || target >= menus.value.length) return
  const ids = menus.value.map((item) => item.id)
  ;[ids[index], ids[target]] = [ids[target], ids[index]]
  try {
    await sortNavMenus(ids)
    await load()
  } catch (e) {
    message.error((e as Error).message)
  }
}

async function remove(row: NavMenuVO) {
  try {
    await deleteNavMenu(row.id)
    message.success('菜单已删除')
    await load()
  } catch (e) {
    message.error((e as Error).message)
  }
}

onMounted(load)
</script>

<style scoped>
.icon-option {
  display: flex;
  align-items: center;
  gap: 8px;
}
.icon-placeholder {
  width: 16px;
  text-align: center;
  color: var(--a-muted);
}
.sort-actions {
  display: flex;
  gap: 2px;
}
.icon-cell {
  display: flex;
  align-items: center;
  gap: 10px;
}
.icon-cell code,
.path-cell code {
  font-size: 12px;
  color: var(--a-muted);
}
.icon-empty {
  color: var(--a-muted);
}
.menu-label {
  font-weight: 600;
}
.path-cell {
  display: flex;
  align-items: center;
  gap: 8px;
}
.row-actions {
  display: flex;
  gap: 4px;
}
.form-row {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 16px;
}
.modal-footer {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
}
</style>
