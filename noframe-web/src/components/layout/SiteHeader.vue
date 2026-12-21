<template>
  <header ref="headerEl" class="site-header" :class="{ scrolled }">
    <div class="container-nf header-inner">
      <RouterLink to="/" class="logo" @click="menuOpen = false">
        <img v-if="site.siteLogo" :src="site.siteLogo" alt="logo" class="logo-image" />
        <img v-else src="/brand-mark.svg" alt="NOFRAME" class="logo-mark-image" />
        <span class="logo-text">
          <strong>{{ site.siteName }}</strong>
          <small>{{ site.siteSubtitle || 'PERSONAL DIGITAL LAB' }}</small>
        </span>
      </RouterLink>

      <nav class="desktop-nav" aria-label="主导航">
        <template v-for="(item, index) in mainNavItems" :key="item.path">
          <a
            v-if="isExternal(item.path)"
            :href="item.path"
            class="nav-link"
            target="_blank"
            rel="noopener noreferrer"
          >
            <NavIcon v-if="item.icon" :name="item.icon" class="nav-icon" />
            <span v-else class="nav-index">{{ formatIndex(index + 1) }}</span>
            {{ item.label }}
          </a>
          <RouterLink
            v-else
            :to="item.path"
            class="nav-link"
            :class="{ active: isActive(item.path) }"
          >
            <NavIcon v-if="item.icon" :name="item.icon" class="nav-icon" />
            <span v-else class="nav-index">{{ formatIndex(index + 1) }}</span>
            {{ item.label }}
          </RouterLink>
        </template>

        <div
          v-if="exploreItems.length"
          ref="exploreWrap"
          class="nav-explore"
          @mouseenter="onExploreEnter"
          @mouseleave="onExploreLeave"
        >
          <button
            type="button"
            class="nav-link explore-trigger"
            :class="{ active: exploreActive }"
            aria-haspopup="menu"
            :aria-expanded="exploreOpen"
            @click.stop="onExploreClick"
          >
            <span class="nav-index">{{ formatIndex(mainNavItems.length + 1) }}</span>
            探索
            <ChevronDown :size="12" class="explore-chevron" :class="{ open: exploreOpen }" />
          </button>
          <Transition name="explore-menu">
            <div v-if="exploreOpen" class="explore-menu" role="menu">
              <RouterLink
                v-for="(item, index) in exploreItems"
                :key="item.path"
                :to="item.path"
                class="explore-item"
                role="menuitem"
                @click="exploreOpen = false"
              >
                <span class="explore-item-main">
                  <NavIcon v-if="item.icon" :name="item.icon" :size="15" class="explore-icon" />
                  {{ item.label }}
                </span>
                <span class="explore-item-index">{{ formatIndex(index + 1) }}</span>
              </RouterLink>
            </div>
          </Transition>
        </div>
      </nav>

      <div class="header-actions">
        <ThemeToggle />
        <RouterLink to="/search" class="icon-btn search-btn" aria-label="搜索">
          <Search :size="17" />
        </RouterLink>
        <RouterLink v-if="auth.isLoggedIn" to="/chat" class="icon-btn chat-btn" aria-label="消息中心">
          <MessageSquare :size="17" />
          <span v-if="chat.unreadTotal > 0" class="chat-badge">{{ chat.unreadTotal > 99 ? '99+' : chat.unreadTotal }}</span>
        </RouterLink>
        <NotificationBell v-if="auth.isLoggedIn" />
        <RouterLink v-if="!auth.isLoggedIn" to="/login" class="login-link">登录</RouterLink>
        <div
          v-else
          ref="avatarWrap"
          class="avatar-wrap"
          @mouseenter="onAvatarEnter"
          @mouseleave="onAvatarLeave"
        >
          <button
            type="button"
            class="avatar"
            :title="auth.displayName"
            aria-haspopup="menu"
            :aria-expanded="avatarMenuOpen"
            @click.stop="avatarMenuOpen = !avatarMenuOpen"
          >
            <img v-if="auth.user?.avatar" :src="auth.user.avatar" alt="" />
            <span v-else>{{ auth.displayName.slice(0, 1).toUpperCase() }}</span>
          </button>
          <Transition name="avatar-menu">
            <div v-if="avatarMenuOpen" class="avatar-menu" role="menu">
              <div class="avatar-menu-head">
                <strong>{{ auth.displayName }}</strong>
                <span v-if="auth.user?.username">@{{ auth.user.username }}</span>
              </div>
              <RouterLink :to="profileLink" role="menuitem" @click="avatarMenuOpen = false">
                <UserRound :size="15" />
                个人资料
              </RouterLink>
              <RouterLink to="/profile" role="menuitem" @click="avatarMenuOpen = false">
                <Settings :size="15" />
                个人中心
              </RouterLink>
              <RouterLink to="/me/posts" role="menuitem" @click="avatarMenuOpen = false">
                <FileText :size="15" />
                我的发布
              </RouterLink>
              <RouterLink to="/friends" role="menuitem" @click="avatarMenuOpen = false">
                <Users :size="15" />
                我的好友列表
              </RouterLink>
            </div>
          </Transition>
        </div>
        <button
          v-if="auth.isLoggedIn"
          type="button"
          class="inspiration-entry"
          aria-label="记录一条灵感"
          title="记录一条灵感"
          @click="openInspirationCapture"
        >
          <img src="/inspiration-icon.gif" alt="" width="32" height="32" />
        </button>
        <Teleport to="body">
          <Transition name="chat-toast">
            <button
              v-if="chatToast"
              type="button"
              class="chat-toast"
              aria-label="打开新消息"
              @click="openChatToast"
            >
              <span class="chat-toast-avatar avatar">
                <img v-if="chatToast.senderAvatar" :src="chatToast.senderAvatar" alt="" />
                <template v-else>{{ chatToast.senderNickname.slice(0, 1).toUpperCase() }}</template>
              </span>
              <span class="chat-toast-body">
                <span class="chat-toast-title">
                  <strong class="chat-toast-sender">{{ chatToast.senderNickname }}</strong>
                  <span v-if="chatToast.roomName" class="chat-toast-room">{{ chatToast.roomName }}</span>
                </span>
                <span class="chat-toast-preview">{{ chatToast.preview || '发来一条新消息' }}</span>
                <span class="chat-toast-hint">点击进入会话</span>
              </span>
              <ArrowUpRight :size="16" class="chat-toast-arrow" />
            </button>
          </Transition>
        </Teleport>
        <button class="menu-btn" aria-label="打开菜单" @click="menuOpen = !menuOpen">
          <X v-if="menuOpen" :size="20" />
          <Menu v-else :size="20" />
        </button>
      </div>
    </div>

    <Teleport to="body">
      <Transition name="menu">
        <div
          v-if="menuOpen"
          class="mobile-menu"
          :style="{ top: `${mobileMenuTop}px` }"
        >
          <nav class="mobile-nav">
            <template v-for="(item, index) in navItems" :key="item.path">
              <a
                v-if="isExternal(item.path)"
                :href="item.path"
                class="mobile-link"
                target="_blank"
                rel="noopener noreferrer"
                @click="menuOpen = false"
              >
                <NavIcon v-if="item.icon" :name="item.icon" :size="22" class="mobile-icon" />
                <span v-else>{{ formatIndex(index + 1) }}</span>
                {{ item.label }}
              </a>
              <RouterLink v-else :to="item.path" class="mobile-link" @click="menuOpen = false">
                <NavIcon v-if="item.icon" :name="item.icon" :size="22" class="mobile-icon" />
                <span v-else>{{ formatIndex(index + 1) }}</span>
                {{ item.label }}
              </RouterLink>
            </template>
            <RouterLink to="/search" class="mobile-link" @click="menuOpen = false">
              <span>{{ formatIndex(navItems.length + 1) }}</span>
              搜索
            </RouterLink>
            <RouterLink v-if="auth.isLoggedIn" to="/chat" class="mobile-link" @click="menuOpen = false">
              <span>{{ formatIndex(navItems.length + 2) }}</span>
              消息
              <span v-if="chat.unreadTotal > 0" class="mobile-unread">
                {{ chat.unreadTotal > 99 ? '99+' : chat.unreadTotal }}
              </span>
            </RouterLink>
          </nav>
          <div class="mobile-bottom">
            <RouterLink v-if="!auth.isLoggedIn" to="/login" @click="menuOpen = false">登录 / 注册 →</RouterLink>
            <template v-else>
              <RouterLink :to="profileLink" @click="menuOpen = false">个人资料 →</RouterLink>
              <RouterLink to="/profile" @click="menuOpen = false">个人中心 →</RouterLink>
            </template>
          </div>
        </div>
      </Transition>
    </Teleport>
  </header>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { ArrowUpRight, ChevronDown, FileText, Menu, MessageSquare, Search, Settings, UserRound, Users, X } from 'lucide-vue-next'
import ThemeToggle from '@/components/ThemeToggle.vue'
import NavIcon from '@/components/layout/NavIcon.vue'
import NotificationBell from '@/components/notification/NotificationBell.vue'
import { useSiteStore } from '@/stores/site'
import { useAuthStore } from '@/stores/auth'
import { useChatStore } from '@/stores/chat'
import { useRealtimeStore } from '@/stores/realtime'
import { useBodyScrollLock } from '@/composables/useBodyScrollLock'
import { INSPIRATION_CAPTURE_EVENT } from '@/api/inspirations'
import type { ChatMessageVO } from '@/api/chat'

const site = useSiteStore()
const auth = useAuthStore()
const chat = useChatStore()
const realtime = useRealtimeStore()
const route = useRoute()
const router = useRouter()
const scrolled = ref(false)
const menuOpen = ref(false)
const avatarMenuOpen = ref(false)
const exploreOpen = ref(false)
const avatarWrap = ref<HTMLElement>()
const exploreWrap = ref<HTMLElement>()
const headerEl = ref<HTMLElement>()
const mobileMenuTop = ref(76)

useBodyScrollLock(() => menuOpen.value)

interface ChatToastItem {
  roomId: number
  senderNickname: string
  senderAvatar: string
  roomName: string
  preview: string
}

const chatToast = ref<ChatToastItem | null>(null)
let chatToastTimer: number | undefined
let offChatMessage: (() => void) | undefined

function chatPreview(message: ChatMessageVO) {
  if (message.msgType === 'IMAGE') return '[图片]'
  if (message.msgType === 'ARTICLE') return `[文章] ${message.articleTitle || ''}`.trim()
  return message.content || ''
}

function onIncomingChatMessage(data: unknown) {
  const message = data as ChatMessageVO | null
  if (!message || !message.roomId || !auth.isLoggedIn) return
  if (message.senderId === auth.user?.id) return
  // 正在查看该聊天室时不需要重复提示
  if (route.name === 'chat' && chat.activeRoomId === message.roomId) return
  const room = chat.rooms.find((item) => item.id === message.roomId)
  chatToast.value = {
    roomId: message.roomId,
    senderNickname: message.senderNickname || '新消息',
    senderAvatar: message.senderAvatar || '',
    roomName: room && room.displayName !== message.senderNickname ? room.displayName : '',
    preview: chatPreview(message),
  }
  if (chatToastTimer) window.clearTimeout(chatToastTimer)
  chatToastTimer = window.setTimeout(() => {
    chatToast.value = null
    chatToastTimer = undefined
  }, 2000)
}

function openChatToast() {
  if (!chatToast.value) return
  const roomId = chatToast.value.roomId
  chatToast.value = null
  if (chatToastTimer) {
    window.clearTimeout(chatToastTimer)
    chatToastTimer = undefined
  }
  void router.push({ path: '/chat', query: { room: String(roomId) } })
}

watch(
  () => route.path,
  () => {
    avatarMenuOpen.value = false
    exploreOpen.value = false
    menuOpen.value = false
  },
)

function updateMobileMenuTop() {
  if (menuOpen.value && headerEl.value) {
    mobileMenuTop.value = Math.max(76, Math.round(headerEl.value.getBoundingClientRect().bottom))
  }
}

watch(menuOpen, (open) => {
  if (open) updateMobileMenuTop()
})

function onResize() {
  if (window.innerWidth > 960) {
    menuOpen.value = false
  }
  updateMobileMenuTop()
}

function supportsHover() {
  return window.matchMedia('(hover: hover) and (pointer: fine)').matches
}

function onAvatarEnter() {
  if (supportsHover()) avatarMenuOpen.value = true
}

function onAvatarLeave() {
  if (supportsHover()) avatarMenuOpen.value = false
}

function onExploreEnter() {
  if (supportsHover()) exploreOpen.value = true
}

function onExploreLeave() {
  if (supportsHover()) exploreOpen.value = false
}

function onExploreClick() {
  if (supportsHover()) {
    exploreOpen.value = true
  } else {
    exploreOpen.value = !exploreOpen.value
  }
}

function onDocumentClick(event: MouseEvent) {
  if (!avatarWrap.value?.contains(event.target as Node)) {
    avatarMenuOpen.value = false
  }
  if (!exploreWrap.value?.contains(event.target as Node)) {
    exploreOpen.value = false
  }
}

/** 头部头像右侧的灵感 GIF 图标：打开全局「记录一条灵感」快捷捕获弹窗 */
function openInspirationCapture() {
  window.dispatchEvent(new CustomEvent(INSPIRATION_CAPTURE_EVENT))
}

const navItems = computed(() => site.navItems)
const mainNavItems = computed(() =>
  navItems.value.filter((item) => (item.groupName || 'main') === 'main'),
)
const exploreItems = computed(() =>
  navItems.value.filter((item) => item.groupName === 'explore'),
)
const exploreActive = computed(() =>
  exploreItems.value.some((item) => isActive(item.path)),
)
const profileLink = computed(() => (auth.user ? `/u/${auth.user.id}` : '/profile'))

function isExternal(path: string) {
  return !path.startsWith('/')
}

function formatIndex(value: number) {
  return String(value).padStart(2, '0')
}

function isActive(path: string) {
  return route.path === path || route.path.startsWith(`${path}/`)
}

function onScroll() {
  scrolled.value = window.scrollY > 12
}

onMounted(() => {
  onScroll()
  window.addEventListener('scroll', onScroll, { passive: true })
  window.addEventListener('resize', onResize)
  document.addEventListener('click', onDocumentClick)
  offChatMessage = realtime.on('CHAT_MESSAGE', onIncomingChatMessage)
})

onBeforeUnmount(() => {
  window.removeEventListener('scroll', onScroll)
  window.removeEventListener('resize', onResize)
  document.removeEventListener('click', onDocumentClick)
  offChatMessage?.()
  if (chatToastTimer) window.clearTimeout(chatToastTimer)
})
</script>

<style scoped>
.site-header {
  position: sticky;
  top: 0;
  z-index: 50;
  border-bottom: 1px solid transparent;
  background: rgb(var(--ink-rgb) / 0.55);
  color: rgb(var(--paper-rgb));
  backdrop-filter: blur(18px);
  transition: border-color 0.3s, background 0.3s, color 0.3s;
}
.site-header.scrolled {
  border-bottom-color: rgb(var(--paper-rgb) / 0.1);
  background: rgb(var(--ink-rgb) / 0.82);
}
.header-inner {
  display: flex;
  align-items: center;
  justify-content: space-between;
  height: 76px;
  gap: 24px;
}
.logo {
  display: flex;
  align-items: center;
  gap: 12px;
  flex: none;
}
.logo-mark-image {
  width: 38px;
  height: 38px;
  flex: none;
  border-radius: 10px;
  box-shadow:
    0 0 0 1px rgb(var(--paper-rgb) / 0.12),
    0 6px 18px rgb(0 0 0 / 0.28);
  transition: transform 0.3s, box-shadow 0.3s;
}
.logo:hover .logo-mark-image {
  transform: rotate(3deg) scale(1.04);
  box-shadow:
    0 0 0 1px rgb(var(--paper-rgb) / 0.18),
    0 8px 22px rgb(0 0 0 / 0.34);
}
.logo-image {
  width: 38px;
  height: 38px;
  object-fit: contain;
}
.logo-text {
  display: flex;
  flex-direction: column;
  line-height: 1.1;
}
.logo-text strong {
  color: rgb(var(--paper-rgb));
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 16px;
  letter-spacing: 0.14em;
}
.logo-text small {
  color: rgb(var(--paper-rgb) / 0.46);
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.2em;
  margin-top: 4px;
}
.desktop-nav {
  display: flex;
  align-items: center;
  gap: 22px;
}
@media (max-width: 1440px) {
  .desktop-nav {
    gap: 16px;
  }
  .nav-link {
    letter-spacing: 0.08em;
  }
}
@media (max-width: 1320px) {
  .desktop-nav {
    gap: 12px;
  }
  .desktop-nav .nav-icon {
    display: none;
  }
  .nav-link {
    font-size: 11px;
    letter-spacing: 0.05em;
  }
}
.nav-link {
  position: relative;
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 12px;
  font-weight: 500;
  letter-spacing: 0.14em;
  text-transform: uppercase;
  color: rgb(var(--paper-rgb) / 0.64);
  transition: color 0.25s;
}
.nav-link:hover,
.nav-link.active {
  color: rgb(var(--paper-rgb));
}
.nav-link.active::after {
  content: '';
  position: absolute;
  left: 0;
  bottom: -8px;
  width: 100%;
  height: 1px;
  background: rgb(var(--acid-rgb));
}
.nav-index {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  color: rgb(var(--acid-rgb) / 0.6);
}
.nav-icon {
  flex: none;
  color: rgb(var(--acid-rgb) / 0.75);
}
.nav-explore {
  position: relative;
  display: flex;
  align-items: center;
}
.explore-trigger {
  padding: 0;
  border: 0;
  background: transparent;
  cursor: pointer;
  font: inherit;
  text-transform: inherit;
  letter-spacing: inherit;
}
.explore-chevron {
  margin-left: 2px;
  color: rgb(var(--paper-rgb) / 0.4);
  transition: transform 0.2s, color 0.2s;
}
.explore-chevron.open {
  transform: rotate(180deg);
  color: rgb(var(--acid-rgb));
}
.explore-menu {
  position: absolute;
  top: calc(100% + 20px);
  left: 50%;
  z-index: 70;
  width: 208px;
  padding: 8px;
  transform: translateX(-50%);
  background: rgb(var(--ink-rgb) / 0.98);
  border: 1px solid rgb(var(--paper-rgb) / 0.16);
  box-shadow: 0 24px 70px rgb(0 0 0 / 0.45);
  backdrop-filter: blur(16px);
}
.explore-menu::before {
  content: '';
  position: absolute;
  top: -22px;
  left: 0;
  right: 0;
  height: 22px;
}
.explore-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 11px 12px;
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 12px;
  letter-spacing: 0.08em;
  color: rgb(var(--paper-rgb) / 0.66);
  transition: color 0.2s, background 0.2s;
}
.explore-item:hover {
  color: rgb(var(--acid-rgb));
  background: rgb(var(--acid-rgb) / 0.06);
}
.explore-item-main {
  display: inline-flex;
  align-items: center;
  gap: 9px;
}
.explore-icon {
  color: rgb(var(--acid-rgb) / 0.7);
}
.explore-item-index {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  color: rgb(var(--paper-rgb) / 0.26);
}
.explore-menu-enter-active,
.explore-menu-leave-active {
  transition: opacity 0.16s, transform 0.16s;
}
.explore-menu-enter-from,
.explore-menu-leave-to {
  opacity: 0;
  transform: translate(-50%, -4px);
}
.header-actions {
  display: flex;
  align-items: center;
  gap: 14px;
}
.icon-btn {
  display: grid;
  place-items: center;
  width: 36px;
  height: 36px;
  border: 1px solid rgb(var(--paper-rgb) / 0.14);
  border-radius: 999px;
  color: rgb(var(--paper-rgb) / 0.7);
  transition: color 0.2s, border-color 0.2s, transform 0.2s;
}
.icon-btn:hover {
  color: rgb(var(--acid-rgb));
  border-color: rgb(var(--acid-rgb) / 0.5);
  transform: translateY(-1px);
}
.chat-btn {
  position: relative;
}
.chat-badge {
  position: absolute;
  top: -5px;
  right: -6px;
  min-width: 16px;
  height: 16px;
  padding: 0 4px;
  display: grid;
  place-items: center;
  border-radius: 999px;
  background: rgb(var(--acid-rgb));
  color: rgb(var(--on-acid-rgb));
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  line-height: 1;
  border: 2px solid rgb(var(--ink-rgb));
}
.login-link {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 11px;
  letter-spacing: 0.16em;
  text-transform: uppercase;
  color: rgb(var(--paper-rgb) / 0.72);
  transition: color 0.2s;
}
.login-link:hover {
  color: rgb(var(--acid-rgb));
}
.avatar {
  display: grid;
  place-items: center;
  width: 34px;
  height: 34px;
  padding: 0;
  overflow: hidden;
  cursor: pointer;
  border-radius: 999px;
  background: rgb(var(--acid-rgb) / 0.14);
  border: 1px solid rgb(var(--acid-rgb) / 0.4);
  color: rgb(var(--acid-rgb));
  font-size: 13px;
  font-weight: 700;
}
.avatar img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.avatar-wrap {
  position: relative;
}
.inspiration-entry {
  display: grid;
  place-items: center;
  width: 36px;
  height: 36px;
  flex: none;
  padding: 0;
  border: 0;
  border-radius: 11px;
  background: transparent;
  cursor: pointer;
  transition: transform 0.22s cubic-bezier(0.22, 1, 0.36, 1), filter 0.22s;
}
.inspiration-entry img {
  display: block;
  width: 32px;
  height: 32px;
  border-radius: 999px;
  background: rgb(var(--paper-rgb) / 0.06);
  box-shadow:
    inset 0 0 0 1px rgb(var(--paper-rgb) / 0.14),
    0 2px 10px rgb(0 0 0 / 0.12);
  backdrop-filter: blur(8px) saturate(1.2);
  -webkit-backdrop-filter: blur(8px) saturate(1.2);
  transition: box-shadow 0.22s, transform 0.22s;
}
.inspiration-entry:hover img,
.inspiration-entry:focus-visible img {
  transform: translateY(-1px) scale(1.06);
  box-shadow:
    inset 0 0 0 1px rgb(var(--acid-rgb) / 0.55),
    0 0 18px rgb(var(--acid-rgb) / 0.28),
    0 5px 14px rgb(0 0 0 / 0.22);
}
.inspiration-entry:active {
  transform: scale(0.94);
}
.chat-toast {
  position: fixed;
  top: 92px;
  right: 24px;
  z-index: 210;
  display: flex;
  align-items: flex-start;
  gap: 12px;
  width: 328px;
  max-width: calc(100vw - 32px);
  padding: 12px 14px 12px 18px;
  border: 1px solid rgb(var(--paper-rgb) / 0.12);
  background: rgb(var(--ink-rgb));
  box-shadow:
    0 22px 60px rgb(0 0 0 / 0.45),
    0 0 0 1px rgb(var(--acid-rgb) / 0.06);
  text-align: left;
  cursor: pointer;
  transition: border-color 0.2s, box-shadow 0.2s;
}
.chat-toast::before {
  content: '';
  position: absolute;
  top: 0;
  bottom: 0;
  left: 0;
  width: 2px;
  background: rgb(var(--acid-rgb));
}
.chat-toast:hover {
  border-color: rgb(var(--acid-rgb) / 0.55);
  box-shadow:
    0 24px 70px rgb(0 0 0 / 0.5),
    0 0 0 1px rgb(var(--acid-rgb) / 0.12);
}
.chat-toast-avatar {
  flex: none;
  margin-top: 1px;
}
.chat-toast-body {
  display: flex;
  min-width: 0;
  flex: 1;
  flex-direction: column;
  gap: 3px;
}
.chat-toast-title {
  display: flex;
  min-width: 0;
  align-items: center;
  gap: 6px;
}
.chat-toast-sender {
  overflow: hidden;
  color: rgb(var(--paper-rgb) / 0.92);
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 13px;
  font-weight: 600;
  white-space: nowrap;
  text-overflow: ellipsis;
}
.chat-toast-room {
  flex: none;
  max-width: 90px;
  overflow: hidden;
  padding: 1px 5px;
  border: 1px solid rgb(var(--paper-rgb) / 0.14);
  color: rgb(var(--paper-rgb) / 0.42);
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 8px;
  font-weight: 400;
  letter-spacing: 0.08em;
  white-space: nowrap;
  text-overflow: ellipsis;
}
.chat-toast-preview {
  overflow: hidden;
  color: rgb(var(--paper-rgb) / 0.58);
  font-size: 12px;
  line-height: 1.4;
  white-space: nowrap;
  text-overflow: ellipsis;
}
.chat-toast-hint {
  color: rgb(var(--acid-rgb) / 0.55);
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 8px;
  letter-spacing: 0.16em;
  text-transform: uppercase;
}
.chat-toast-arrow {
  flex: none;
  margin-top: 3px;
  color: rgb(var(--acid-rgb) / 0.6);
  transition: color 0.2s, transform 0.2s;
}
.chat-toast:hover .chat-toast-arrow {
  color: rgb(var(--acid-rgb));
  transform: translate(2px, -2px);
}
.chat-toast-enter-active,
.chat-toast-leave-active {
  transition: opacity 0.2s ease, transform 0.28s cubic-bezier(0.22, 1, 0.36, 1);
}
.chat-toast-enter-from,
.chat-toast-leave-to {
  opacity: 0;
  transform: translateX(calc(100% + 32px));
}
@media (max-width: 640px) {
  .chat-toast {
    top: 84px;
    right: 16px;
    width: calc(100vw - 32px);
  }
}
.avatar-menu {
  position: absolute;
  top: 100%;
  right: 0;
  z-index: 60;
  width: 216px;
  margin-top: 10px;
  padding: 8px;
  background: rgb(var(--ink-rgb) / 0.98);
  border: 1px solid rgb(var(--paper-rgb) / 0.16);
  box-shadow: 0 24px 70px rgb(0 0 0 / 0.45);
  backdrop-filter: blur(16px);
}
.avatar-menu::before {
  content: '';
  position: absolute;
  top: -12px;
  left: 0;
  right: 0;
  height: 12px;
}
.avatar-menu-head {
  padding: 8px 10px 12px;
  border-bottom: 1px solid rgb(var(--paper-rgb) / 0.1);
  margin-bottom: 6px;
}
.avatar-menu-head strong {
  display: block;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 13px;
}
.avatar-menu-head span {
  display: block;
  margin-top: 3px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.05em;
  color: rgb(var(--paper-rgb) / 0.32);
}
.avatar-menu a {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px;
  font-size: 12px;
  color: rgb(var(--paper-rgb) / 0.68);
  transition: color 0.2s, background 0.2s;
}
.avatar-menu a:hover {
  color: rgb(var(--acid-rgb));
  background: rgb(var(--acid-rgb) / 0.06);
}
.avatar-menu-enter-active,
.avatar-menu-leave-active {
  transition: opacity 0.16s, transform 0.16s;
}
.avatar-menu-enter-from,
.avatar-menu-leave-to {
  opacity: 0;
  transform: translateY(-4px);
}
.menu-btn {
  display: none;
  color: rgb(var(--paper-rgb));
}
.mobile-menu {
  position: fixed;
  left: 0;
  right: 0;
  bottom: 0;
  z-index: 45;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  overflow-y: auto;
  overscroll-behavior: contain;
  padding: 32px 24px calc(48px + env(safe-area-inset-bottom));
  background: rgb(var(--ink-rgb));
  border-top: 1px solid rgb(var(--paper-rgb) / 0.08);
}
.mobile-nav {
  display: flex;
  flex-direction: column;
}
.mobile-link {
  display: flex;
  align-items: baseline;
  gap: 16px;
  padding: 18px 0;
  border-bottom: 1px solid rgb(var(--paper-rgb) / 0.08);
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 32px;
  font-weight: 600;
  letter-spacing: -0.03em;
  color: rgb(var(--paper-rgb));
}
.mobile-link > span:first-child {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  color: rgb(var(--acid-rgb));
}
.mobile-unread {
  margin-left: auto;
  align-self: center;
  min-width: 22px;
  height: 22px;
  padding: 0 6px;
  display: grid;
  place-items: center;
  border-radius: 999px;
  background: rgb(var(--acid-rgb));
  color: rgb(var(--on-acid-rgb));
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  line-height: 1;
}
.mobile-icon {
  flex: none;
  align-self: center;
  color: rgb(var(--acid-rgb));
}
.mobile-bottom {
  display: flex;
  flex-wrap: wrap;
  gap: 12px 24px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 12px;
  letter-spacing: 0.15em;
  color: rgb(var(--paper-rgb) / 0.6);
}
.menu-enter-active,
.menu-leave-active {
  transition: opacity 0.25s ease, transform 0.25s ease;
}
.menu-enter-from,
.menu-leave-to {
  opacity: 0;
  transform: translateY(-8px);
}
@media (max-width: 960px) {
  .desktop-nav {
    display: none;
  }
  /* 搜索和消息入口已包含在汉堡菜单中，移动端隐藏图标，避免挤压汉堡按钮 */
  .search-btn,
  .chat-btn {
    display: none;
  }
  .header-actions {
    gap: 10px;
  }
  .menu-btn {
    display: grid;
    place-items: center;
    width: 36px;
    height: 36px;
  }
}
@media (max-width: 640px) {
  .header-inner {
    gap: 12px;
  }
  .logo {
    gap: 8px;
  }
  .logo-text strong {
    font-size: 14px;
    letter-spacing: 0.08em;
  }
  .logo-text small {
    display: none;
  }
  .header-actions {
    gap: 7px;
  }
  .avatar {
    width: 32px;
    height: 32px;
  }
  .inspiration-entry {
    width: 32px;
    height: 32px;
  }
  .inspiration-entry img {
    width: 27px;
    height: 27px;
  }
}
@media (min-width: 961px) {
  .mobile-menu {
    display: none;
  }
}
</style>
