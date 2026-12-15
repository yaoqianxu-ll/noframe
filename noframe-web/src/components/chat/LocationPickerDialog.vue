<template>
  <Teleport to="body">
    <Transition name="fade">
      <div v-if="open" class="loc-mask" @click.self="close">
        <div class="loc-shell" role="dialog" aria-modal="true" aria-label="发送位置">
          <header class="loc-head">
            <div>
              <p class="eyebrow">SHARE LOCATION</p>
              <h3>发送位置</h3>
            </div>
            <button type="button" class="loc-close" aria-label="关闭" @click="close">
              <X :size="18" />
            </button>
          </header>

          <div class="loc-body">
            <div v-if="!ak" class="loc-empty">
              <MapPin :size="26" />
              <p>管理员尚未在「站点配置 → 地图配置」中填写百度地图 AK。</p>
            </div>
            <template v-else>
              <div ref="mapEl" class="map-canvas" />
              <p v-if="error" class="loc-error">{{ error }}</p>
              <div class="loc-form">
                <label class="loc-row">
                  <span>名称</span>
                  <input v-model="name" maxlength="64" placeholder="例如：公司楼下、约饭地点" />
                </label>
                <label class="loc-row">
                  <span>地址</span>
                  <input v-model="address" maxlength="200" placeholder="点击地图选择位置，或定位到当前位置" />
                </label>
              </div>
              <p v-if="hasPoint" class="loc-coords">
                <span>BD-09</span>
                <code>{{ pointLabel }}</code>
              </p>
              <p v-else class="loc-tip">在地图上点击选择位置，然后发送。</p>
            </template>
          </div>

          <footer class="loc-foot">
            <button type="button" class="loc-btn ghost" :disabled="!ak || locating" @click="locateMe">
              <LocateFixed :size="14" />
              {{ locating ? '定位中…' : '定位到我的位置' }}
            </button>
            <div class="loc-foot-right">
              <button type="button" class="loc-btn ghost" @click="close">取消</button>
              <button type="button" class="loc-btn primary" :disabled="!ak || !hasPoint" @click="submit">
                发送位置
              </button>
            </div>
          </footer>
        </div>
      </div>
    </Transition>
  </Teleport>
</template>

<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, ref, watch } from 'vue'
import { LocateFixed, MapPin, X } from 'lucide-vue-next'
import { useBodyScrollLock } from '@/composables/useBodyScrollLock'
import {
  composeBaiduAddress,
  composeDetailedBaiduAddress,
  loadBaiduMap,
  pickNearestBaiduPoi,
} from '@/utils/baiduMap'
import type { ChatLocationExtra } from '@/api/chat'

const props = defineProps<{
  open: boolean
  ak: string
}>()
const emit = defineEmits<{
  (e: 'close'): void
  (e: 'send', value: ChatLocationExtra): void
}>()

const mapEl = ref<HTMLElement>()
const error = ref('')
const locating = ref(false)
const name = ref('')
const address = ref('')
const point = ref<{ lat: number; lng: number } | null>(null)
const hasPoint = computed(() => !!point.value)
const pointLabel = computed(() => (point.value
  ? `${point.value.lat.toFixed(6)}, ${point.value.lng.toFixed(6)}`
  : ''))

let map: any = null
let marker: any = null
let geocoder: any = null

useBodyScrollLock(() => props.open)

watch(
  () => props.open,
  async (open) => {
    if (!open) {
      destroyMap()
      return
    }
    error.value = ''
    locating.value = false
    name.value = ''
    address.value = ''
    point.value = null
    await nextTick()
    await initMap()
  },
)

// 打开弹窗时站点配置可能尚未加载完成，AK 到达后补初始化
watch(
  () => props.ak,
  async (ak) => {
    if (!props.open || !ak || map) return
    await nextTick()
    await initMap()
  },
)

async function initMap() {
  if (!props.ak) return
  try {
    await loadBaiduMap(props.ak)
    const BMapGL = window.BMapGL
    if (!BMapGL) throw new Error('百度地图初始化失败')
    if (!mapEl.value) return
    destroyMap()
    map = new BMapGL.Map(mapEl.value, { enableMapClick: false })
    map.centerAndZoom(new BMapGL.Point(116.404, 39.915), 12)
    map.enableScrollWheelZoom(true)
    geocoder = new BMapGL.Geocoder()
    map.addEventListener('click', (event: any) => {
      const latlng = event?.latlng
      if (!latlng) return
      setPoint({ lat: Number(latlng.lat), lng: Number(latlng.lng) }, true)
    })
  } catch (e) {
    error.value = (e as Error).message
  }
}

function setPoint(value: { lat: number; lng: number }, reverse: boolean) {
  if (!map || !window.BMapGL) return
  point.value = value
  const position = new window.BMapGL.Point(value.lng, value.lat)
  if (!marker) {
    marker = new window.BMapGL.Marker(position)
    map.addOverlay(marker)
  } else {
    marker.setPosition(position)
  }
  map.panTo(position)
  if (reverse) reverseGeocode(value)
}

function reverseGeocode(value: { lat: number; lng: number }) {
  if (!geocoder || !window.BMapGL) return
  geocoder.getLocation(new window.BMapGL.Point(value.lng, value.lat), (result: any) => {
    if (!result) return
    const poi = pickNearestBaiduPoi(result.surroundingPois)
    const detailed = composeDetailedBaiduAddress(result.addressComponents, result.address, poi)
    if (detailed) {
      address.value = detailed.slice(0, 200)
    }
    const nextName = poi?.title
      || composeBaiduAddress(result.addressComponents)
      || result.address
      || address.value
    if (nextName) {
      name.value = String(nextName).slice(0, 64)
    }
  })
}

function locateMe() {
  if (!window.BMapGL || locating.value) return
  locating.value = true
  error.value = ''
  try {
    const geolocation = new window.BMapGL.Geolocation()
    geolocation.getCurrentPosition(
      (result: any) => {
        locating.value = false
        if (!result?.point) {
          error.value = '定位失败，请检查浏览器定位权限'
          return
        }
        const value = { lat: Number(result.point.lat), lng: Number(result.point.lng) }
        setPoint(value, false)
        const nextAddress = composeBaiduAddress(result.address) || address.value
        address.value = (nextAddress || '我的位置').slice(0, 200)
        name.value = (nextAddress || '我的位置').slice(0, 64)
        // 定位结果通常只有行政区划，继续逆地理编码补充街道和附近 POI
        reverseGeocode(value)
        map?.setZoom?.(16)
      },
      { enableHighAccuracy: true },
    )
  } catch {
    locating.value = false
    error.value = '定位失败，请检查浏览器定位权限'
  }
}

function submit() {
  if (!point.value) return
  const lat = Number(point.value.lat.toFixed(6))
  const lng = Number(point.value.lng.toFixed(6))
  emit('send', {
    lat,
    lng,
    name: name.value.trim() || address.value.trim() || '位置',
    address: address.value.trim(),
  })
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
  geocoder = null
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
  gap: 12px;
  overflow-y: auto;
  padding: 16px 18px;
}
.map-canvas {
  width: 100%;
  height: 320px;
  flex: none;
  border: 1px solid rgb(var(--paper-rgb) / 0.12);
  background: rgb(var(--paper-rgb) / 0.04);
}
.loc-empty {
  display: flex;
  min-height: 220px;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 12px;
  padding: 30px;
  text-align: center;
  color: rgb(var(--paper-rgb) / 0.45);
  border: 1px dashed rgb(var(--paper-rgb) / 0.16);
}
.loc-empty p {
  max-width: 360px;
  margin: 0;
  font-size: 12px;
  line-height: 1.8;
}
.loc-error {
  margin: 0;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  color: rgb(var(--ember-rgb));
}
.loc-form {
  display: flex;
  flex-direction: column;
  gap: 8px;
}
.loc-row {
  display: flex;
  align-items: center;
  gap: 10px;
}
.loc-row span {
  width: 34px;
  flex: none;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.08em;
  color: rgb(var(--paper-rgb) / 0.4);
}
.loc-row input {
  min-width: 0;
  flex: 1;
  padding: 9px 10px;
  border: 1px solid rgb(var(--paper-rgb) / 0.14);
  background: rgb(var(--paper-rgb) / 0.03);
  color: rgb(var(--paper-rgb));
  font-size: 12px;
  outline: none;
}
.loc-row input:focus {
  border-color: rgb(var(--acid-rgb) / 0.45);
}
.loc-coords {
  display: flex;
  align-items: center;
  gap: 8px;
  margin: 0;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  color: rgb(var(--paper-rgb) / 0.32);
}
.loc-coords code {
  color: rgb(var(--acid-rgb) / 0.7);
}
.loc-tip {
  margin: 0;
  font-size: 11px;
  color: rgb(var(--paper-rgb) / 0.35);
}
.loc-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 14px 18px;
  border-top: 1px solid rgb(var(--paper-rgb) / 0.1);
}
.loc-foot-right {
  display: flex;
  align-items: center;
  gap: 8px;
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
  transition: color 0.2s, border-color 0.2s, opacity 0.2s;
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
.loc-btn:disabled {
  opacity: 0.4;
  cursor: not-allowed;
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
    height: 240px;
  }
  .loc-foot {
    align-items: stretch;
    flex-direction: column;
  }
  .loc-foot-right {
    justify-content: flex-end;
  }
}
</style>
