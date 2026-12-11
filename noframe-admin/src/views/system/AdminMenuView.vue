<template>
  <div>
    <div class="head-row">
      <div>
        <h1 class="page-title">后台菜单</h1>
        <p class="page-desc">
          管理管理端左侧导航（与前台导航完全独立）。可配置分组、页面、图标、排序与显隐，保存后侧边栏立即刷新。
        </p>
      </div>
      <n-button type="primary" @click="openCreate(null)">新建菜单</n-button>
    </div>

    <n-card>
      <n-spin :show="loading">
        <n-empty
          v-if="!loading && menus.length === 0"
          description="暂无后台菜单，点击右上角新建"
          style="padding: 60px 0"
        />
        <n-data-table
          v-else
          :columns="columns"
          :data="menus"
          :row-key="(row: AdminMenuVO) => row.id"
          :bordered="false"
          default-expand-all
        />
      </n-spin>
    </n-card>

    <n-modal
      v-model:show="modalVisible"
      preset="card"
      :title="editingId ? '编辑后台菜单' : '新建后台菜单'"
      style="width: 600px"
    >
      <n-form label-placement="top" :model="form">
        <div class="form-row">
          <n-form-item label="菜单名称">
            <n-input v-model:value="form.label" maxlength="32" show-count placeholder="例如 文章管理" />
          </n-form-item>
          <n-form-item label="父级菜单">
            <n-select v-model:value="form.parentId" :options="parentOptions" :disabled="editingHasChildren" />
          </n-form-item>
        </div>
        <n-form-item label="跳转页面">
          <n-select
            v-model:value="form.routeName"
            :options="routeOptions"
            :disabled="editingHasChildren"
            filterable
            clearable
            placeholder="留空表示分组菜单（不跳转）"
          />
        </n-form-item>
        <n-form-item label="菜单图标">
          <div class="icon-field">
            <n-select
              v-model:value="form.icon"
              :options="iconOptions"
              :render-label="renderIconLabel"
              filterable
              tag
              clearable
              placeholder="选择或输入 Iconify 图标名，例如 carbon:blog"
            />
            <span class="icon-preview">
              <Icon v-if="form.icon" :icon="form.icon" width="20" />
            </span>
          </div>
        </n-form-item>
        <div class="form-row">
          <n-form-item label="排序值">
            <n-input-number v-model:value="form.sort" :min="1" style="width: 100%" />
          </n-form-item>
          <n-form-item label="侧边栏展示">
            <n-switch :value="form.status === 1" @update:value="(value: boolean) => (form.status = value ? 1 : 0)" />
          </n-form-item>
        </div>
        <p v-if="editingHasChildren" class="form-hint">该菜单包含子菜单，不能移动父级或设置跳转页面。</p>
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
import { useRouter } from 'vue-router'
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
  createAdminMenu,
  deleteAdminMenu,
  listAdminMenus,
  sortAdminMenus,
  updateAdminMenu,
  updateAdminMenuStatus,
  type AdminMenuVO,
} from '@/api/adminMenus'
import { ADMIN_MENU_ICONS } from '@/constants/adminMenuIcons'
import { useAdminMenuStore } from '@/stores/adminMenu'

const router = useRouter()
const message = useMessage()
const adminMenu = useAdminMenuStore()
const loading = ref(false)
const saving = ref(false)
const menus = ref<AdminMenuVO[]>([])
const modalVisible = ref(false)
const editingId = ref<number | null>(null)
const editingHasChildren = ref(false)

const form = reactive<{
  parentId: number
  label: string
  routeName: string | null
  icon: string | null
  sort: number
  status: number
}>({
  parentId: 0,
  label: '',
  routeName: null,
  icon: '',
  sort: 1,
  status: 1,
})

const iconOptions = ADMIN_MENU_ICONS.map((item) => ({ label: item.label, value: item.value }))

const routeOptions = computed(() => {
  const options = router
    .getRoutes()
    .filter((item) => typeof item.name === 'string' && item.meta?.title && !item.path.includes(':'))
    .map((item) => ({ label: `${String(item.meta.title)} · ${String(item.name)}`, value: String(item.name) }))
  return options.sort((a, b) => a.label.localeCompare(b.label))
})

const parentOptions = computed<SelectOption[]>(() => [
  { label: '顶级菜单', value: 0 },
  ...menus.value
    .filter((item) => !item.routeName && item.id !== editingId.value)
    .map((item) => ({ label: item.label, value: item.id })),
])

function renderIconLabel(option: SelectOption): VNodeChild {
  return h('div', { class: 'icon-option' }, [
    option.value ? h(Icon, { icon: String(option.value), width: 16 }) : null,
    h('span', String(option.label ?? '')),
  ])
}

const columns = computed<DataTableColumns<AdminMenuVO>>(() => [
  {
    title: '菜单名称',
    key: 'label',
    width: 220,
    render: (row) => h('span', { class: 'menu-label' }, row.label),
  },
  {
    title: '类型',
    key: 'type',
    width: 90,
    render: (row) =>
      h(
        NTag,
        { size: 'tiny', bordered: false, type: row.routeName ? 'info' : 'default' },
        { default: () => (row.routeName ? '页面' : '分组') },
      ),
  },
  {
    title: '路由标识',
    key: 'routeName',
    width: 180,
    render: (row) => h('code', { class: 'muted' }, row.routeName || '—'),
  },
  {
    title: '图标',
    key: 'icon',
    width: 200,
    render: (row) =>
      h('div', { class: 'icon-cell' }, [
        row.icon ? h(Icon, { icon: row.icon, width: 18 }) : h('span', { class: 'muted' }, '—'),
        h('code', { class: 'muted' }, row.icon || '未设置'),
      ]),
  },
  {
    title: '排序',
    key: 'sort',
    width: 96,
    render: (row) => {
      const siblings = siblingsOf(row)
      const position = siblings.findIndex((item) => item.id === row.id)
      return h('div', { class: 'sort-actions' }, [
        h(
          NButton,
          { size: 'tiny', quaternary: true, disabled: position <= 0, title: '上移', onClick: () => move(row, -1) },
          { default: () => h(NIcon, { size: 14 }, { default: () => h(Icon, { icon: 'carbon:chevron-up' }) }) },
        ),
        h(
          NButton,
          {
            size: 'tiny',
            quaternary: true,
            disabled: position < 0 || position === siblings.length - 1,
            title: '下移',
            onClick: () => move(row, 1),
          },
          { default: () => h(NIcon, { size: 14 }, { default: () => h(Icon, { icon: 'carbon:chevron-down' }) }) },
        ),
      ])
    },
  },
  {
    title: '状态',
    key: 'status',
    width: 100,
    render: (row) =>
      h(NSwitch, {
        value: row.status === 1,
        size: 'small',
        disabled: row.routeName === 'admin-menus',
        'onUpdate:value': (value: boolean) => toggleStatus(row, value),
      }),
  },
  {
    title: '操作',
    key: 'actions',
    width: 220,
    render: (row) =>
      h('div', { class: 'row-actions' }, [
        !row.routeName
          ? h(NButton, { size: 'tiny', quaternary: true, onClick: () => openCreate(row) }, { default: () => '新增子项' })
          : null,
        h(NButton, { size: 'tiny', quaternary: true, onClick: () => openEdit(row) }, { default: () => '编辑' }),
        h(
          NPopconfirm,
          { onPositiveClick: () => remove(row) },
          {
            trigger: () =>
              h(
                NButton,
                {
                  size: 'tiny',
                  quaternary: true,
                  type: 'error',
                  disabled: row.routeName === 'admin-menus',
                },
                { default: () => '删除' },
              ),
            default: () =>
              row.children?.length ? `该分组包含 ${row.children.length} 个子菜单，删除后一并移除，确定继续吗？` : '确定删除该菜单吗？',
          },
        ),
      ]),
  },
])

function siblingsOf(row: AdminMenuVO): AdminMenuVO[] {
  if (!row.parentId) return menus.value
  return menus.value.find((item) => item.id === row.parentId)?.children ?? []
}

async function load() {
  loading.value = true
  try {
    menus.value = await listAdminMenus()
  } catch (e) {
    message.error((e as Error).message)
  } finally {
    loading.value = false
  }
}

function openCreate(parent: AdminMenuVO | null) {
  editingId.value = null
  editingHasChildren.value = false
  form.parentId = parent?.id ?? 0
  form.label = ''
  form.routeName = null
  form.icon = ''
  form.sort = (parent ? parent.children.length : menus.value.length) + 1
  form.status = 1
  modalVisible.value = true
}

function openEdit(row: AdminMenuVO) {
  editingId.value = row.id
  editingHasChildren.value = !!row.children?.length
  form.parentId = row.parentId ?? 0
  form.label = row.label
  form.routeName = row.routeName
  form.icon = row.icon
  form.sort = row.sort
  form.status = row.status
  modalVisible.value = true
}

async function save() {
  const label = form.label.trim()
  if (!label) {
    message.warning('请填写菜单名称')
    return
  }
  if (form.parentId !== 0 && !form.routeName) {
    message.warning('子菜单需要选择跳转页面')
    return
  }
  if (editingHasChildren.value && form.routeName) {
    message.warning('包含子菜单的分组不能设置跳转页面')
    return
  }
  saving.value = true
  try {
    const payload = {
      parentId: form.parentId === 0 ? null : form.parentId,
      label,
      routeName: form.routeName || null,
      icon: form.icon || '',
      sort: form.sort,
      status: form.status,
    }
    if (editingId.value) {
      await updateAdminMenu(editingId.value, payload)
    } else {
      await createAdminMenu(payload)
    }
    modalVisible.value = false
    message.success('后台菜单已保存')
    await refresh()
  } catch (e) {
    message.error((e as Error).message)
  } finally {
    saving.value = false
  }
}

async function toggleStatus(row: AdminMenuVO, value: boolean) {
  try {
    await updateAdminMenuStatus(row.id, value ? 1 : 0)
    row.status = value ? 1 : 0
    await adminMenu.load(true)
  } catch (e) {
    message.error((e as Error).message)
  }
}

async function move(row: AdminMenuVO, delta: number) {
  const siblings = siblingsOf(row)
  const index = siblings.findIndex((item) => item.id === row.id)
  const target = index + delta
  if (index < 0 || target < 0 || target >= siblings.length) return
  const ids = siblings.map((item) => item.id)
  ;[ids[index], ids[target]] = [ids[target], ids[index]]
  try {
    await sortAdminMenus(ids)
    await refresh()
  } catch (e) {
    message.error((e as Error).message)
  }
}

async function remove(row: AdminMenuVO) {
  try {
    await deleteAdminMenu(row.id)
    message.success('菜单已删除')
    await refresh()
  } catch (e) {
    message.error((e as Error).message)
  }
}

async function refresh() {
  await load()
  await adminMenu.load(true)
}

onMounted(load)
</script>

<style scoped>
.icon-option {
  display: flex;
  align-items: center;
  gap: 8px;
}
.icon-field {
  display: flex;
  align-items: center;
  gap: 12px;
  width: 100%;
}
.icon-preview {
  display: grid;
  place-items: center;
  width: 34px;
  height: 34px;
  flex: none;
  border: 1px solid var(--a-border-soft);
  border-radius: 8px;
  color: var(--a-text);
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
.menu-label {
  font-weight: 600;
}
.muted {
  font-size: 12px;
  color: var(--a-muted);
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
.form-hint {
  margin: 0;
  font-size: 12px;
  color: var(--a-muted);
}
.modal-footer {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
}
</style>
