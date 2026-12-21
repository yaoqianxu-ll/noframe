<template>
  <Teleport to="body" :disabled="!isModal">
    <Transition name="psc-fade">
      <div
        v-if="open"
        class="psc-overlay"
        :class="{ 'psc-overlay--inline': !isModal }"
        role="dialog"
        aria-modal="true"
        aria-labelledby="psc-name"
        @click.self="isModal && close()"
      >
        <div class="psc-stage">
          <!-- ==================== THE CARD ==================== -->
          <div
            ref="cardRef"
            class="psc-card"
            :class="{ 'is-exporting': exporting, 'is-tilting': tilting, online: isOnline }"
            @mousemove="onMove"
            @mouseleave="onLeave"
          >
            <!-- paper fibre / grain -->
            <div class="psc-grain" aria-hidden="true"></div>
            <!-- subtle aging vignette -->
            <div class="psc-age" aria-hidden="true"></div>
            <!-- corner crop marks -->
            <span class="psc-crop psc-crop--tl" aria-hidden="true"></span>
            <span class="psc-crop psc-crop--tr" aria-hidden="true"></span>
            <span class="psc-crop psc-crop--bl" aria-hidden="true"></span>
            <span class="psc-crop psc-crop--br" aria-hidden="true"></span>
            <!-- warm cursor light on the paper -->
            <div class="psc-glow" aria-hidden="true"></div>

            <!-- content -->
            <div class="psc-inner">
              <!-- header -->
              <header class="psc-top">
                <div class="psc-brand">
                  <span class="psc-brand-mark" aria-hidden="true"></span>
                  <span class="psc-brand-word">NOFRAME</span>
                  <span class="psc-brand-sub">PERSONAL RECORD</span>
                </div>
                <div class="psc-filemeta">
                  <span class="psc-file-label">FILE NO.</span>
                  <span class="psc-serial">{{ serial }}</span>
                </div>
              </header>

              <!-- main -->
              <div class="psc-main">
                <!-- passport photo -->
                <figure class="psc-photo">
                  <div class="psc-photo-frame">
                    <span class="psc-photo-fallback">{{ initial }}</span>
                    <img
                      v-if="profile?.avatar"
                      :src="profile?.avatar"
                      :alt="displayName"
                      class="psc-photo-img"
                    />
                    <span v-if="isOnline" class="psc-online-dot" aria-hidden="true"></span>
                  </div>
                  <figcaption class="psc-photo-caption">PORTRAIT</figcaption>
                </figure>

                <!-- identity -->
                <div class="psc-identity">
                  <p class="psc-kicker">
                    MEMBER PROFILE<span class="psc-kicker-cn"> / 个人档案</span>
                  </p>
                  <h2 id="psc-name" class="psc-name">{{ displayName }}</h2>
                  <p class="psc-handle">
                    <span>@{{ profile?.username }}</span>
                    <span v-if="locationText" class="psc-loc">IP {{ locationText }}</span>
                  </p>
                  <p class="psc-bio">{{ bioText }}</p>
                </div>

                <span class="psc-edge" aria-hidden="true">NOFRAME · DIGITAL LAB</span>
              </div>

              <!-- footer -->
              <div class="psc-footer">
                <div class="psc-stats">
                  <div class="psc-stat">
                    <span class="psc-stat-label">ARTICLES</span>
                    <span class="psc-stat-value">{{ articleCount }}</span>
                  </div>
                  <div class="psc-stat">
                    <span class="psc-stat-label">JOINED</span>
                    <span class="psc-stat-value">{{ joinYear }}</span>
                  </div>
                  <div class="psc-stat">
                    <span class="psc-stat-label">STATUS</span>
                    <span class="psc-stat-value" :class="{ online: isOnline }">
                      <span v-if="isOnline" class="psc-status-dot" aria-hidden="true"></span>{{ onlineText }}
                    </span>
                  </div>
                </div>

                <div class="psc-bottomline">
                  <div class="psc-qr-wrap">
                    <img class="psc-qr" :src="qrSrc" alt="扫码访问 NOFRAME 首页" />
                    <span class="psc-qr-caption">SCAN TO VISIT</span>
                  </div>

                  <div class="psc-sign">
                    <svg
                      class="psc-sign-svg"
                      viewBox="0 0 140 44"
                      preserveAspectRatio="none"
                      aria-hidden="true"
                    >
                      <path
                        fill="none"
                        stroke="#1b1712"
                        stroke-opacity="0.85"
                        stroke-width="1.6"
                        stroke-linecap="round"
                        stroke-linejoin="round"
                        vector-effect="non-scaling-stroke"
                        d="M6 30 C 16 10, 24 36, 34 22 C 42 12, 46 34, 56 24 C 64 16, 70 32, 80 20 C 90 10, 96 30, 108 20 C 116 13, 124 22, 134 12"
                      />
                    </svg>
                    <span class="psc-sign-label">SIGNATURE</span>
                  </div>

                  <span class="psc-lab-mark">DIGITAL LAB / {{ cardYear }}</span>
                </div>
              </div>
            </div>

            <!-- rubber stamp -->
            <div class="psc-stamp" aria-hidden="true">
              <span class="psc-stamp-line">NOFRAME</span>
              <span class="psc-stamp-line psc-stamp-line--mid">MEMBER</span>
              <span class="psc-stamp-line">{{ cardYear }}</span>
            </div>

            <!-- rough-edge filter for the stamp -->
            <svg class="psc-svg-defs" aria-hidden="true" focusable="false">
              <defs>
                <filter id="psc-rough">
                  <feTurbulence
                    type="fractalNoise"
                    baseFrequency="0.9"
                    numOctaves="2"
                    seed="7"
                    result="noise"
                  />
                  <feDisplacementMap
                    in="SourceGraphic"
                    in2="noise"
                    scale="1.6"
                    xChannelSelector="R"
                    yChannelSelector="G"
                  />
                </filter>
              </defs>
            </svg>
          </div>

          <!-- ==================== ACTIONS ==================== -->
          <div class="psc-actions">
            <button
              ref="primaryRef"
              type="button"
              class="psc-btn psc-btn--primary"
              :disabled="exporting"
              @click="handleDownload"
            >
              <Download :size="15" aria-hidden="true" />
              <span>{{ exporting ? '生成中…' : '下载图片' }}</span>
            </button>
            <button type="button" class="psc-btn" @click="openSend">
              <Send :size="15" aria-hidden="true" />
              <span>发送给好友</span>
            </button>
            <button type="button" class="psc-btn" @click="copyLink">
              <Check v-if="copied" :size="15" aria-hidden="true" />
              <Copy v-else :size="15" aria-hidden="true" />
              <span>{{ copied ? '已复制' : '复制链接' }}</span>
            </button>
            <button v-if="canShare" type="button" class="psc-btn" @click="share">
              <Share2 :size="15" aria-hidden="true" />
              <span>系统分享</span>
            </button>
            <button v-if="isModal" type="button" class="psc-btn psc-btn--ghost" @click="close">
              <X :size="15" aria-hidden="true" />
              <span>关闭</span>
            </button>
          </div>
          <p v-if="exportError" class="psc-error" role="status">{{ exportError }}</p>
        </div>
      </div>
    </Transition>
  </Teleport>

  <!-- 发送名片弹窗（modal / page 模式都可再次转发给好友） -->
  <ShareProfileCardDialog :open="sendOpen" :card="sendCard" @close="sendOpen = false" />
</template>

<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { Check, Copy, Download, Send, Share2, X } from 'lucide-vue-next'
import { toPng } from 'html-to-image'
import { useBodyScrollLock } from '@/composables/useBodyScrollLock'
import { useSiteStore } from '@/stores/site'
import { useAuthStore } from '@/stores/auth'
import ShareProfileCardDialog from '@/components/profile/ShareProfileCardDialog.vue'
import type { UserProfileVO } from '@/api/user'

const props = withDefaults(
  defineProps<{
    open: boolean
    profile: UserProfileVO | null
    profileUrl: string
    mode?: 'modal' | 'page'
  }>(),
  {
    mode: 'modal',
  },
)

const emit = defineEmits<{ (e: 'close'): void }>()

const isModal = computed(() => (props.mode || 'modal') === 'modal')

useBodyScrollLock(() => props.open && isModal.value)

const router = useRouter()
const auth = useAuthStore()
const site = useSiteStore()
const cardRef = ref<HTMLDivElement | null>(null)
const primaryRef = ref<HTMLButtonElement | null>(null)

const exporting = ref(false)
const tilting = ref(false)
const copied = ref(false)
const exportError = ref('')

/* -------------------- 发送名片弹窗 -------------------- */
const sendOpen = ref(false)
const sendCard = computed(() => {
  const p = props.profile
  if (!p) return null
  return {
    userId: p.id,
    nickname: p.nickname || p.username,
    username: p.username,
    avatar: p.avatar,
    bio: p.bio,
  }
})

function openSend() {
  if (!auth.isLoggedIn) {
    void router.push({ name: 'login', query: { redirect: router.currentRoute.value.fullPath } })
    return
  }
  if (!props.profile) return
  sendOpen.value = true
}

const cardYear = new Date().getFullYear()
/* 纸张微动：极轻微旋转与平移 */
const MAX_ROTATE = 0.6
const MAX_SHIFT = 2

/* -------------------- derived display values -------------------- */
const displayName = computed(
  () => props.profile?.nickname || props.profile?.username || 'NOFRAME',
)
const initial = computed(() => {
  const name = (props.profile?.nickname || props.profile?.username || 'N').trim()
  return name.slice(0, 1).toUpperCase()
})
const bioText = computed(() => {
  const bio = props.profile?.bio?.trim()
  return bio || '还没有写简介。'
})
const locationText = computed(() => props.profile?.location?.trim() || '')
const articleCount = computed(() => props.profile?.articleCount ?? 0)
const isOnline = computed(() => !!props.profile?.online)
const onlineText = computed(() => (isOnline.value ? 'ONLINE' : 'OFFLINE'))
const joinYear = computed(() => {
  const raw = props.profile?.createTime
  if (!raw) return '—'
  const date = new Date(raw.replace(' ', 'T'))
  return Number.isNaN(date.getTime()) ? '—' : String(date.getFullYear())
})
const serial = computed(
  () => `NF-${cardYear}-${String(props.profile?.id ?? 0).padStart(3, '0')}`,
)

// 二维码指向站点首页：优先使用后台配置的站点域名，未配置时回退当前 origin
const siteHomeUrl = computed(() => {
  const configured = site.basic?.site_domain?.trim()
  if (configured) return configured.replace(/\/$/, '')
  return typeof window !== 'undefined' ? window.location.origin : ''
})
// 二维码优先指向名片公开页，没有公开地址时回退站点首页
const qrText = computed(() => {
  const target = props.profileUrl?.trim()
  if (target) return target
  return siteHomeUrl.value
})
const qrSrc = computed(
  () => `/api/v1/qr?size=240&text=${encodeURIComponent(qrText.value)}`,
)

const canShare = computed(
  () => typeof navigator !== 'undefined' && typeof navigator.share === 'function',
)

/* -------------------- paper micro-motion + warm light -------------------- */
const prefersReducedMotion = () =>
  typeof window !== 'undefined' &&
  typeof window.matchMedia === 'function' &&
  window.matchMedia('(prefers-reduced-motion: reduce)').matches

function onMove(event: MouseEvent) {
  if (prefersReducedMotion()) return
  const el = cardRef.value
  if (!el) return
  const rect = el.getBoundingClientRect()
  if (rect.width === 0 || rect.height === 0) return
  const px = (event.clientX - rect.left) / rect.width
  const py = (event.clientY - rect.top) / rect.height
  const rotate = (px - 0.5) * 2 * MAX_ROTATE
  const shift = (py - 0.5) * 2 * MAX_SHIFT
  el.style.setProperty('--rot', `${rotate.toFixed(2)}deg`)
  el.style.setProperty('--ty', `${shift.toFixed(2)}px`)
  el.style.setProperty('--mx', `${(px * 100).toFixed(2)}%`)
  el.style.setProperty('--my', `${(py * 100).toFixed(2)}%`)
  tilting.value = true
}

function onLeave() {
  const el = cardRef.value
  tilting.value = false
  if (!el) return
  el.style.setProperty('--rot', '0deg')
  el.style.setProperty('--ty', '0px')
  el.style.setProperty('--mx', '50%')
  el.style.setProperty('--my', '50%')
}

/* -------------------- keyboard / focus / scroll -------------------- */
function close() {
  emit('close')
}

function onKeydown(event: KeyboardEvent) {
  if (event.key === 'Escape') close()
}

watch(
  () => props.open,
  (open) => {
    // 仅弹层模式接管键盘 / 焦点 / 状态复位，页面模式常驻不接管
    if (!isModal.value) return
    if (open) {
      window.addEventListener('keydown', onKeydown)
      void nextTick(() => primaryRef.value?.focus())
    } else {
      window.removeEventListener('keydown', onKeydown)
      // 复位状态，避免下次打开残留
      exportError.value = ''
      copied.value = false
      sendOpen.value = false
      onLeave()
    }
  },
  { immediate: true },
)

onBeforeUnmount(() => {
  window.removeEventListener('keydown', onKeydown)
})

/* -------------------- copy link -------------------- */
function fallbackCopy(text: string): boolean {
  try {
    const textarea = document.createElement('textarea')
    textarea.value = text
    textarea.style.position = 'fixed'
    textarea.style.top = '-9999px'
    textarea.style.opacity = '0'
    document.body.appendChild(textarea)
    textarea.select()
    const ok = document.execCommand('copy')
    document.body.removeChild(textarea)
    return ok
  } catch {
    return false
  }
}

async function copyLink() {
  let ok = false
  try {
    if (navigator.clipboard?.writeText) {
      await navigator.clipboard.writeText(props.profileUrl)
      ok = true
    }
  } catch {
    ok = false
  }
  if (!ok) ok = fallbackCopy(props.profileUrl)
  if (ok) {
    copied.value = true
    window.setTimeout(() => (copied.value = false), 2000)
  }
}

/* -------------------- native share -------------------- */
async function share() {
  if (!canShare.value) return
  try {
    await navigator.share({
      title: `${displayName.value} 的 NOFRAME 名片`,
      text: `来看看 ${displayName.value} 的 NOFRAME 个人名片吧`,
      url: props.profileUrl,
    })
  } catch {
    // 用户取消或浏览器拒绝，静默处理
  }
}

/* -------------------- export image -------------------- */
function triggerDownload(dataUrl: string) {
  const username = props.profile?.username || String(props.profile?.id ?? 'noframe')
  const link = document.createElement('a')
  link.download = `noframe-card-${username}.png`
  link.href = dataUrl
  document.body.appendChild(link)
  link.click()
  document.body.removeChild(link)
}

async function handleDownload() {
  if (exporting.value) return
  const el = cardRef.value
  if (!el) return
  exporting.value = true
  exportError.value = ''
  tilting.value = false
  // 取消纸张微动与印章动画后再导出，避免旋转/位移被截入图片
  await nextTick()

  const options = {
    pixelRatio: 2,
    cacheBust: true,
    backgroundColor: '#f3ecdb',
  }

  try {
    const dataUrl = await toPng(el, options)
    triggerDownload(dataUrl)
  } catch {
    // 首次失败多为跨域头像导致，重试时排除 <img> 节点，让字母占位显示
    try {
      const dataUrl = await toPng(el, {
        ...options,
        // 跨域头像可能让导出失败：重试时只剔除头像图片，保留同源二维码
        filter: (node: HTMLElement) =>
          !(node.tagName === 'IMG' && node.classList.contains('psc-photo-img')),
      })
      triggerDownload(dataUrl)
    } catch {
      exportError.value = '导出失败，可直接截图保存'
    }
  } finally {
    exporting.value = false
    onLeave()
  }
}
</script>

<style scoped>
.psc-overlay {
  position: fixed;
  inset: 0;
  z-index: 1300;
  display: grid;
  place-items: center;
  padding: 24px 16px;
  overflow-y: auto;
  background: rgb(18 15 11 / 0.62);
  backdrop-filter: blur(9px);
  -webkit-backdrop-filter: blur(9px);
}

/* 页面模式：嵌在公开名片页中，作为普通占位而非浮层 */
.psc-overlay--inline {
  position: static;
  display: block;
  padding: 0;
  background: transparent;
  backdrop-filter: none;
  -webkit-backdrop-filter: none;
  overflow: visible;
}
.psc-overlay--inline .psc-stage {
  width: min(860px, 100%);
  margin: 0 auto;
}

.psc-stage {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 18px;
  width: min(760px, calc(100vw - 32px));
  margin: auto;
}

/* ============ card shell : warm archive paper ============ */
.psc-card {
  --p-paper: #f3ecdb;
  --p-paper-hi: #fbf6ea;
  --p-paper-lo: #e6dabd;
  --p-ink: #1b1712;
  --p-ember: #c23a2b;
  --p-acid: #b9e11f;
  --mx: 50%;
  --my: 50%;
  --rot: 0deg;
  --ty: 0px;
  position: relative;
  width: 100%;
  min-height: 430px;
  color: var(--p-ink);
  background:
    radial-gradient(120% 110% at 18% -5%, var(--p-paper-hi) 0%, var(--p-paper) 52%, var(--p-paper-lo) 100%);
  border: 1px solid rgb(27 23 18 / 0.14);
  border-radius: 10px;
  box-shadow:
    0 1px 0 rgb(255 255 255 / 0.6) inset,
    0 2px 4px rgb(20 15 8 / 0.28),
    0 26px 50px -30px rgb(15 11 6 / 0.7),
    0 46px 90px -50px rgb(15 11 6 / 0.6);
  transform: rotate(var(--rot)) translateY(var(--ty));
  transition: transform 0.5s cubic-bezier(0.22, 1, 0.36, 1);
  will-change: transform;
}
.psc-card.is-tilting {
  transition: transform 0.16s ease-out;
}
.psc-card.is-exporting {
  transform: none !important;
  transition: none !important;
}
.psc-card.is-exporting * {
  animation: none !important;
  transition: none !important;
}
.psc-card.is-exporting .psc-glow {
  opacity: 0 !important;
}

/* ============ paper grain / aging ============ */
.psc-grain {
  position: absolute;
  inset: 0;
  border-radius: inherit;
  pointer-events: none;
  opacity: 0.5;
  mix-blend-mode: multiply;
  background-image: url("data:image/svg+xml,%3Csvg viewBox='0 0 220 220' xmlns='http://www.w3.org/2000/svg'%3E%3Cfilter id='n'%3E%3CfeTurbulence type='fractalNoise' baseFrequency='0.82' numOctaves='4' stitchTiles='stitch'/%3E%3CfeColorMatrix type='saturate' values='0'/%3E%3C/filter%3E%3Crect width='100%25' height='100%25' filter='url(%23n)' opacity='0.28'/%3E%3C/svg%3E");
}
.psc-age {
  position: absolute;
  inset: 0;
  border-radius: inherit;
  pointer-events: none;
  background:
    radial-gradient(90% 120% at 100% 100%, rgb(120 90 40 / 0.08), transparent 58%),
    radial-gradient(120% 90% at 0% 0%, rgb(255 255 255 / 0.35), transparent 46%);
}

/* ============ corner crop marks ============ */
.psc-crop {
  position: absolute;
  width: 15px;
  height: 15px;
  pointer-events: none;
  color: rgb(27 23 18 / 0.45);
}
.psc-crop--tl {
  top: 12px;
  left: 12px;
  border-top: 1.5px solid currentColor;
  border-left: 1.5px solid currentColor;
}
.psc-crop--tr {
  top: 12px;
  right: 12px;
  border-top: 1.5px solid currentColor;
  border-right: 1.5px solid currentColor;
}
.psc-crop--bl {
  bottom: 12px;
  left: 12px;
  border-bottom: 1.5px solid currentColor;
  border-left: 1.5px solid currentColor;
}
.psc-crop--br {
  bottom: 12px;
  right: 12px;
  border-bottom: 1.5px solid currentColor;
  border-right: 1.5px solid currentColor;
}

/* ============ warm cursor light ============ */
.psc-glow {
  position: absolute;
  inset: 0;
  border-radius: inherit;
  pointer-events: none;
  opacity: 0;
  transition: opacity 0.35s ease;
  mix-blend-mode: soft-light;
  background: radial-gradient(
    300px circle at var(--mx) var(--my),
    rgb(255 249 232 / 0.95),
    transparent 62%
  );
}
.psc-card.is-tilting .psc-glow {
  opacity: 0.9;
}

/* ============ content ============ */
.psc-inner {
  position: relative;
  z-index: 2;
  display: flex;
  flex-direction: column;
  min-height: 430px;
  padding: 30px 36px 26px;
  box-sizing: border-box;
}

/* ---- header ---- */
.psc-top {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  padding-bottom: 14px;
  border-bottom: 1.5px solid rgb(27 23 18 / 0.7);
}
.psc-brand {
  display: flex;
  align-items: center;
  gap: 9px;
}
.psc-brand-mark {
  width: 13px;
  height: 13px;
  background: var(--p-ink);
}
.psc-brand-word {
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 15px;
  font-weight: 700;
  letter-spacing: 0.2em;
  color: var(--p-ink);
}
.psc-brand-sub {
  margin-left: 2px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 8px;
  font-weight: 500;
  letter-spacing: 0.26em;
  color: rgb(27 23 18 / 0.5);
}
.psc-filemeta {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 3px;
  text-align: right;
}
.psc-file-label {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 8px;
  letter-spacing: 0.28em;
  color: rgb(27 23 18 / 0.45);
}
.psc-serial {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 11px;
  font-weight: 500;
  letter-spacing: 0.1em;
  color: var(--p-ink);
}

/* ---- main ---- */
.psc-main {
  position: relative;
  display: flex;
  align-items: center;
  gap: 30px;
  flex: 1;
  margin: 26px 0 22px;
  padding-right: 16px;
}

/* passport photo */
.psc-photo {
  flex: none;
  margin: 0;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 7px;
}
.psc-photo-frame {
  position: relative;
  width: 104px;
  height: 124px;
  padding: 6px;
  box-sizing: border-box;
  background: #fbf9f3;
  border: 1px solid rgb(27 23 18 / 0.85);
  box-shadow:
    0 1px 2px rgb(20 15 8 / 0.18),
    0 6px 14px -8px rgb(20 15 8 / 0.5);
  display: grid;
  place-items: center;
  overflow: hidden;
}
.psc-photo-fallback {
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 46px;
  font-weight: 700;
  line-height: 1;
  color: rgb(27 23 18 / 0.82);
}
.psc-photo-img {
  position: absolute;
  inset: 6px;
  width: calc(100% - 12px);
  height: calc(100% - 12px);
  object-fit: cover;
}
.psc-online-dot {
  position: absolute;
  right: 4px;
  bottom: 4px;
  width: 12px;
  height: 12px;
  border-radius: 999px;
  background: var(--p-acid);
  border: 1.5px solid #fbf9f3;
  box-shadow: 0 0 0 1px rgb(27 23 18 / 0.35);
}
.psc-photo-caption {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 8px;
  letter-spacing: 0.3em;
  color: rgb(27 23 18 / 0.5);
}

/* identity */
.psc-identity {
  min-width: 0;
  flex: 1;
}
.psc-kicker {
  margin: 0 0 6px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.24em;
  color: rgb(27 23 18 / 0.55);
}
.psc-kicker-cn {
  letter-spacing: 0.1em;
  color: rgb(27 23 18 / 0.4);
}
.psc-name {
  margin: 0;
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 44px;
  font-weight: 700;
  line-height: 1.02;
  letter-spacing: -0.02em;
  color: var(--p-ink);
  word-break: break-word;
  /* riso 套色不准：绿色 / 朱红色轻微偏移 */
  text-shadow:
    -1.2px 0.8px 0 rgb(194 58 43 / 0.36),
    1.2px -0.8px 0 rgb(150 200 30 / 0.36);
}
.psc-handle {
  margin: 10px 0 0;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 11px;
  letter-spacing: 0.06em;
  color: rgb(27 23 18 / 0.62);
}
.psc-loc {
  margin-left: 14px;
  color: rgb(27 23 18 / 0.5);
}
.psc-bio {
  max-width: 430px;
  margin: 12px 0 0;
  padding-bottom: 6px;
  font-size: 13px;
  line-height: 1.5;
  color: rgb(27 23 18 / 0.82);
  border-bottom: 1px dotted rgb(27 23 18 / 0.45);
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

/* vertical edge label */
.psc-edge {
  position: absolute;
  top: 50%;
  right: -6px;
  transform: translateY(-50%);
  writing-mode: vertical-rl;
  text-orientation: mixed;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 8px;
  letter-spacing: 0.34em;
  color: rgb(27 23 18 / 0.34);
  white-space: nowrap;
  pointer-events: none;
}

/* ---- footer ---- */
.psc-footer {
  flex: none;
  padding-top: 14px;
  border-top: 1.5px dashed rgb(27 23 18 / 0.4);
}
.psc-stats {
  display: flex;
  flex-wrap: wrap;
  gap: 40px;
}
.psc-stat {
  display: flex;
  flex-direction: column;
  gap: 5px;
}
.psc-stat-label {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 8px;
  letter-spacing: 0.22em;
  color: rgb(27 23 18 / 0.5);
}
.psc-stat-value {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 20px;
  font-weight: 600;
  line-height: 1;
  color: var(--p-ink);
}
.psc-status-dot {
  width: 8px;
  height: 8px;
  border-radius: 999px;
  background: var(--p-acid);
  box-shadow: 0 0 0 1px rgb(27 23 18 / 0.4);
}

.psc-bottomline {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 18px;
  margin-top: 16px;
}
.psc-qr-wrap {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 4px;
}
.psc-qr {
  display: block;
  width: 64px;
  height: 64px;
  padding: 3px;
  box-sizing: border-box;
  background: #fff;
  border: 1px solid rgb(27 23 18 / 0.75);
  image-rendering: pixelated;
}
.psc-qr-caption {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 7px;
  letter-spacing: 0.18em;
  color: rgb(27 23 18 / 0.55);
}

.psc-sign {
  position: relative;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 2px;
  flex: 1;
  max-width: 190px;
  border-bottom: 1px solid rgb(27 23 18 / 0.5);
  padding-bottom: 2px;
}
.psc-sign-svg {
  width: 100%;
  height: 34px;
  display: block;
}
.psc-sign-svg path {
  fill: none;
  stroke: rgb(27 23 18 / 0.82);
  stroke-width: 1.6;
  stroke-linecap: round;
  stroke-linejoin: round;
}
.psc-sign-label {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 7px;
  letter-spacing: 0.24em;
  color: rgb(27 23 18 / 0.4);
}

.psc-lab-mark {
  flex: none;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 8px;
  letter-spacing: 0.16em;
  color: rgb(27 23 18 / 0.4);
  white-space: nowrap;
}

/* ============ rubber stamp ============ */
.psc-stamp {
  position: absolute;
  right: 44px;
  bottom: 88px;
  z-index: 3;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 1px;
  padding: 8px 16px 7px;
  color: var(--p-ember);
  border: 2px solid currentColor;
  border-radius: 6px;
  box-shadow: 0 0 0 1px rgb(194 58 43 / 0.5) inset;
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-weight: 700;
  line-height: 1.02;
  letter-spacing: 0.14em;
  text-align: center;
  opacity: 0.82;
  transform: rotate(-8deg);
  mix-blend-mode: multiply;
  filter: url(#psc-rough);
  pointer-events: none;
  animation: psc-stamp-press 0.52s cubic-bezier(0.2, 0.9, 0.3, 1.3) 0.12s both;
}
.psc-stamp-line {
  font-size: 15px;
}
.psc-stamp-line--mid {
  font-size: 10px;
  letter-spacing: 0.34em;
}
@keyframes psc-stamp-press {
  0% {
    opacity: 0;
    transform: rotate(-8deg) scale(1.3);
  }
  100% {
    opacity: 0.82;
    transform: rotate(-8deg) scale(1);
  }
}
.psc-card.is-exporting .psc-stamp {
  opacity: 0.82;
  transform: rotate(-8deg) scale(1);
}

.psc-svg-defs {
  position: absolute;
  width: 0;
  height: 0;
  overflow: hidden;
  pointer-events: none;
}

/* ============ actions ============ */
.psc-actions {
  display: flex;
  flex-wrap: wrap;
  justify-content: center;
  gap: 10px;
  width: 100%;
}
.psc-btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  min-height: 42px;
  padding: 0 18px;
  border-radius: 8px;
  border: 1px solid rgb(242 239 233 / 0.24);
  background: rgb(28 24 18 / 0.72);
  backdrop-filter: blur(10px);
  -webkit-backdrop-filter: blur(10px);
  color: rgb(242 239 233 / 0.85);
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 11px;
  letter-spacing: 0.1em;
  cursor: pointer;
  transition: border-color 0.2s, color 0.2s, background-color 0.2s, transform 0.15s;
}
.psc-btn:hover {
  border-color: rgb(200 255 46 / 0.6);
  color: rgb(200 255 46);
}
.psc-btn:active {
  transform: translateY(1px);
}
.psc-btn:disabled {
  cursor: default;
  opacity: 0.6;
}
.psc-btn--primary {
  border-color: rgb(185 225 31);
  background: rgb(185 225 31);
  color: #1b1712;
  font-weight: 600;
}
.psc-btn--primary:hover {
  color: #1b1712;
  filter: brightness(1.05);
}
.psc-btn--primary:disabled {
  filter: none;
}
.psc-btn--ghost {
  border-color: rgb(242 239 233 / 0.2);
  background: transparent;
  color: rgb(242 239 233 / 0.65);
}
.psc-btn--ghost:hover {
  border-color: rgb(200 255 46 / 0.55);
  color: rgb(200 255 46);
}
.psc-btn:focus-visible {
  outline: 2px solid rgb(200 255 46 / 0.7);
  outline-offset: 2px;
}
.psc-error {
  margin: 0;
  padding: 8px 14px;
  font-size: 12px;
  color: rgb(255 120 90 / 0.95);
  text-align: center;
}

/* ============ transitions ============ */
.psc-fade-enter-active,
.psc-fade-leave-active {
  transition: opacity 0.2s ease;
}
.psc-fade-enter-active .psc-card,
.psc-fade-leave-active .psc-card {
  transition: transform 0.28s cubic-bezier(0.22, 1, 0.36, 1), opacity 0.2s ease;
}
.psc-fade-enter-from,
.psc-fade-leave-to {
  opacity: 0;
}
.psc-fade-enter-from .psc-card,
.psc-fade-leave-to .psc-card {
  opacity: 0;
  transform: translateY(16px) scale(0.97);
}

/* ============ responsive ============ */
@media (max-width: 640px) {
  .psc-overlay {
    padding: 18px 10px;
  }
  .psc-card,
  .psc-inner {
    min-height: 0;
  }
  .psc-inner {
    padding: 22px 20px 20px;
  }
  .psc-top {
    flex-wrap: wrap;
    gap: 10px;
  }
  .psc-main {
    gap: 18px;
    margin: 20px 0 18px;
    padding-right: 0;
  }
  .psc-photo-frame {
    width: 84px;
    height: 100px;
  }
  .psc-photo-fallback {
    font-size: 36px;
  }
  .psc-name {
    font-size: 30px;
  }
  .psc-edge {
    display: none;
  }
  .psc-stats {
    gap: 26px;
  }
  .psc-bottomline {
    flex-wrap: wrap;
    gap: 14px;
  }
  .psc-sign {
    max-width: none;
    order: 3;
    flex-basis: 100%;
  }
  /* 移动端把印章放到 FILE NO. 右侧的留白处，避免压住正文/签名/落款 */
  .psc-stamp {
    top: 46px;
    right: 14px;
    bottom: auto;
    transform: rotate(-8deg) scale(0.76);
    animation: none;
    opacity: 0.82;
  }
  .psc-btn {
    padding: 0 14px;
  }
}

/* ============ reduced motion ============ */
@media (prefers-reduced-motion: reduce) {
  .psc-card,
  .psc-card.is-tilting {
    transform: none !important;
    transition: none;
  }
  .psc-stamp {
    animation: none;
    opacity: 0.82;
    transform: rotate(-8deg) scale(1);
  }
  .psc-glow {
    display: none;
  }
  .psc-fade-enter-active,
  .psc-fade-leave-active,
  .psc-fade-enter-active .psc-card,
  .psc-fade-leave-active .psc-card {
    transition: none;
  }
}
</style>
