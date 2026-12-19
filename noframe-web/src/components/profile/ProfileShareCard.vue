<template>
  <Teleport to="body">
    <Transition name="psc-fade">
      <div
        v-if="open"
        class="psc-overlay"
        role="dialog"
        aria-modal="true"
        aria-labelledby="psc-name"
        @click.self="close"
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
            <!-- layered background -->
            <div class="psc-aurora" aria-hidden="true">
              <span class="psc-blob psc-blob--acid"></span>
              <span class="psc-blob psc-blob--teal"></span>
              <span class="psc-blob psc-blob--violet"></span>
              <span class="psc-watermark">{{ initial }}</span>
            </div>
            <div class="psc-grid" aria-hidden="true"></div>
            <div class="psc-noise" aria-hidden="true"></div>
            <div class="psc-scanwrap" aria-hidden="true"><span class="psc-scanline"></span></div>
            <div class="psc-borderflow" aria-hidden="true"></div>
            <div class="psc-spotlight" aria-hidden="true"></div>

            <!-- content -->
            <div class="psc-content">
              <header class="psc-top">
                <div class="psc-brand">
                  <span class="psc-brand-mark" aria-hidden="true"></span>
                  <span class="psc-brand-word">NOFRAME</span>
                </div>
                <div class="psc-cardmeta">
                  <span class="psc-personal-label">PERSONAL CARD</span>
                  <span class="psc-serial">{{ serial }}</span>
                </div>
              </header>

              <div class="psc-main">
                <div class="psc-avatar" :class="{ online: isOnline }">
                  <span class="psc-avatar-fallback">{{ initial }}</span>
                  <img
                    v-if="profile?.avatar"
                    :src="profile?.avatar"
                    :alt="displayName"
                    class="psc-avatar-img"
                  />
                  <span v-if="isOnline" class="psc-online-dot" aria-hidden="true"></span>
                </div>
                <div class="psc-identity">
                  <h2 id="psc-name" class="psc-name">{{ displayName }}</h2>
                  <p class="psc-handle">
                    <span>@{{ profile?.username }}</span>
                    <span v-if="locationText" class="psc-loc">IP {{ locationText }}</span>
                  </p>
                  <p class="psc-bio">{{ bioText }}</p>
                </div>
              </div>

              <div class="psc-stats">
                <div class="psc-stats-group">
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
                    <span class="psc-stat-value" :class="{ online: isOnline }">{{ onlineText }}</span>
                  </div>
                </div>
                <div class="psc-footer-mark">NOFRAME · DIGITAL LAB</div>
              </div>
            </div>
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
            <button type="button" class="psc-btn" @click="copyLink">
              <Check v-if="copied" :size="15" aria-hidden="true" />
              <Copy v-else :size="15" aria-hidden="true" />
              <span>{{ copied ? '已复制' : '复制链接' }}</span>
            </button>
            <button v-if="canShare" type="button" class="psc-btn" @click="share">
              <Share2 :size="15" aria-hidden="true" />
              <span>系统分享</span>
            </button>
            <button type="button" class="psc-btn psc-btn--ghost" @click="close">
              <X :size="15" aria-hidden="true" />
              <span>关闭</span>
            </button>
          </div>
          <p v-if="exportError" class="psc-error" role="status">{{ exportError }}</p>
        </div>
      </div>
    </Transition>
  </Teleport>
</template>

<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, ref, watch } from 'vue'
import { Check, Copy, Download, Share2, X } from 'lucide-vue-next'
import { toPng } from 'html-to-image'
import { useBodyScrollLock } from '@/composables/useBodyScrollLock'
import type { UserProfileVO } from '@/api/user'

const props = defineProps<{
  open: boolean
  profile: UserProfileVO | null
  profileUrl: string
}>()

const emit = defineEmits<{ (e: 'close'): void }>()

useBodyScrollLock(() => props.open)

const cardRef = ref<HTMLDivElement | null>(null)
const primaryRef = ref<HTMLButtonElement | null>(null)

const exporting = ref(false)
const tilting = ref(false)
const copied = ref(false)
const exportError = ref('')

const cardYear = new Date().getFullYear()
const MAX_TILT = 7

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
  return bio || '这个人很神秘，还没有写简介。'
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

const canShare = computed(
  () => typeof navigator !== 'undefined' && typeof navigator.share === 'function',
)

/* -------------------- 3D tilt + cursor spotlight -------------------- */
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
  const rotateX = (0.5 - py) * MAX_TILT * 2
  const rotateY = (px - 0.5) * MAX_TILT * 2
  el.style.setProperty('--rx', `${rotateX.toFixed(2)}deg`)
  el.style.setProperty('--ry', `${rotateY.toFixed(2)}deg`)
  el.style.setProperty('--mx', `${(px * 100).toFixed(2)}%`)
  el.style.setProperty('--my', `${(py * 100).toFixed(2)}%`)
  tilting.value = true
}

function onLeave() {
  const el = cardRef.value
  tilting.value = false
  if (!el) return
  el.style.setProperty('--rx', '0deg')
  el.style.setProperty('--ry', '0deg')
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
    if (open) {
      window.addEventListener('keydown', onKeydown)
      void nextTick(() => primaryRef.value?.focus())
    } else {
      window.removeEventListener('keydown', onKeydown)
      // 复位状态，避免下次打开残留
      exportError.value = ''
      copied.value = false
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
  // 取消 3D 倾斜与动画后再导出，避免旋转/漂浮被截入图片
  await nextTick()

  const options = {
    pixelRatio: 2,
    cacheBust: true,
    backgroundColor: '#0b0c0a',
  }

  try {
    const dataUrl = await toPng(el, options)
    triggerDownload(dataUrl)
  } catch {
    // 首次失败多为跨域头像导致，重试时排除 <img> 节点，让字母占位显示
    try {
      const dataUrl = await toPng(el, {
        ...options,
        filter: (node: HTMLElement) => node.tagName !== 'IMG',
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
@property --psc-angle {
  syntax: '<angle>';
  initial-value: 0deg;
  inherits: false;
}

.psc-overlay {
  position: fixed;
  inset: 0;
  z-index: 1300;
  display: grid;
  place-items: center;
  padding: 24px 16px;
  overflow-y: auto;
  background: rgb(6 7 6 / 0.72);
  backdrop-filter: blur(9px);
  -webkit-backdrop-filter: blur(9px);
}

.psc-stage {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 18px;
  width: min(720px, calc(100vw - 32px));
  margin: auto;
}

/* ============ card shell ============ */
.psc-card {
  --p-paper: 242 239 233;
  --p-acid: 200 255 46;
  --p-teal: 31 191 154;
  --p-violet: 168 132 255;
  --p-base: 11 12 10;
  --mx: 50%;
  --my: 50%;
  --rx: 0deg;
  --ry: 0deg;
  position: relative;
  width: 100%;
  min-height: 360px;
  color: rgb(var(--p-paper));
  background: #0b0c0a;
  border: 1px solid rgb(var(--p-acid) / 0.32);
  border-radius: 24px;
  box-shadow:
    0 0 0 1px rgb(var(--p-acid) / 0.06),
    0 24px 70px -28px rgb(var(--p-acid) / 0.22),
    0 50px 120px -40px rgb(0 0 0 / 0.92),
    inset 0 1px 0 rgb(var(--p-paper) / 0.06);
  transform: perspective(1200px) rotateX(var(--rx)) rotateY(var(--ry));
  transform-style: preserve-3d;
  transition: transform 0.6s cubic-bezier(0.22, 1, 0.36, 1);
  will-change: transform;
}
.psc-card.is-tilting {
  transition: transform 0.1s ease-out;
}
.psc-card.is-exporting {
  transform: none !important;
  transform-style: flat !important;
  transition: none !important;
}
.psc-card.is-exporting * {
  animation: none !important;
  transition: none !important;
}
.psc-card.is-exporting .psc-spotlight {
  opacity: 0 !important;
}

/* ============ aurora / watermark (clipped) ============ */
.psc-aurora {
  position: absolute;
  inset: 0;
  border-radius: inherit;
  overflow: hidden;
  transform: translateZ(0);
  pointer-events: none;
}
.psc-blob {
  position: absolute;
  border-radius: 50%;
  filter: blur(54px);
  opacity: 0.55;
  will-change: transform;
}
.psc-blob--acid {
  width: 300px;
  height: 300px;
  top: -80px;
  left: -60px;
  background: radial-gradient(circle at 30% 30%, rgb(var(--p-acid) / 0.9), transparent 68%);
  animation: psc-float-a 14s ease-in-out infinite;
}
.psc-blob--teal {
  width: 320px;
  height: 320px;
  right: -70px;
  top: -40px;
  background: radial-gradient(circle at 60% 40%, rgb(var(--p-teal) / 0.75), transparent 70%);
  animation: psc-float-b 17s ease-in-out infinite;
}
.psc-blob--violet {
  width: 340px;
  height: 340px;
  bottom: -140px;
  left: 28%;
  background: radial-gradient(circle at 50% 50%, rgb(var(--p-violet) / 0.55), transparent 72%);
  animation: psc-float-c 20s ease-in-out infinite;
}
@keyframes psc-float-a {
  0%, 100% { transform: translate3d(0, 0, 0) scale(1); }
  50% { transform: translate3d(40px, 30px, 0) scale(1.12); }
}
@keyframes psc-float-b {
  0%, 100% { transform: translate3d(0, 0, 0) scale(1); }
  50% { transform: translate3d(-36px, 26px, 0) scale(1.08); }
}
@keyframes psc-float-c {
  0%, 100% { transform: translate3d(0, 0, 0) scale(1); }
  50% { transform: translate3d(28px, -28px, 0) scale(1.14); }
}

.psc-watermark {
  position: absolute;
  right: -26px;
  bottom: -70px;
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 340px;
  font-weight: 700;
  line-height: 1;
  color: rgb(var(--p-acid) / 1);
  opacity: 0.06;
  filter: blur(1.5px);
  user-select: none;
}

/* ============ grid / noise ============ */
.psc-grid {
  position: absolute;
  inset: 0;
  border-radius: inherit;
  pointer-events: none;
  background-image:
    linear-gradient(rgb(var(--p-paper) / 0.05) 1px, transparent 1px),
    linear-gradient(90deg, rgb(var(--p-paper) / 0.05) 1px, transparent 1px);
  background-size: 34px 34px;
  -webkit-mask-image: radial-gradient(circle at 42% 34%, #000 0%, transparent 82%);
  mask-image: radial-gradient(circle at 42% 34%, #000 0%, transparent 82%);
  opacity: 0.7;
}
.psc-noise {
  position: absolute;
  inset: 0;
  border-radius: inherit;
  pointer-events: none;
  opacity: 0.05;
  background-image: url("data:image/svg+xml,%3Csvg viewBox='0 0 200 200' xmlns='http://www.w3.org/2000/svg'%3E%3Cfilter id='n'%3E%3CfeTurbulence type='fractalNoise' baseFrequency='0.9' numOctaves='3' stitchTiles='stitch'/%3E%3C/filter%3E%3Crect width='100%25' height='100%25' filter='url(%23n)'/%3E%3C/svg%3E");
}

/* ============ scanline ============ */
.psc-scanwrap {
  position: absolute;
  inset: 0;
  border-radius: inherit;
  overflow: hidden;
  pointer-events: none;
}
.psc-scanline {
  position: absolute;
  left: 0;
  right: 0;
  height: 42%;
  background: linear-gradient(
    to bottom,
    transparent,
    rgb(var(--p-acid) / 0.06) 46%,
    rgb(var(--p-acid) / 0.16) 50%,
    rgb(var(--p-acid) / 0.06) 54%,
    transparent
  );
  animation: psc-scan 6.5s linear infinite;
}
@keyframes psc-scan {
  0% { transform: translateY(-120%); }
  100% { transform: translateY(320%); }
}

/* ============ conic border flow ============ */
.psc-borderflow {
  position: absolute;
  inset: 0;
  border-radius: inherit;
  padding: 1.4px;
  pointer-events: none;
  background: conic-gradient(
    from var(--psc-angle),
    transparent 0deg,
    rgb(var(--p-acid) / 0.9) 40deg,
    rgb(var(--p-teal) / 0.6) 90deg,
    transparent 140deg,
    transparent 360deg
  );
  -webkit-mask:
    linear-gradient(#000 0 0) content-box,
    linear-gradient(#000 0 0);
  -webkit-mask-composite: xor;
  mask:
    linear-gradient(#000 0 0) content-box,
    linear-gradient(#000 0 0);
  mask-composite: exclude;
  animation: psc-spin 5.5s linear infinite;
}
@keyframes psc-spin {
  to { --psc-angle: 360deg; }
}

/* ============ cursor spotlight / holo sheen ============ */
.psc-spotlight {
  position: absolute;
  inset: 0;
  border-radius: inherit;
  pointer-events: none;
  opacity: 0;
  transition: opacity 0.35s ease;
  mix-blend-mode: screen;
  background:
    radial-gradient(
      260px circle at var(--mx) var(--my),
      rgb(var(--p-acid) / 0.16),
      transparent 62%
    ),
    radial-gradient(
      560px circle at var(--mx) var(--my),
      rgb(255 255 255 / 0.06),
      transparent 58%
    );
}
.psc-card.is-tilting .psc-spotlight {
  opacity: 1;
}

/* ============ content ============ */
.psc-content {
  position: relative;
  z-index: 2;
  display: flex;
  flex-direction: column;
  min-height: 360px;
  padding: 30px 34px 28px;
  transform: translateZ(34px);
  transform-style: preserve-3d;
}
.psc-top {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
}
.psc-brand {
  display: flex;
  align-items: center;
  gap: 10px;
}
.psc-brand-mark {
  width: 15px;
  height: 15px;
  border-radius: 3px;
  background: rgb(var(--p-acid));
  box-shadow: 0 0 14px rgb(var(--p-acid) / 0.7);
  transform: translateZ(14px);
}
.psc-brand-word {
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 15px;
  font-weight: 700;
  letter-spacing: 0.24em;
}
.psc-cardmeta {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 5px;
  text-align: right;
}
.psc-personal-label {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.34em;
  color: rgb(var(--p-paper) / 0.42);
}
.psc-serial {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  letter-spacing: 0.14em;
  color: rgb(var(--p-acid) / 0.85);
}

.psc-main {
  display: flex;
  align-items: center;
  gap: 26px;
  margin: 34px 0 30px;
  flex: 1;
}
.psc-avatar {
  position: relative;
  flex: none;
  display: grid;
  place-items: center;
  width: 100px;
  height: 100px;
  border-radius: 999px;
  overflow: hidden;
  border: 2px solid rgb(var(--p-acid) / 0.55);
  background: rgb(var(--p-acid) / 0.12);
  color: rgb(var(--p-acid));
  box-shadow:
    0 0 0 4px rgb(var(--p-acid) / 0.08),
    0 0 30px rgb(var(--p-acid) / 0.25);
  transform: translateZ(50px);
}
.psc-avatar-fallback {
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 40px;
  font-weight: 700;
  line-height: 1;
}
.psc-avatar-img {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.psc-online-dot {
  position: absolute;
  right: 4px;
  bottom: 4px;
  width: 16px;
  height: 16px;
  border-radius: 999px;
  background: rgb(var(--p-acid));
  border: 2.5px solid #0b0c0a;
  box-shadow: 0 0 12px rgb(var(--p-acid) / 0.9);
}
.psc-identity {
  min-width: 0;
  transform: translateZ(24px);
}
.psc-name {
  margin: 0;
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 34px;
  font-weight: 700;
  line-height: 1.08;
  letter-spacing: -0.02em;
  word-break: break-word;
  background: linear-gradient(120deg, rgb(var(--p-paper)) 12%, rgb(var(--p-acid)) 100%);
  -webkit-background-clip: text;
  background-clip: text;
  color: transparent;
}
.psc-handle {
  margin: 8px 0 0;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 11px;
  letter-spacing: 0.08em;
  color: rgb(var(--p-paper) / 0.5);
}
.psc-loc {
  margin-left: 14px;
  color: rgb(var(--p-paper) / 0.62);
}
.psc-bio {
  max-width: 420px;
  margin: 14px 0 0;
  font-size: 13px;
  line-height: 1.7;
  color: rgb(var(--p-paper) / 0.62);
}

/* ============ bottom stats ============ */
.psc-stats {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 18px;
  padding-top: 20px;
  border-top: 1px solid rgb(var(--p-paper) / 0.12);
  transform: translateZ(18px);
}
.psc-stats-group {
  display: flex;
  flex-wrap: wrap;
  gap: 28px;
}
.psc-stat {
  display: flex;
  flex-direction: column;
  gap: 6px;
}
.psc-stat-label {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 8px;
  letter-spacing: 0.2em;
  color: rgb(var(--p-paper) / 0.36);
}
.psc-stat-value {
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 18px;
  font-weight: 600;
  line-height: 1;
  color: rgb(var(--p-paper) / 0.92);
}
.psc-stat-value.online {
  color: rgb(var(--p-acid));
  text-shadow: 0 0 14px rgb(var(--p-acid) / 0.6);
}
.psc-footer-mark {
  flex: none;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 8px;
  letter-spacing: 0.18em;
  color: rgb(var(--p-paper) / 0.32);
  white-space: nowrap;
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
  border-radius: 999px;
  border: 1px solid rgb(200 255 46 / 0.22);
  background: rgb(20 22 18 / 0.72);
  backdrop-filter: blur(10px);
  -webkit-backdrop-filter: blur(10px);
  color: rgb(242 239 233 / 0.82);
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 11px;
  letter-spacing: 0.1em;
  cursor: pointer;
  transition: border-color 0.2s, color 0.2s, background-color 0.2s, transform 0.15s;
}
.psc-btn:hover {
  border-color: rgb(200 255 46 / 0.55);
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
  border-color: rgb(200 255 46);
  background: rgb(200 255 46);
  color: #0b0c0a;
  font-weight: 600;
}
.psc-btn--primary:hover {
  color: #0b0c0a;
  filter: brightness(1.06);
}
.psc-btn--primary:disabled {
  filter: none;
}
.psc-btn--primary:hover {
  border-color: rgb(200 255 46);
}
.psc-btn--ghost {
  border-color: rgb(242 239 233 / 0.18);
  background: transparent;
  color: rgb(242 239 233 / 0.6);
}
.psc-btn--ghost:hover {
  border-color: rgb(200 255 46 / 0.5);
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
  transform: translateY(16px) scale(0.96);
}

/* ============ responsive ============ */
@media (max-width: 640px) {
  .psc-overlay {
    padding: 18px 10px;
  }
  .psc-content {
    min-height: 0;
    padding: 22px 20px 20px;
  }
  .psc-main {
    gap: 18px;
    margin: 26px 0 24px;
  }
  .psc-avatar {
    width: 76px;
    height: 76px;
  }
  .psc-avatar-fallback {
    font-size: 30px;
  }
  .psc-name {
    font-size: 26px;
  }
  .psc-watermark {
    font-size: 220px;
    bottom: -40px;
  }
  .psc-stats {
    flex-direction: column;
    align-items: flex-start;
    gap: 14px;
  }
  .psc-stats-group {
    gap: 20px;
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
  .psc-blob,
  .psc-scanline,
  .psc-borderflow {
    animation: none;
  }
  .psc-spotlight {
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
