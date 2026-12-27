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
        <img src="/brand-mark.svg" alt="NOFRAME" class="brand-mark" />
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
          <n-popover
            v-model:show="notificationOpen"
            trigger="click"
            placement="bottom-end"
            :width="372"
            style="padding: 0"
          >
            <template #trigger>
              <n-badge
                :value="notificationStore.unreadCount"
                :max="99"
                :show="notificationStore.unreadCount > 0"
                type="error"
                :offset="[-4, 4]"
              >
                <button
                  type="button"
                  class="notify-bell"
                  :class="{ active: notificationOpen }"
                  title="审核通知"
                  aria-label="审核通知"
                >
                  <Icon icon="carbon:notification" />
                </button>
              </n-badge>
            </template>
            <div class="notify-panel">
              <div class="notify-panel-head">
                <div class="notify-panel-title">
                  审核通知
                  <span v-if="notificationStore.unreadCount > 0" class="notify-panel-count">
                    {{ notificationStore.unreadCount }} 条未读
                  </span>
                </div>
                <button
                  type="button"
                  class="notify-read-all"
                  :disabled="notificationStore.unreadCount === 0"
                  @click="handleMarkAllRead"
                >
                  全部已读
                </button>
              </div>
              <div class="notify-list">
                <button
                  v-for="item in notificationStore.items"
                  :key="item.id"
                  type="button"
                  class="notify-item"
                  :class="{ unread: !item.readStatus }"
                  @click="handleOpenNotification(item)"
                >
                  <span class="notify-item-dot" />
                  <span class="notify-item-body">
                    <span class="notify-item-head">
                      <span class="notify-item-title">{{ item.title }}</span>
                      <span class="notify-item-time">{{ formatNotifyTime(item.createTime) }}</span>
                    </span>
                    <span class="notify-item-content">{{ item.content }}</span>
                  </span>
                </button>
                <div v-if="!notificationStore.items.length" class="notify-empty">暂无审核通知</div>
              </div>
            </div>
          </n-popover>
          <ThemeToggle />
          <a class="site-link" :href="siteUrl" target="_blank" rel="noopener">访问前台 ↗</a>
          <n-dropdown :options="userOptions" trigger="click" @select="handleUserAction">
            <div class="user-chip">
              <n-avatar v-if="userAvatar" round :size="30" :src="userAvatar" color="var(--a-primary)" style="color: var(--a-bg); font-weight: 700" />
              <n-avatar v-else round :size="30" color="var(--a-primary)" style="color: var(--a-bg); font-weight: 700">
                {{ userInitial }}
              </n-avatar>
              <span class="user-name">{{ userNickname }}</span>
              <n-tag v-if="auth.isReadOnly" size="small" type="warning" :bordered="false">只读</n-tag>
            </div>
          </n-dropdown>
        </div>
      </n-layout-header>

      <n-layout-content class="content" content-style="padding: 24px;">
        <RouterView />
      </n-layout-content>
    </n-layout>
  </n-layout>

  <Teleport to="body">
    <div class="notify-toasts" aria-live="polite">
      <TransitionGroup name="notify-toast">
        <div
          v-for="toast in notificationStore.toasts"
          :key="toast.id"
          class="notify-toast"
          role="button"
          tabindex="0"
          @click="handleOpenNotification(toast)"
        >
          <span class="notify-toast-icon">
            <Icon icon="carbon:notification" />
          </span>
          <span class="notify-toast-body">
            <span class="notify-toast-title">{{ toast.title }}</span>
            <span class="notify-toast-content">{{ toast.content }}</span>
          </span>
        </div>
      </TransitionGroup>
    </div>
  </Teleport>
</template>

<script setup lang="ts">
import { computed, h, onBeforeUnmount, onMounted, ref } from 'vue'
import { RouterView, useRoute, useRouter } from 'vue-router'
import {
  NAvatar,
  NBadge,
  NDropdown,
  NIcon,
  NLayout,
  NLayoutContent,
  NLayoutHeader,
  NLayoutSider,
  NMenu,
  NPopover,
  type DropdownOption,
  type MenuOption,
} from 'naive-ui'
import { Icon } from '@iconify/vue'
import ThemeToggle from '@/components/ThemeToggle.vue'
import type { AdminMenuVO } from '@/api/adminMenus'
import type { AdminNotificationVO } from '@/api/adminNotifications'
import { useAdminMenuStore } from '@/stores/adminMenu'
import { useAdminAuthStore } from '@/stores/auth'
import { useAdminNotificationStore } from '@/stores/adminNotification'

const router = useRouter()
const route = useRoute()
const collapsed = ref(false)
const notificationOpen = ref(false)
const adminMenu = useAdminMenuStore()
const auth = useAdminAuthStore()
const notificationStore = useAdminNotificationStore()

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
  void auth.fetchMe()
  void notificationStore.start()
})

onBeforeUnmount(() => {
  notificationStore.disconnect()
})

function formatNotifyTime(value?: string) {
  if (!value) return ''
  return value.length >= 16 ? value.slice(5, 16) : value
}

function handleOpenNotification(item: AdminNotificationVO) {
  notificationOpen.value = false
  notificationStore.openNotification(item)
  if (!item.link) return
  if (item.link.startsWith('/')) {
    router.push(item.link)
  } else {
    window.open(item.link, '_blank', 'noopener')
  }
}

function handleMarkAllRead() {
  void notificationStore.markAllRead()
}

const userNickname = computed(() => auth.user?.nickname || auth.user?.email || '管理员')
const userAvatar = computed(() => auth.user?.avatar || '')
const userInitial = computed(() => userNickname.value.slice(0, 1).toUpperCase())
const siteUrl = computed(() => {
  if (location.hostname.startsWith('nofadmin.')) {
    return location.origin.replace('nofadmin.', 'noframe.')
  }
  return 'http://localhost:5173'
})

const userOptions: DropdownOption[] = [
  { label: '个人资料', key: 'profile' },
  { label: '访问前台', key: 'site' },
  { type: 'divider', key: 'divider' },
  { label: '退出登录', key: 'logout' },
]

async function handleUserAction(key: string) {
  if (key === 'profile') {
    router.push({ name: 'profile' })
  } else if (key === 'logout') {
    await auth.logout()
    notificationStore.reset()
    router.push('/login')
  } else if (key === 'site') {
    window.open(siteUrl.value, '_blank')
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
  width: 34px;
  height: 34px;
  flex: none;
  border-radius: 8px;
  box-shadow:
    0 0 0 1px var(--a-border),
    0 4px 12px rgb(0 0 0 / 0.2);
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
.notify-bell {
  display: grid;
  place-items: center;
  width: 34px;
  height: 34px;
  flex: none;
  border: 1px solid var(--a-border);
  border-radius: 999px;
  background: transparent;
  color: var(--a-muted);
  font-size: 17px;
  cursor: pointer;
  transition: color 0.2s, border-color 0.2s;
}
.notify-bell:hover,
.notify-bell.active {
  color: var(--a-primary);
  border-color: var(--a-primary);
}
.notify-panel {
  display: flex;
  flex-direction: column;
  max-height: 440px;
}
.notify-panel-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 12px 14px;
  border-bottom: 1px solid var(--a-border-soft);
}
.notify-panel-title {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 13px;
  font-weight: 600;
  color: var(--a-text);
}
.notify-panel-count {
  font-size: 11px;
  font-weight: 500;
  color: var(--a-ember);
}
.notify-read-all {
  border: none;
  background: transparent;
  padding: 0;
  font-size: 12px;
  color: var(--a-primary);
  cursor: pointer;
}
.notify-read-all:disabled {
  color: var(--a-muted-3);
  cursor: default;
}
.notify-list {
  overflow-y: auto;
  max-height: 380px;
}
.notify-item {
  display: flex;
  align-items: flex-start;
  gap: 10px;
  width: 100%;
  padding: 11px 14px;
  border: none;
  border-bottom: 1px solid var(--a-border-soft);
  background: transparent;
  text-align: left;
  cursor: pointer;
  transition: background-color 0.15s;
}
.notify-item:hover {
  background: var(--a-panel-2);
}
.notify-item-dot {
  width: 7px;
  height: 7px;
  margin-top: 6px;
  flex: none;
  border-radius: 50%;
  background: transparent;
}
.notify-item.unread .notify-item-dot {
  background: var(--a-ember);
  box-shadow: 0 0 0 3px rgb(var(--a-ember-rgb) / 0.18);
}
.notify-item-body {
  display: flex;
  flex-direction: column;
  gap: 4px;
  min-width: 0;
  flex: 1;
}
.notify-item-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}
.notify-item-title {
  font-size: 13px;
  font-weight: 600;
  color: var(--a-text-2);
}
.notify-item.unread .notify-item-title {
  color: var(--a-text);
}
.notify-item-time {
  flex: none;
  font-size: 11px;
  color: var(--a-muted-2);
}
.notify-item-content {
  font-size: 12px;
  line-height: 1.6;
  color: var(--a-muted);
  word-break: break-word;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.notify-empty {
  padding: 36px 0;
  text-align: center;
  font-size: 12px;
  color: var(--a-muted);
}
.notify-toasts {
  position: fixed;
  top: 78px;
  right: 20px;
  z-index: 3000;
  display: flex;
  flex-direction: column;
  gap: 10px;
  pointer-events: none;
}
.notify-toast {
  pointer-events: auto;
  display: flex;
  align-items: flex-start;
  gap: 10px;
  width: 320px;
  padding: 12px 14px;
  border: 1px solid var(--a-border);
  border-left: 3px solid var(--a-ember);
  border-radius: 10px;
  background: var(--a-panel);
  box-shadow: 0 12px 32px rgb(0 0 0 / 0.28);
  cursor: pointer;
}
.notify-toast-icon {
  display: grid;
  place-items: center;
  width: 28px;
  height: 28px;
  flex: none;
  border-radius: 8px;
  background: rgb(var(--a-ember-rgb) / 0.14);
  color: var(--a-ember);
  font-size: 16px;
}
.notify-toast-body {
  display: flex;
  flex-direction: column;
  gap: 3px;
  min-width: 0;
}
.notify-toast-title {
  font-size: 13px;
  font-weight: 600;
  color: var(--a-text);
}
.notify-toast-content {
  font-size: 12px;
  line-height: 1.55;
  color: var(--a-muted);
  word-break: break-word;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.notify-toast-enter-active,
.notify-toast-leave-active {
  transition: opacity 0.28s ease, transform 0.28s ease;
}
.notify-toast-enter-from,
.notify-toast-leave-to {
  opacity: 0;
  transform: translateX(110%);
}
.notify-toast-move {
  transition: transform 0.28s ease;
}
</style>
