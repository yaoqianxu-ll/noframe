<template>
  <Teleport to="body">
    <Transition name="fade">
      <div v-if="open" class="loc-mask" @click.self="close">
        <div class="loc-shell" role="dialog" aria-modal="true" aria-label="查看位置">
          <header class="loc-head">
            <div>
              <p class="eyebrow">LOCATION / 位置</p>
              <h3>{{ locationName || '共享位置' }}</h3>
            </div>
            <button type="button" class="loc-close" aria-label="关闭" @click="close">
              <X :size="18" />
            </button>
          </header>

          <div class="loc-body">
            <template v-if="hasLocation">
              <div v-if="ak && !error" ref="mapEl" class="map-canvas" />
              <div v-else class="loc-fallback">
                <MapPin :size="28" />
                <p>{{ error || '后台未配置百度地图 AK，仍可通过下方按钮在百度地图中查看。' }}</p>
              </div>
              <div class="loc-detail">
                <strong>{{ locationName || '位置' }}</strong>
                <p>{{ displayAddress || '未填写详细地址' }}</p>
                <p class="loc-coords">
                  <span>BD-09</span>
                  <code>{{ coordLabel }}</code>
                </p>
              </div>
            </template>
            <div v-else class="loc-fallback">
              <MapPin :size="28" />
              <p>位置信息不完整。</p>
            </div>
          </div>

          <footer class="loc-foot">
            <button type="button" class="loc-btn ghost" @click="close">关闭</button>
            <a
              v-if="hasLocation"
              class="loc-btn primary"
              :href="mapLink"
              target="_blank"
              rel="noopener noreferrer"
            >
              <ExternalLink :size="14" /> 在百度地图中打开
            </a>
          </footer>
        </div>
      </div>
    </Transition>
  </Teleport>
</template>

<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, ref, watch } from 'vue'
import { ExternalLink, MapPin, X } from 'lucide-vue-next'
import { useBodyScrollLock } from '@/composables/useBodyScrollLock'
import {
  baiduMapLink,
  composeDetailedBaiduAddress,
  loadBaiduMap,
  pickNearestBaiduPoi,
} from '@/utils/baiduMap'
import type { ChatLocationExtra } from '@/api/chat'

const props = defineProps<{
  open: boolean
  ak: string
  location: ChatLocationExtra | null
}>()
const emit = defineEmits<{ (e: 'close'): void }>()

const mapEl = ref<HTMLElement>()
const error = ref('')
const hasLocation = computed(() => !!props.location
  && Number.isFinite(props.location.lat)
  && Number.isFinite(props.location.lng))
const locationName = computed(() => props.location?.name || '')
const locationAddress = computed(() => props.location?.address || '')
const resolvedAddress = ref('')
const displayAddress = computed(() => {
  const candidates = [resolvedAddress.value, locationAddress.value]
    .filter((value): value is string => Boolean(value && value.trim()))
  return candidates.sort((a, b) => b.length - a.length)[0] || ''
})
const coordLabel = computed(() => (props.location
  ? `${props.location.lat.toFixed(6)}, ${props.location.lng.toFixed(6)}`
  : ''))
const mapLink = computed(() => {
  if (!hasLocation.value) return ''
  const location = props.location
  if (!location) return ''
  return baiduMapLink(location.lat, location.lng, location.name, displayAddress.value || location.address)
})

let map: any = null
let marker: any = null
let geocodeToken = 0

useBodyScrollLock(() => props.open)

watch(
  () => props.open,
  async (open) => {
    if (!open) {
      destroyMap()
      return
    }
    error.value = ''
    resolvedAddress.value = ''
    geocodeToken += 1
    await nextTick()
    await initMap()
  },
)

watch(
  () => props.ak,
  async (ak) => {
    if (!props.open || !ak || map) return
    await nextTick()
    await initMap()
  },
)

async function initMap() {
  if (!props.ak || !hasLocation.value) return
  try {
    await loadBaiduMap(props.ak)
    const BMapGL = window.BMapGL
    if (!BMapGL) throw new Error('百度地图初始化失败')
    if (!mapEl.value) return
    destroyMap()
    const location = props.location!
    map = new BMapGL.Map(mapEl.value, { enableMapClick: false })
    const center = new BMapGL.Point(location.lng, location.lat)
    map.centerAndZoom(center, 17)
    map.enableScrollWheelZoom(true)
    marker = new BMapGL.Marker(center)
    map.addOverlay(marker)

    // 旧消息可能只存了省市区，打开时反查一次更详细的地址与附近 POI
    const token = geocodeToken
    const geocoder = new BMapGL.Geocoder()
    geocoder.getLocation(center, (result: any) => {
      if (!props.open || token !== geocodeToken || !result) return
      const poi = pickNearestBaiduPoi(result.surroundingPois)
      resolvedAddress.value = composeDetailedBaiduAddress(
        result.addressComponents,
        result.address,
        poi,
      ).slice(0, 200)
    })
  } catch (e) {
    error.value = (e as Error).message
  }
}

function close() {
  emit('close')
}

function destroyMap() {
  try {
    map?.clearOverlays?.()
    map?.destroy?.()
  } catch {
    // 忽略地图销毁异常
  }
  map = null
  marker = null
}

onBeforeUnmount(destroyMap)
</script>

<style scoped>
.loc-mask {
  position: fixed;
  inset: 0;
  z-index: 210;
  display: grid;
  place-items: center;
  padding: 20px;
  background: rgb(0 0 0 / 0.82);
  backdrop-filter: blur(8px);
  overscroll-behavior: contain;
}
.loc-shell {
  display: flex;
  width: min(720px, 96vw);
  max-height: 92vh;
  flex-direction: column;
  border: 1px solid rgb(var(--paper-rgb) / 0.18);
  background: rgb(var(--ink-rgb));
  box-shadow: 0 30px 120px rgb(0 0 0 / 0.6);
}
.loc-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  padding: 14px 18px;
  border-bottom: 1px solid rgb(var(--paper-rgb) / 0.1);
}
.loc-head h3 {
  margin: 4px 0 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 18px;
  font-weight: 600;
}
.loc-close {
  display: grid;
  width: 34px;
  height: 34px;
  place-items: center;
  border: 1px solid rgb(var(--paper-rgb) / 0.14);
  color: rgb(var(--paper-rgb) / 0.62);
}
.loc-close:hover {
  color: rgb(var(--acid-rgb));
  border-color: rgb(var(--acid-rgb) / 0.5);
}
.loc-body {
  display: flex;
  min-height: 0;
  flex: 1;
  flex-direction: column;
  gap: 14px;
  overflow-y: auto;
  padding: 16px 18px;
}
.map-canvas {
  width: 100%;
  height: 340px;
  flex: none;
  border: 1px solid rgb(var(--paper-rgb) / 0.12);
  background: rgb(var(--paper-rgb) / 0.04);
}
.loc-fallback {
  display: flex;
  min-height: 180px;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 12px;
  padding: 26px;
  text-align: center;
  color: rgb(var(--paper-rgb) / 0.45);
  border: 1px dashed rgb(var(--paper-rgb) / 0.16);
}
.loc-fallback p {
  max-width: 360px;
  margin: 0;
  font-size: 12px;
  line-height: 1.8;
}
.loc-detail {
  display: flex;
  flex-direction: column;
  gap: 5px;
}
.loc-detail strong {
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 15px;
}
.loc-detail p {
  margin: 0;
  font-size: 12px;
  line-height: 1.6;
  color: rgb(var(--paper-rgb) / 0.5);
}
.loc-coords {
  display: flex;
  align-items: center;
  gap: 8px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  color: rgb(var(--paper-rgb) / 0.32) !important;
}
.loc-coords code {
  color: rgb(var(--acid-rgb) / 0.7);
}
.loc-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 14px 18px;
  border-top: 1px solid rgb(var(--paper-rgb) / 0.1);
}
.loc-btn {
  display: inline-flex;
  height: 34px;
  align-items: center;
  gap: 6px;
  padding: 0 12px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.08em;
  transition: color 0.2s, border-color 0.2s;
}
.loc-btn.ghost {
  border: 1px solid rgb(var(--paper-rgb) / 0.16);
  color: rgb(var(--paper-rgb) / 0.55);
}
.loc-btn.ghost:hover {
  color: rgb(var(--acid-rgb));
  border-color: rgb(var(--acid-rgb) / 0.45);
}
.loc-btn.primary {
  background: rgb(var(--acid-rgb));
  color: rgb(var(--on-acid-rgb));
}
.fade-enter-active,
.fade-leave-active {
  transition: opacity 0.2s;
}
.fade-enter-from,
.fade-leave-to {
  opacity: 0;
}
@media (max-width: 640px) {
  .loc-mask {
    padding: 10px;
  }
  .loc-shell {
    width: 100%;
    max-height: 94vh;
  }
  .map-canvas {
    height: 250px;
  }
}
</style>
