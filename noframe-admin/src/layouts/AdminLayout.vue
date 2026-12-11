<template>
  <n-layout has-sider class="admin-shell">
    <n-layout-sider
      bordered
      collapse-mode="width"
      :collapsed-width="72"
      :width="248"
      :collapsed="collapsed"
      show-trigger
      @collapse="collapsed = true"
      @expand="collapsed = false"
    >
      <div class="brand" @click="router.push('/dashboard')">
        <span class="brand-mark">N</span>
        <span v-if="!collapsed" class="brand-text">
          NOFRAME
          <small>ADMIN</small>
        </span>
      </div>
      <n-menu
        :collapsed="collapsed"
        :collapsed-width="72"
        :collapsed-icon-size="20"
        :options="menuOptions"
        :value="activeKey"
        @update:value="handleMenu"
      />
    </n-layout-sider>

    <n-layout>
      <n-layout-header bordered class="header">
        <div class="header-left">
          <span class="header-title">{{ route.meta.title || '管理后台' }}</span>
          <span class="header-crumb">NOFRAME / {{ route.meta.title || '' }}</span>
        </div>
        <div class="header-right">
          <ThemeToggle />
          <a class="site-link" href="http://localhost:5173" target="_blank" rel="noopener">访问前台 ↗</a>
          <n-dropdown :options="userOptions" trigger="click" @select="handleUserAction">
            <div class="user-chip">
              <n-avatar v-if="userAvatar" round :size="30" :src="userAvatar" color="var(--a-primary)" style="color: var(--a-bg); font-weight: 700" />
              <n-avatar v-else round :size="30" color="var(--a-primary)" style="color: var(--a-bg); font-weight: 700">
                {{ userInitial }}
              </n-avatar>
              <span class="user-name">{{ userNickname }}</span>
            </div>
          </n-dropdown>
        </div>
      </n-layout-header>

      <n-layout-content class="content" content-style="padding: 24px;">
        <RouterView />
      </n-layout-content>
    </n-layout>
  </n-layout>
</template>

<script setup lang="ts">
import { computed, h, onMounted, ref } from 'vue'
import { RouterView, useRoute, useRouter } from 'vue-router'
import {
  NAvatar,
  NDropdown,
  NIcon,
  NLayout,
  NLayoutContent,
  NLayoutHeader,
  NLayoutSider,
  NMenu,
  type DropdownOption,
  type MenuOption,
} from 'naive-ui'
import { Icon } from '@iconify/vue'
import ThemeToggle from '@/components/ThemeToggle.vue'
import type { AdminMenuVO } from '@/api/adminMenus'
import { useAdminMenuStore } from '@/stores/adminMenu'

const router = useRouter()
const route = useRoute()
const collapsed = ref(false)
const adminMenu = useAdminMenuStore()

const icon = (name?: string) => () => h(NIcon, null, { default: () => h(Icon, { icon: name || 'carbon:circle-dash' }) })

function toMenuOption(node: AdminMenuVO): MenuOption | null {
  if (node.routeName) {
    // 数据中存在但当前版本未注册的路由不展示，避免死链
    if (!router.hasRoute(node.routeName)) return null
    return { label: node.label, key: node.routeName, icon: icon(node.icon) }
  }
  const children = node.children
    .map(toMenuOption)
    .filter((option): option is MenuOption => option !== null)
  if (!children.length) return null
  return { label: node.label, key: `group-${node.id}`, icon: icon(node.icon), children }
}

const menuOptions = computed<MenuOption[]>(() =>
  adminMenu.menuTree.map(toMenuOption).filter((option): option is MenuOption => option !== null),
)

const activeKey = computed(() => String(route.name ?? ''))

function handleMenu(key: string) {
  if (key.startsWith('group-') || !router.hasRoute(key)) return
  router.push({ name: key })
}

onMounted(() => {
  adminMenu.load()
})

const userInfo = computed(() => {
  try {
    return JSON.parse(localStorage.getItem('noframe_admin_user') || '{}')
  } catch {
    return {}
  }
})
const userNickname = computed(() => userInfo.value.nickname || '管理员')
const userAvatar = computed(() => userInfo.value.avatar || '')
const userInitial = computed(() => userNickname.value.slice(0, 1).toUpperCase())

const userOptions: DropdownOption[] = [
  { label: '个人资料', key: 'profile' },
  { label: '访问前台', key: 'site' },
  { type: 'divider', key: 'divider' },
  { label: '退出登录', key: 'logout' },
]

function handleUserAction(key: string) {
  if (key === 'logout') {
    localStorage.removeItem('noframe_admin_token')
    localStorage.removeItem('noframe_admin_user')
    router.push('/login')
  } else if (key === 'site') {
    window.open('http://localhost:5173', '_blank')
  }
}
</script>

<style scoped>
.admin-shell {
  height: 100vh;
}
.brand {
  display: flex;
  align-items: center;
  gap: 12px;
  height: 64px;
  padding: 0 18px;
  cursor: pointer;
  border-bottom: 1px solid var(--a-border-soft);
  overflow: hidden;
}
.brand-mark {
  display: grid;
  place-items: center;
  width: 34px;
  height: 34px;
  flex: none;
  background: var(--a-primary);
  color: var(--a-bg);
  font-weight: 800;
  font-size: 18px;
  border-radius: 8px;
}
.brand-text {
  display: flex;
  flex-direction: column;
  font-weight: 700;
  letter-spacing: 0.14em;
  font-size: 14px;
  white-space: nowrap;
}
.brand-text small {
  color: var(--a-muted);
  font-size: 9px;
  letter-spacing: 0.3em;
  font-weight: 500;
}
.header {
  height: 64px;
  padding: 0 24px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  border-bottom: 1px solid var(--a-border-soft);
}
.header-left {
  display: flex;
  align-items: baseline;
  gap: 14px;
}
.header-title {
  font-size: 16px;
  font-weight: 600;
}
.header-crumb {
  font-size: 11px;
  color: var(--a-muted-2);
  letter-spacing: 0.12em;
}
.header-right {
  display: flex;
  align-items: center;
  gap: 22px;
}
.site-link {
  color: var(--a-muted);
  font-size: 12px;
  text-decoration: none;
  transition: color 0.2s;
}
.site-link:hover {
  color: var(--a-primary);
}
.user-chip {
  display: flex;
  align-items: center;
  gap: 10px;
  cursor: pointer;
}
.user-name {
  font-size: 13px;
  color: var(--a-text-2);
}
.content {
  height: calc(100vh - 64px);
  overflow: auto;
}
</style>
