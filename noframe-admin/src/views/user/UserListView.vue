<template>
  <div>
    <h1 class="page-title">用户管理</h1>
    <p class="page-desc">管理注册用户的账号状态与角色权限。</p>

    <n-card>
      <div class="toolbar">
        <n-input
          v-model:value="filters.keyword"
          placeholder="搜索邮箱 / 昵称"
          clearable
          style="width: 240px"
          @keyup.enter="load(1)"
          @clear="load(1)"
        />
        <n-select
          v-model:value="filters.status"
          :options="statusOptions"
          placeholder="全部状态"
          clearable
          style="width: 140px"
          @update:value="load(1)"
        />
        <n-button type="primary" ghost @click="load(1)">查询</n-button>
        <span class="total">共 {{ total }} 位用户</span>
      </div>

      <n-data-table
        remote
        :columns="columns"
        :data="rows"
        :loading="loading"
        :pagination="pagination"
        :bordered="false"
        :row-key="(row: UserVO) => row.id"
        style="margin-top: 16px"
      />
    </n-card>

    <n-modal v-model:show="roleModalVisible" preset="card" title="调整用户角色" style="width: 440px">
      <div v-if="selectedUser" class="role-body">
        <p class="role-user">{{ selectedUser.nickname }} <span>{{ selectedUser.email }}</span></p>
        <n-select v-model:value="selectedRole" :options="roleOptions" />
        <p class="role-tip">角色变更后该用户的登录态会被注销，需要重新登录。</p>
      </div>
      <template #footer>
        <div class="role-footer">
          <n-button @click="roleModalVisible = false">取消</n-button>
          <n-button type="primary" :loading="savingRole" @click="saveRole">保存</n-button>
        </div>
      </template>
    </n-modal>
  </div>
</template>

<script setup lang="ts">
import { h, onMounted, reactive, ref } from 'vue'
import {
  NAvatar,
  NButton,
  NCard,
  NDataTable,
  NModal,
  NSelect,
  NTag,
  NSwitch,
  NInput,
  useMessage,
  type DataTableColumns,
  type PaginationProps,
} from 'naive-ui'
import { pageUsers, updateUserRole, updateUserStatus, type UserVO } from '@/api/auth'
import { useAdminAuthStore } from '@/stores/auth'

const message = useMessage()
const auth = useAdminAuthStore()
const loading = ref(false)
const rows = ref<UserVO[]>([])
const total = ref(0)
const filters = reactive<{ keyword: string; status: number | null }>({ keyword: '', status: null })

const statusOptions = [
  { label: '正常', value: 1 },
  { label: '禁用', value: 0 },
]

const pagination = reactive<PaginationProps>({
  page: 1,
  pageSize: 10,
  itemCount: 0,
  showSizePicker: true,
  pageSizes: [10, 20, 50],
  prefix: ({ itemCount }) => `共 ${itemCount} 条`,
  onChange: (page: number) => {
    pagination.page = page
    load()
  },
  onUpdatePageSize: (pageSize: number) => {
    pagination.pageSize = pageSize
    pagination.page = 1
    load()
  },
})

const roleOptions = [
  { label: '普通用户 USER', value: 'USER' },
  { label: '管理员 ADMIN', value: 'ADMIN' },
  { label: '超级管理员 SUPER_ADMIN', value: 'SUPER_ADMIN' },
  { label: '只读管理员 READONLY', value: 'READONLY' },
]

async function load(page?: number) {
  if (page) pagination.page = page
  loading.value = true
  try {
    const data = await pageUsers({
      page: pagination.page,
      pageSize: pagination.pageSize,
      keyword: filters.keyword || undefined,
      status: filters.status,
    })
    rows.value = data.records
    total.value = data.total
    pagination.itemCount = data.total
  } catch (e) {
    message.error((e as Error).message)
  } finally {
    loading.value = false
  }
}

async function changeStatus(row: UserVO, status: number) {
  try {
    await updateUserStatus(row.id, status)
    row.status = status
    message.success(status === 1 ? '用户已启用' : '用户已禁用')
  } catch (e) {
    message.error((e as Error).message)
    await load()
  }
}

const roleModalVisible = ref(false)
const selectedUser = ref<UserVO | null>(null)
const selectedRole = ref('USER')
const savingRole = ref(false)

function openRoleModal(row: UserVO) {
  selectedUser.value = row
  selectedRole.value = row.roles?.[0] || 'USER'
  roleModalVisible.value = true
}

async function saveRole() {
  if (!selectedUser.value) return
  savingRole.value = true
  try {
    await updateUserRole(selectedUser.value.id, selectedRole.value)
    message.success('角色已更新')
    roleModalVisible.value = false
    await load()
  } catch (e) {
    message.error((e as Error).message)
  } finally {
    savingRole.value = false
  }
}

function renderUserAvatar(row: UserVO) {
  const initial = row.nickname?.slice(0, 1)?.toUpperCase() || 'U'
  if (!row.avatar) {
    return h(NAvatar, {
      round: true,
      size: 32,
      color: 'rgba(159, 232, 112, 0.14)',
      style: 'color: var(--a-primary); font-weight: 700; flex: none',
    }, { default: () => initial })
  }
  return h(NAvatar, {
    round: true,
    size: 32,
    src: row.avatar,
    renderFallback: () => h('span', initial),
    color: 'rgba(159, 232, 112, 0.14)',
    style: 'color: var(--a-primary); font-weight: 700; flex: none',
  })
}

const columns: DataTableColumns<UserVO> = [
  { title: 'ID', key: 'id', width: 70 },
  {
    title: '用户',
    key: 'nickname',
    render: (row) =>
      h('div', { style: 'display:flex;align-items:center;gap:10px' }, [
        renderUserAvatar(row),
        h('div', {}, [
          h('div', { style: 'font-size:13px;color:var(--a-text)' }, row.nickname || '-'),
          h('div', { style: 'font-size:11px;color:var(--a-muted)' }, row.email),
        ]),
      ]),
  },
  {
    title: '角色',
    key: 'roles',
    width: 160,
    render: (row) =>
      h('div', { style: 'display:flex;gap:4px;flex-wrap:wrap' },
        (row.roles || []).map((role) =>
          h(NTag, {
            size: 'small',
            type: role === 'SUPER_ADMIN' ? 'error' : role === 'ADMIN' ? 'warning' : role === 'READONLY' ? 'info' : 'default',
            bordered: false,
          }, { default: () => role }),
        ),
      ),
  },
  {
    title: '状态',
    key: 'status',
    width: 100,
    render: (row) =>
      h(NSwitch, {
        value: row.status === 1,
        size: 'small',
        'onUpdate:value': (value: boolean) => changeStatus(row, value ? 1 : 0),
      }),
  },
  { title: '最后登录', key: 'lastLoginTime', width: 170, render: (row) => row.lastLoginTime || '—' },
  { title: '注册时间', key: 'createTime', width: 170, render: (row) => row.createTime || '—' },
  {
    title: '操作',
    key: 'actions',
    width: 120,
    render: (row) => {
      if (!auth.isSuperAdmin) return h('span', { style: 'color:var(--a-muted-2);font-size:12px' }, '—')
      return h(NButton, { size: 'small', quaternary: true, type: 'primary', onClick: () => openRoleModal(row) }, { default: () => '调整角色' })
    },
  },
]

onMounted(() => load())
</script>

<style scoped>
.toolbar {
  display: flex;
  align-items: center;
  gap: 12px;
}
.total {
  margin-left: auto;
  font-size: 12px;
  color: var(--a-muted);
}
.role-user {
  margin: 0 0 16px;
  font-size: 14px;
}
.role-user span {
  color: var(--a-muted);
  font-size: 12px;
  margin-left: 8px;
}
.role-tip {
  margin: 12px 0 0;
  font-size: 12px;
  color: var(--a-muted);
}
.role-footer {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
}
</style>
