<template>
  <a
    v-if="!hidden"
    ref="elementEl"
    href="/ask"
    class="ai-mascot"
    :class="[{ 'is-retracted': retracted, 'dock-left': dockLeft }, `is-${presence}`]"
    :style="mascotStyle"
    :data-state="presence"
    :aria-label="`打开 ${mascotName}，当前${presenceLabel}`"
    :title="`${mascotName} · ${presenceLabel}`"
    draggable="false"
    @click="onClick"
    @dragstart.prevent
    @pointerdown="onPointerDown"
    @pointermove="onPointerMove"
    @pointerup="finishPointer"
    @pointercancel="finishPointer"
    @mouseenter="onMouseEnter"
    @mouseleave="onMouseLeave"
    @focus="onFocus"
    @blur="onBlur"
  >
    <span class="mascot-tip">问问 {{ mascotName }} ↗</span>
    <span class="mascot-orbit" aria-hidden="true" />
    <span class="mascot-frame">
      <img :src="mascotPortrait" alt="" width="108" height="108" draggable="false" />
    </span>
    <span class="mascot-state" aria-hidden="true">
      <i />
      {{ presenceLabel }}
    </span>
  </a>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useAiPresence } from '@/modules/ai/composables/useAiPresence'
import { useAiStore } from '@/stores/ai.store'

interface Point {
  x: number
  y: number
}

const route = useRoute()
const router = useRouter()
const aiStore = useAiStore()
const { presence, presenceLabel } = useAiPresence()
const mascotName = computed(() => aiStore.payload?.persona?.name || 'NOFRAME AI')
const mascotPortrait = computed(() => aiStore.payload?.persona?.portrait || '/media/agent/agent.gif')
const hidden = computed(() => ['ask', 'studio', 'chat', 'notifications'].includes(String(route.name)))

const RETRACT_DELAY = 5000
const POSITION_STORAGE = 'noframe_ai_mascot_position_v1'

const elementEl = ref<HTMLAnchorElement | null>(null)
const viewportWidth = ref(typeof window === 'undefined' ? 1280 : window.innerWidth)
const viewportHeight = ref(typeof window === 'undefined' ? 800 : window.innerHeight)
const retracted = ref(false)
const dockLeft = ref(false)
const dockShift = ref(0)
const dragging = ref(false)
const hovered = ref(false)

function fallbackSize() {
  return viewportWidth.value <= 640 ? 86 : 108
}

function defaultPosition(): Point {
  const size = fallbackSize()
  const marginX = viewportWidth.value <= 640 ? 14 : 24
  const marginY = viewportWidth.value <= 640 ? 16 : 24
  return {
    x: Math.max(0, viewportWidth.value - size - marginX),
    y: Math.max(0, viewportHeight.value - size - marginY),
  }
}

function readStoredPosition(): Point | null {
  try {
    const raw = localStorage.getItem(POSITION_STORAGE)
    if (!raw) return null
    const parsed = JSON.parse(raw) as unknown
    if (
      parsed && typeof parsed === 'object'
      && typeof (parsed as Point).x === 'number'
      && typeof (parsed as Point).y === 'number'
      && Number.isFinite((parsed as Point).x)
      && Number.isFinite((parsed as Point).y)
    ) {
      return { x: (parsed as Point).x, y: (parsed as Point).y }
    }
  } catch {
    // ignore invalid storage
  }
  return null
}

function clampRaw(point: Point): Point {
  if (typeof window === 'undefined') return point
  const size = fallbackSize()
  return {
    x: Math.min(Math.max(0, point.x), Math.max(0, window.innerWidth - size)),
    y: Math.min(Math.max(0, point.y), Math.max(0, window.innerHeight - size)),
  }
}

function clampPosition(x: number, y: number): Point {
  const el = elementEl.value
  const width = el?.offsetWidth || fallbackSize()
  const height = el?.offsetHeight || fallbackSize()
  const maxX = Math.max(0, window.innerWidth - width)
  const maxY = Math.max(0, window.innerHeight - height)
  return {
    x: Math.min(Math.max(0, x), maxX),
    y: Math.min(Math.max(0, y), maxY),
  }
}

const position = ref<Point>(clampRaw(readStoredPosition() ?? defaultPosition()))

let retractTimer: number | null = null
let activePointerId: number | null = null
let dragStart = { pointerX: 0, pointerY: 0, originX: 0, originY: 0 }
let movedDistance = 0
let suppressClick = false

function savePosition() {
  try {
    localStorage.setItem(POSITION_STORAGE, JSON.stringify(position.value))
  } catch {
    // ignore storage errors
  }
}

const mascotStyle = computed(() => ({
  left: `${position.value.x}px`,
  top: `${position.value.y}px`,
  '--dock-shift': `${dockShift.value}px`,
}))

function updateDockSide() {
  const width = elementEl.value?.offsetWidth || fallbackSize()
  const peek = window.innerWidth <= 640 ? 44 : 56
  dockLeft.value = position.value.x + width / 2 < window.innerWidth / 2
  dockShift.value = dockLeft.value
    ? peek - width - position.value.x
    : window.innerWidth - peek - position.value.x
}

function clearRetractTimer() {
  if (retractTimer !== null) {
    window.clearTimeout(retractTimer)
    retractTimer = null
  }
}

function scheduleRetract() {
  clearRetractTimer()
  retractTimer = window.setTimeout(() => {
    retractTimer = null
    if (hovered.value || dragging.value) return
    updateDockSide()
    retracted.value = true
  }, RETRACT_DELAY)
}

function openFromEdge() {
  hovered.value = true
  clearRetractTimer()
  retracted.value = false
}

function onMouseEnter() {
  openFromEdge()
}

function onMouseLeave() {
  hovered.value = false
  scheduleRetract()
}

function onFocus() {
  clearRetractTimer()
  retracted.value = false
}

function onBlur() {
  scheduleRetract()
}

function onPointerDown(event: PointerEvent) {
  if (event.pointerType === 'mouse' && event.button !== 0) return
  clearRetractTimer()
  retracted.value = false
  activePointerId = event.pointerId
  movedDistance = 0
  suppressClick = false
  dragStart = {
    pointerX: event.clientX,
    pointerY: event.clientY,
    originX: position.value.x,
    originY: position.value.y,
  }
  elementEl.value?.setPointerCapture?.(event.pointerId)
}

function onPointerMove(event: PointerEvent) {
  if (activePointerId !== event.pointerId) return
  const dx = event.clientX - dragStart.pointerX
  const dy = event.clientY - dragStart.pointerY
  movedDistance = Math.max(movedDistance, Math.hypot(dx, dy))
  if (!dragging.value && movedDistance <= 5) return
  if (!dragging.value) {
    dragging.value = true
    event.preventDefault()
  }
  position.value = clampPosition(dragStart.originX + dx, dragStart.originY + dy)
  updateDockSide()
  scheduleRetract()
}

function finishPointer(event: PointerEvent) {
  if (activePointerId !== event.pointerId) return
  activePointerId = null
  try {
    elementEl.value?.releasePointerCapture?.(event.pointerId)
  } catch {
    // pointer capture may already be released
  }
  if (!dragging.value) return
  dragging.value = false
  suppressClick = true
  savePosition()
  if (event.pointerType !== 'mouse' || !elementEl.value?.matches(':hover')) {
    hovered.value = false
    scheduleRetract()
  }
}

function onClick(event: MouseEvent) {
  if (suppressClick || dragging.value) {
    suppressClick = false
    event.preventDefault()
    return
  }
  if (event.metaKey || event.ctrlKey || event.shiftKey || event.altKey) {
    return
  }
  event.preventDefault()
  void router.push('/ask')
}

function handleResize() {
  viewportWidth.value = window.innerWidth
  viewportHeight.value = window.innerHeight
  position.value = clampPosition(position.value.x, position.value.y)
  updateDockSide()
}

onMounted(() => {
  viewportWidth.value = window.innerWidth
  viewportHeight.value = window.innerHeight
  position.value = clampPosition(position.value.x, position.value.y)
  updateDockSide()
  window.addEventListener('resize', handleResize)
  scheduleRetract()
})

onBeforeUnmount(() => {
  clearRetractTimer()
  window.removeEventListener('resize', handleResize)
})
</script>

<style scoped>
.ai-mascot {
  --mascot-state-color: rgb(var(--acid-rgb));
  position: fixed;
  z-index: 70;
  display: block;
  width: 108px;
  height: 108px;
  cursor: grab;
  text-decoration: none;
  touch-action: none;
  user-select: none;
  transition: transform 0.32s cubic-bezier(0.22, 1, 0.36, 1);
  will-change: transform;
}
.ai-mascot.is-thinking {
  --mascot-state-color: rgb(245 158 11);
}
.ai-mascot.is-speaking {
  --mascot-state-color: rgb(34 197 94);
}
.ai-mascot:active {
  cursor: grabbing;
}
.ai-mascot.is-retracted {
  transform: translateX(var(--dock-shift, 0px));
}
.mascot-frame {
  position: relative;
  display: block;
  width: 100%;
  height: 100%;
  filter: drop-shadow(0 14px 26px rgb(0 0 0 / 0.35));
  transition: transform 0.25s cubic-bezier(0.22, 1, 0.36, 1), filter 0.25s;
}
.mascot-frame img {
  display: block;
  width: 100%;
  height: 100%;
  object-fit: contain;
  transform: scale(1.12);
  pointer-events: none;
  user-select: none;
}
.mascot-orbit {
  position: absolute;
  z-index: -1;
  inset: -7px;
  border: 1px dashed transparent;
  border-radius: 999px;
  opacity: 0;
  pointer-events: none;
  transition: opacity 0.2s;
}
.ai-mascot.is-thinking .mascot-orbit {
  border-color: color-mix(in srgb, var(--mascot-state-color) 62%, transparent);
  opacity: 1;
  animation: mascot-orbit-spin 2.2s linear infinite;
}
.ai-mascot.is-speaking .mascot-orbit {
  border-color: color-mix(in srgb, var(--mascot-state-color) 68%, transparent);
  opacity: 1;
  box-shadow: 0 0 26px color-mix(in srgb, var(--mascot-state-color) 25%, transparent);
  animation: mascot-speak-pulse 0.9s ease-in-out infinite alternate;
}
.mascot-state {
  position: absolute;
  bottom: -2px;
  left: 50%;
  display: inline-flex;
  align-items: center;
  gap: 5px;
  padding: 4px 8px;
  border: 1px solid rgb(var(--paper-rgb) / 0.14);
  border-radius: 999px;
  background: rgb(var(--surface-rgb) / 0.92);
  box-shadow: 0 8px 22px rgb(0 0 0 / 0.24);
  color: rgb(var(--paper-rgb) / 0.72);
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 8px;
  line-height: 1;
  letter-spacing: 0.05em;
  white-space: nowrap;
  opacity: 0.82;
  pointer-events: none;
  transform: translateX(-50%);
  transition: opacity 0.2s, transform 0.2s;
  backdrop-filter: blur(8px);
}
.mascot-state i {
  width: 5px;
  height: 5px;
  border-radius: 999px;
  background: var(--mascot-state-color);
  box-shadow: 0 0 8px color-mix(in srgb, var(--mascot-state-color) 70%, transparent);
}
.ai-mascot.is-retracted .mascot-state {
  opacity: 0;
}
.ai-mascot:hover .mascot-state {
  opacity: 1;
  transform: translateX(-50%) translateY(-2px);
}
.ai-mascot:hover .mascot-frame,
.ai-mascot:focus-visible .mascot-frame {
  transform: translateY(-4px) scale(1.06) rotate(-2deg);
  filter: drop-shadow(0 18px 32px rgb(var(--acid-rgb) / 0.22));
}
.mascot-tip {
  position: absolute;
  right: 0;
  bottom: calc(100% + 8px);
  padding: 6px 10px;
  border: 1px solid rgb(var(--paper-rgb) / 0.15);
  background: rgb(var(--surface-rgb) / 0.92);
  color: rgb(var(--paper-rgb) / 0.75);
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.08em;
  white-space: nowrap;
  opacity: 0;
  transform: translateY(4px);
  transition: opacity 0.2s, transform 0.2s;
  pointer-events: none;
  backdrop-filter: blur(8px);
}
.ai-mascot.dock-left .mascot-tip {
  right: auto;
  left: 0;
}
.ai-mascot:hover .mascot-tip,
.ai-mascot:focus-visible .mascot-tip {
  opacity: 1;
  transform: translateY(0);
}
@media (max-width: 640px) {
  .ai-mascot {
    width: 86px;
    height: 86px;
  }
  .mascot-tip {
    display: none;
  }
  .mascot-state {
    padding: 3px 6px;
    font-size: 7px;
  }
}
@keyframes mascot-orbit-spin {
  to {
    transform: rotate(360deg);
  }
}
@keyframes mascot-speak-pulse {
  from {
    transform: scale(0.96);
  }
  to {
    transform: scale(1.05);
  }
}
@media (prefers-reduced-motion: reduce) {
  .ai-mascot,
  .mascot-frame,
  .mascot-state {
    transition: none;
  }
  .mascot-orbit {
    animation: none !important;
  }
}
</style>
