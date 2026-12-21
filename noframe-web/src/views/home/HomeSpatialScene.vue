<template>
  <div
    ref="rootRef"
    class="spatial-scene"
    role="group"
    aria-label="内容索引图，可点击文章、作品与实验进入详情"
  >
    <canvas
      ref="canvasRef"
      class="spatial-canvas"
      aria-hidden="true"
      @pointermove="handlePointerMove"
      @pointerleave="handlePointerLeave"
      @click="handleCanvasClick"
    />

    <svg v-if="ready" class="spatial-links" aria-hidden="true">
      <line
        v-for="(item, index) in items"
        :key="item.id"
        :ref="(element) => setLinkRef(element, index)"
        :data-type="item.type"
        :class="{ 'is-active': activeIndex === index }"
      />
    </svg>

    <div v-if="ready" class="spatial-tags" aria-hidden="true">
      <span
        v-for="(item, index) in items"
        :key="item.id"
        :ref="(element) => setTagRef(element, index)"
        class="spatial-tag"
        :class="{ 'is-active': activeIndex === index }"
        :data-type="item.type"
      >
        {{ String(index + 1).padStart(2, '0') }}
      </span>
    </div>

    <div v-if="ready && items.length" class="field-index" aria-label="内容索引">
      <button
        v-for="(item, index) in items"
        :key="item.id"
        type="button"
        class="field-index-row"
        :class="{ 'is-active': activeIndex === index }"
        :data-type="item.type"
        :aria-label="`进入${SPATIAL_TYPE_LABELS[item.type]}：${item.title}`"
        @mouseenter="setHover(index)"
        @mouseleave="clearHover(index)"
        @focus="setHover(index)"
        @blur="clearHover(index)"
        @click="emit('select', item.path)"
      >
        <span class="row-no">{{ String(index + 1).padStart(2, '0') }}</span>
        <span class="row-copy">
          <span class="row-kind">
            {{ SPATIAL_TYPE_LABELS[item.type] }}
            <em v-if="item.meta">{{ item.meta }}</em>
          </span>
          <strong>{{ item.title }}</strong>
        </span>
        <ArrowUpRight :size="12" class="row-arrow" aria-hidden="true" />
      </button>
    </div>

    <div v-if="!ready" class="scene-status" role="status" aria-live="polite">
      <span class="status-dot" aria-hidden="true" />
      <span>正在载入内容索引</span>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref, watch } from 'vue'
import * as THREE from 'three'
import { ArrowUpRight } from 'lucide-vue-next'
import { SPATIAL_TYPE_LABELS, type SpatialItem, type SpatialItemType } from './homeScene'

const props = withDefaults(
  defineProps<{
    items: SpatialItem[]
    particleCount?: number
    isDark?: boolean
  }>(),
  {
    particleCount: 420,
    isDark: true,
  },
)

const emit = defineEmits<{
  select: [path: string]
  unavailable: []
}>()

interface SceneItemNode {
  type: SpatialItemType
  group: THREE.Group
  halo: THREE.Mesh
  glow: THREE.Sprite
  fillMaterial: THREE.MeshStandardMaterial
  edgeMaterial: THREE.LineBasicMaterial
  haloMaterial: THREE.MeshBasicMaterial
  glowMaterial: THREE.SpriteMaterial
  plumbGeometry: THREE.BufferGeometry
  plumbPositions: Float32Array
  plumbMaterial: THREE.LineBasicMaterial
  baseMaterial: THREE.LineBasicMaterial
  baseY: number
  baseRotX: number
  baseRotY: number
  phase: number
  scale: number
  spin: number
  tagMode: 'top' | 'side'
  tagSide: -1 | 1
}

interface ScenePalette {
  acid: number
  ember: number
  teal: number
  particles: number
  grid: number
  ambient: number
  keyLight: number
  fillOpacity: number
  edgeOpacity: number
  haloOpacity: number
  glowOpacity: number
  coreOpacity: number
  surveyOpacity: number
  particleOpacity: number
  particleSize: number
}

const FLOOR_Y = -1
/** 整组节点整体上移，给底部索引留出稳定的阅读区 */
const FIELD_LIFT = 0.65

const rootRef = ref<HTMLElement | null>(null)
const canvasRef = ref<HTMLCanvasElement | null>(null)
const ready = ref(false)
const activeIndex = ref(-1)
const tagRefs: Array<HTMLElement | undefined> = []
const linkRefs: Array<SVGLineElement | undefined> = []
const tagSizes: Array<{ width: number; height: number } | undefined> = []

let renderer: THREE.WebGLRenderer | null = null
let scene: THREE.Scene | null = null
let camera: THREE.PerspectiveCamera | null = null
let world: THREE.Group | null = null
let particleLayer: THREE.Group | null = null
let particles: THREE.Points | null = null
let particleGeometry: THREE.BufferGeometry | null = null
let particleMaterial: THREE.PointsMaterial | null = null
let grid: THREE.GridHelper | null = null
let gridMaterial: THREE.LineBasicMaterial | null = null
let surveyRing: THREE.Line | null = null
let surveyRingMaterial: THREE.LineDashedMaterial | null = null
let originMaterial: THREE.LineBasicMaterial | null = null
let core: THREE.Group | null = null
let glowTexture: THREE.Texture | null = null
let contextLostHandler: ((event: Event) => void) | null = null

let ambientLight: THREE.AmbientLight | null = null
let keyLight: THREE.DirectionalLight | null = null
let acidLight: THREE.PointLight | null = null
let tealLight: THREE.PointLight | null = null

const itemNodes: SceneItemNode[] = []
const coreMaterials: Array<{ material: THREE.Material & { color?: THREE.Color }; tone: 'acid' | 'teal' }> = []
const hitMeshes: THREE.Mesh[] = []

let resizeObserver: ResizeObserver | null = null
let intersectionObserver: IntersectionObserver | null = null
let animationFrame = 0
let disposed = false
let visible = true
let width = 1
let height = 1
let elapsed = 0
let lastFrame = 0
let pointerInside = false
let rayHoverIndex = -1
let indexHoverIndex = -1
let scrollCurrent = 0
let scrollTarget = 0
let cameraBaseZ = 8.7

const pointerNdc = new THREE.Vector2()
const pointer = new THREE.Vector2()
const pointerTarget = new THREE.Vector2()
const raycaster = new THREE.Raycaster()
const projected = new THREE.Vector3()

function palette(): ScenePalette {
  if (props.isDark) {
    return {
      acid: 0xc8ff2e,
      ember: 0xff5c28,
      teal: 0x1fbf9a,
      particles: 0xc8ff2e,
      grid: 0x8d8d93,
      ambient: 0.85,
      keyLight: 2.2,
      fillOpacity: 0.24,
      edgeOpacity: 0.86,
      haloOpacity: 0.22,
      glowOpacity: 0.34,
      coreOpacity: 0.82,
      surveyOpacity: 0.16,
      particleOpacity: 0.5,
      particleSize: 0.028,
    }
  }
  return {
    acid: 0x5c7600,
    ember: 0xbe3e16,
    teal: 0x14b299,
    particles: 0x516600,
    grid: 0x6c685f,
    ambient: 1.18,
    keyLight: 2.6,
    fillOpacity: 0.26,
    edgeOpacity: 0.9,
    haloOpacity: 0.19,
    glowOpacity: 0.17,
    coreOpacity: 0.7,
    surveyOpacity: 0.14,
    particleOpacity: 0.32,
    particleSize: 0.03,
  }
}

function colorForType(type: SpatialItemType, colors: ScenePalette) {
  if (type === 'work') return colors.ember
  if (type === 'lab') return colors.teal
  return colors.acid
}

function geometryForType(type: SpatialItemType) {
  if (type === 'work') return new THREE.BoxGeometry(0.72, 0.72, 0.72)
  if (type === 'lab') return new THREE.TorusKnotGeometry(0.3, 0.095, 72, 8, 2, 3)
  return new THREE.IcosahedronGeometry(0.5, 1)
}

function createCirclePoints(radius: number, segments: number, closed = false) {
  const points: THREE.Vector3[] = []
  const total = closed ? segments + 1 : segments
  for (let index = 0; index < total; index += 1) {
    const angle = (index / segments) * Math.PI * 2
    points.push(new THREE.Vector3(Math.cos(angle) * radius, Math.sin(angle) * radius, 0))
  }
  return points
}

function getGlowTexture() {
  if (glowTexture) return glowTexture
  const size = 128
  const canvas = document.createElement('canvas')
  canvas.width = size
  canvas.height = size
  const context = canvas.getContext('2d')
  if (!context) return null
  const gradient = context.createRadialGradient(size / 2, size / 2, 0, size / 2, size / 2, size / 2)
  gradient.addColorStop(0, 'rgba(255, 255, 255, 0.9)')
  gradient.addColorStop(0.28, 'rgba(255, 255, 255, 0.42)')
  gradient.addColorStop(0.62, 'rgba(255, 255, 255, 0.1)')
  gradient.addColorStop(1, 'rgba(255, 255, 255, 0)')
  context.fillStyle = gradient
  context.fillRect(0, 0, size, size)
  glowTexture = new THREE.CanvasTexture(canvas)
  return glowTexture
}

/**
 * 上下两排的非对称布点：上排作为视觉重心，下排错开半个身位。
 * 每颗内容物在屏幕上都有稳定的落点，避免透视里叠成一团。
 */
function nodeLayout(index: number, count: number) {
  const rows = count <= 3 ? 1 : 2
  const topCount = rows === 2 ? Math.ceil(count / 2) : count
  const row = index < topCount ? 0 : 1
  const col = row === 0 ? index : index - topCount
  const rowSize = row === 0 ? topCount : count - topCount
  const spread = rowSize <= 1 ? 0 : Math.min(1.95, 1.05 * (rowSize - 1))
  const rowOffset = rows === 2 ? (row === 0 ? 0.16 : -0.16) : 0
  const x =
    (rowSize <= 1 ? 0 : -spread + (col / (rowSize - 1)) * spread * 2) +
    rowOffset +
    Math.sin(index * 1.7 + 0.4) * 0.07
  const y = (rows === 1 ? 0.72 : row === 0 ? 1.18 : 0.22) + Math.cos(index * 1.9) * 0.04
  const z = ((index % 3) - 1) * 0.46 + (rows === 1 ? 0 : row === 0 ? -0.12 : 0.12)
  const tagMode: 'top' | 'side' = rows === 1 || row === 0 ? 'top' : 'side'
  return { x, y, z, tagMode, tagSide: (x < -0.25 ? -1 : 1) as -1 | 1 }
}

function createItemNode(item: SpatialItem, index: number, colors: ScenePalette) {
  if (!world) return
  const group = new THREE.Group()
  const color = colorForType(item.type, colors)
  const geometry = geometryForType(item.type)

  const fillMaterial = new THREE.MeshStandardMaterial({
    color,
    emissive: color,
    emissiveIntensity: 0.52,
    transparent: true,
    opacity: colors.fillOpacity,
    roughness: 0.24,
    metalness: 0.58,
    flatShading: true,
    depthWrite: false,
    side: THREE.DoubleSide,
  })
  const fill = new THREE.Mesh(geometry, fillMaterial)
  fill.renderOrder = 2

  const edgeMaterial = new THREE.LineBasicMaterial({
    color,
    transparent: true,
    opacity: colors.edgeOpacity,
    depthWrite: false,
  })
  const edges = new THREE.LineSegments(new THREE.EdgesGeometry(geometry, 18), edgeMaterial)
  edges.renderOrder = 3

  const haloMaterial = new THREE.MeshBasicMaterial({
    color,
    transparent: true,
    opacity: colors.haloOpacity,
    depthWrite: false,
  })
  const halo = new THREE.Mesh(new THREE.TorusGeometry(0.78, 0.005, 4, 96), haloMaterial)
  halo.rotation.set(Math.PI / 2 + (index % 2) * 0.45, index * 0.62, index * 0.31)
  halo.renderOrder = 2

  const glowMaterial = new THREE.SpriteMaterial({
    map: getGlowTexture() ?? undefined,
    color,
    transparent: true,
    opacity: colors.glowOpacity,
    depthWrite: false,
    blending: props.isDark ? THREE.AdditiveBlending : THREE.NormalBlending,
  })
  const glow = new THREE.Sprite(glowMaterial)
  glow.scale.set(1.95, 1.95, 1)
  glow.renderOrder = 1

  const hitMesh = new THREE.Mesh(
    new THREE.SphereGeometry(0.78, 10, 8),
    new THREE.MeshBasicMaterial({ transparent: true, opacity: 0, depthWrite: false, colorWrite: false }),
  )
  hitMesh.userData.itemIndex = index

  group.add(glow, fill, halo, edges, hitMesh)

  const layout = nodeLayout(index, Math.max(1, props.items.length))
  const baseRotX = -0.08 + (index % 3) * 0.04
  const baseRotY =
    Math.sin(index * 1.7 + 0.6) * 0.3 +
    (item.type === 'work' ? 0.44 : item.type === 'lab' ? 0.68 : 0)
  group.position.set(layout.x, layout.y, layout.z)
  group.rotation.set(baseRotX, baseRotY, Math.sin(index * 2.3) * 0.05)

  world.add(group)
  hitMeshes.push(hitMesh)

  const plumbPositions = new Float32Array([
    layout.x,
    FLOOR_Y,
    layout.z,
    layout.x,
    layout.y - 0.46,
    layout.z,
  ])
  const plumbGeometry = new THREE.BufferGeometry()
  plumbGeometry.setAttribute('position', new THREE.BufferAttribute(plumbPositions, 3))
  const plumbMaterial = new THREE.LineBasicMaterial({
    color,
    transparent: true,
    opacity: colors.haloOpacity * 0.6,
    depthWrite: false,
  })
  const plumb = new THREE.Line(plumbGeometry, plumbMaterial)
  plumb.renderOrder = 1
  world.add(plumb)

  const baseMaterial = new THREE.LineBasicMaterial({
    color,
    transparent: true,
    opacity: colors.haloOpacity,
    depthWrite: false,
  })
  const baseMarker = new THREE.LineLoop(
    new THREE.BufferGeometry().setFromPoints(createCirclePoints(0.08, 20)),
    baseMaterial,
  )
  baseMarker.position.set(layout.x, FLOOR_Y + 0.002, layout.z)
  baseMarker.rotation.x = -Math.PI / 2
  baseMarker.renderOrder = 1
  world.add(baseMarker)

  itemNodes.push({
    type: item.type,
    group,
    halo,
    glow,
    fillMaterial,
    edgeMaterial,
    haloMaterial,
    glowMaterial,
    plumbGeometry,
    plumbPositions,
    plumbMaterial,
    baseMaterial,
    baseY: layout.y,
    baseRotX,
    baseRotY,
    phase: index * 1.37,
    scale: 1,
    spin: 0,
    tagMode: layout.tagMode,
    tagSide: layout.tagSide,
  })
}

function createParticles(count: number, colors: ScenePalette) {
  const mobile = typeof window !== 'undefined' && window.innerWidth < 720
  const safeCount = Math.min(mobile ? 220 : 900, Math.max(80, Math.round(count)))
  const positions = new Float32Array(safeCount * 3)
  let seed = 481516
  const random = () => {
    seed = (seed * 1664525 + 1013904223) >>> 0
    return seed / 4294967296
  }
  for (let index = 0; index < safeCount; index += 1) {
    const radius = 2.3 + random() * 4.8
    const theta = random() * Math.PI * 2
    const phi = Math.acos(2 * random() - 1)
    positions[index * 3] = radius * Math.sin(phi) * Math.cos(theta)
    positions[index * 3 + 1] = radius * Math.cos(phi) * 0.58 + 0.8
    positions[index * 3 + 2] = radius * Math.sin(phi) * Math.sin(theta) * 0.72 - 0.5
  }
  particleGeometry = new THREE.BufferGeometry()
  particleGeometry.setAttribute('position', new THREE.BufferAttribute(positions, 3))
  particleMaterial = new THREE.PointsMaterial({
    color: colors.particles,
    size: colors.particleSize,
    transparent: true,
    opacity: colors.particleOpacity,
    depthWrite: false,
    sizeAttenuation: true,
    blending: props.isDark ? THREE.AdditiveBlending : THREE.NormalBlending,
  })
  particles = new THREE.Points(particleGeometry, particleMaterial)
  particles.frustumCulled = false
  particles.renderOrder = 1
  particleLayer?.add(particles)
}

function disposeParticles() {
  if (particles && particleLayer) {
    particleLayer.remove(particles)
  }
  particleGeometry?.dispose()
  particleMaterial?.dispose()
  particles = null
  particleGeometry = null
  particleMaterial = null
}

function rebuildParticles() {
  if (!particleLayer) return
  disposeParticles()
  createParticles(props.particleCount, palette())
}

function createSurveyRing(colors: ScenePalette) {
  if (!world) return
  surveyRingMaterial = new THREE.LineDashedMaterial({
    color: colors.grid,
    transparent: true,
    opacity: colors.surveyOpacity,
    dashSize: 0.06,
    gapSize: 0.16,
    depthWrite: false,
  })
  surveyRing = new THREE.Line(
    new THREE.BufferGeometry().setFromPoints(createCirclePoints(2.9, 160, true)),
    surveyRingMaterial,
  )
  surveyRing.computeLineDistances()
  surveyRing.rotation.x = -Math.PI / 2
  surveyRing.position.y = FLOOR_Y + 0.001
  surveyRing.renderOrder = 1
  world.add(surveyRing)
}

function createFloorOrigin(colors: ScenePalette) {
  if (!world) return
  originMaterial = new THREE.LineBasicMaterial({
    color: colors.acid,
    transparent: true,
    opacity: 0.32,
    depthWrite: false,
  })
  const cross = new THREE.LineSegments(
    new THREE.BufferGeometry().setFromPoints([
      new THREE.Vector3(-0.22, 0, 0),
      new THREE.Vector3(0.22, 0, 0),
      new THREE.Vector3(0, 0, -0.22),
      new THREE.Vector3(0, 0, 0.22),
    ]),
    originMaterial,
  )
  cross.position.y = FLOOR_Y + 0.003
  cross.renderOrder = 1
  world.add(cross)
}

function createCore(colors: ScenePalette) {
  if (!world) return
  core = new THREE.Group()
  const geometry = new THREE.IcosahedronGeometry(0.15, 1)

  const solidMaterial = new THREE.MeshStandardMaterial({
    color: colors.acid,
    emissive: colors.acid,
    emissiveIntensity: 1.2,
    roughness: 0.2,
    metalness: 0.6,
    transparent: true,
    opacity: 0.92,
  })
  coreMaterials.push({ material: solidMaterial, tone: 'acid' })
  core.add(new THREE.Mesh(geometry, solidMaterial))

  const wireMaterial = new THREE.LineBasicMaterial({
    color: colors.acid,
    transparent: true,
    opacity: colors.coreOpacity,
    depthWrite: false,
  })
  coreMaterials.push({ material: wireMaterial, tone: 'acid' })
  core.add(new THREE.LineSegments(new THREE.EdgesGeometry(geometry), wireMaterial))

  const rings = [
    { radius: 0.36, rotation: [Math.PI / 2.2, 0.2, 0.4], tone: 'acid' as const },
    { radius: 0.5, rotation: [0.2, Math.PI / 2.6, -0.35], tone: 'teal' as const },
  ]
  rings.forEach((ring) => {
    const material = new THREE.MeshBasicMaterial({
      color: ring.tone === 'acid' ? colors.acid : colors.teal,
      transparent: true,
      opacity: colors.haloOpacity + 0.06,
      depthWrite: false,
    })
    const mesh = new THREE.Mesh(new THREE.TorusGeometry(ring.radius, 0.0045, 4, 80), material)
    mesh.rotation.set(ring.rotation[0], ring.rotation[1], ring.rotation[2])
    coreMaterials.push({ material, tone: ring.tone })
    core?.add(mesh)
  })

  core.position.set(0, 1.55, -1.8)
  world.add(core)
}

function applyTheme() {
  if (!renderer) return
  const colors = palette()
  itemNodes.forEach((node) => {
    const color = colorForType(node.type, colors)
    node.fillMaterial.color.setHex(color)
    node.fillMaterial.emissive.setHex(color)
    node.fillMaterial.opacity = colors.fillOpacity
    node.edgeMaterial.color.setHex(color)
    node.edgeMaterial.opacity = colors.edgeOpacity
    node.haloMaterial.color.setHex(color)
    node.haloMaterial.opacity = colors.haloOpacity
    node.glowMaterial.color.setHex(color)
    node.glowMaterial.opacity = colors.glowOpacity
    node.glowMaterial.blending = props.isDark ? THREE.AdditiveBlending : THREE.NormalBlending
    node.glowMaterial.needsUpdate = true
    node.plumbMaterial.color.setHex(color)
    node.plumbMaterial.opacity = colors.haloOpacity * 0.6
    node.baseMaterial.color.setHex(color)
    node.baseMaterial.opacity = colors.haloOpacity
  })
  coreMaterials.forEach(({ material, tone }) => {
    material.color?.setHex(tone === 'acid' ? colors.acid : colors.teal)
  })
  if (surveyRingMaterial) {
    surveyRingMaterial.color.setHex(colors.grid)
    surveyRingMaterial.opacity = colors.surveyOpacity
  }
  if (originMaterial) originMaterial.color.setHex(colors.acid)
  if (particleMaterial) {
    particleMaterial.color.setHex(colors.particles)
    particleMaterial.opacity = colors.particleOpacity
    particleMaterial.size = colors.particleSize
    particleMaterial.blending = props.isDark ? THREE.AdditiveBlending : THREE.NormalBlending
    particleMaterial.needsUpdate = true
  }
  if (gridMaterial) {
    gridMaterial.color.setHex(colors.grid)
    gridMaterial.opacity = props.isDark ? 0.16 : 0.14
  }
  if (ambientLight) ambientLight.intensity = colors.ambient
  if (keyLight) keyLight.intensity = colors.keyLight
  acidLight?.color.setHex(colors.acid)
  tealLight?.color.setHex(colors.teal)
  renderer.toneMappingExposure = props.isDark ? 1.12 : 1.2
}

function resizeScene() {
  if (!rootRef.value || !renderer || !camera) return
  const rect = rootRef.value.getBoundingClientRect()
  width = Math.max(1, Math.round(rect.width))
  height = Math.max(1, Math.round(rect.height))
  const mobile = window.innerWidth < 720
  renderer.setPixelRatio(Math.min(window.devicePixelRatio || 1, mobile ? 1.25 : 1.5))
  renderer.setSize(width, height, false)
  camera.aspect = width / height
  const halfFov = THREE.MathUtils.degToRad(camera.fov / 2)
  cameraBaseZ = Math.max(8.7, 2.85 / (Math.tan(halfFov) * camera.aspect))
  camera.updateProjectionMatrix()
}

function updateScrollProgress() {
  if (!rootRef.value) return
  const travelHost = rootRef.value.closest('[data-scene-travel]') as HTMLElement | null
  if (travelHost) {
    // 外层是 pinned 滚动舞台时，用整段舞台的行程驱动 3D 世界的旋转与推近
    const rect = travelHost.getBoundingClientRect()
    const travel = Math.max(1, rect.height - rootRef.value.clientHeight)
    scrollTarget = Math.min(1, Math.max(0, -rect.top / travel))
    return
  }
  const rect = rootRef.value.getBoundingClientRect()
  const travel = Math.max(rect.height, window.innerHeight)
  scrollTarget = Math.min(1, Math.max(0, -rect.top / travel))
}

function handlePointerMove(event: PointerEvent) {
  const canvas = canvasRef.value
  if (!canvas) return
  const rect = canvas.getBoundingClientRect()
  if (!rect.width || !rect.height) return
  pointerInside = true
  pointerNdc.x = ((event.clientX - rect.left) / rect.width) * 2 - 1
  pointerNdc.y = -((event.clientY - rect.top) / rect.height) * 2 + 1
  pointerTarget.set(pointerNdc.x, pointerNdc.y)
}

function handlePointerLeave() {
  pointerInside = false
  rayHoverIndex = -1
  pointerTarget.set(0, 0)
  if (canvasRef.value) canvasRef.value.style.cursor = 'grab'
  syncActiveIndex()
}

function handleCanvasClick() {
  if (rayHoverIndex < 0) return
  const item = props.items[rayHoverIndex]
  if (item) emit('select', item.path)
}

function setTagRef(element: unknown, index: number) {
  if (!(element instanceof HTMLElement)) return
  tagRefs[index] = element
  tagSizes[index] = {
    width: element.offsetWidth || 23,
    height: element.offsetHeight || 16,
  }
}

function setLinkRef(element: unknown, index: number) {
  if (element instanceof SVGLineElement) linkRefs[index] = element
}

function setHover(index: number) {
  indexHoverIndex = index
  syncActiveIndex()
}

function clearHover(index: number) {
  if (indexHoverIndex === index) indexHoverIndex = -1
  syncActiveIndex()
}

function syncActiveIndex() {
  const nextIndex = indexHoverIndex >= 0 ? indexHoverIndex : rayHoverIndex
  if (activeIndex.value !== nextIndex) activeIndex.value = nextIndex
}

function castPointer() {
  if (!camera || !pointerInside) {
    rayHoverIndex = -1
    if (canvasRef.value) canvasRef.value.style.cursor = 'grab'
    return
  }
  raycaster.setFromCamera(pointerNdc, camera)
  const hits = raycaster.intersectObjects(hitMeshes, false)
  const nextIndex = hits.length ? Number(hits[0].object.userData.itemIndex) : -1
  if (nextIndex !== rayHoverIndex) {
    rayHoverIndex = nextIndex
    if (canvasRef.value) canvasRef.value.style.cursor = rayHoverIndex >= 0 ? 'pointer' : 'grab'
  }
}

/** 把每个节点的编号标签投影到屏幕上，并用一条短引线连回节点。 */
function updateTags() {
  const activeCamera = camera
  if (!activeCamera) return
  const placed: Array<{ left: number; right: number; top: number; bottom: number }> = []
  const overlaps = (
    a: { left: number; right: number; top: number; bottom: number },
    b: { left: number; right: number; top: number; bottom: number },
  ) =>
    a.left < b.right + 5 &&
    a.right + 5 > b.left &&
    a.top < b.bottom + 5 &&
    a.bottom + 5 > b.top

  itemNodes.forEach((node, index) => {
    const tag = tagRefs[index]
    const link = linkRefs[index]
    if (!tag || !link) return
    projected.set(0, 0, 0)
    node.group.localToWorld(projected)
    projected.project(activeCamera)
    if (projected.z > 1 || projected.z < -1) {
      tag.style.visibility = 'hidden'
      link.style.visibility = 'hidden'
      return
    }
    tag.style.visibility = 'visible'
    link.style.visibility = 'visible'

    const sx = (projected.x * 0.5 + 0.5) * width
    const sy = (-projected.y * 0.5 + 0.5) * height
    const size = tagSizes[index] ?? { width: 23, height: 16 }
    const halfWidth = size.width / 2
    const halfHeight = size.height / 2
    const mode = node.tagMode
    const side = node.tagSide
    let cx: number
    let cy: number
    let anchorX = sx
    let anchorY = sy
    if (mode === 'top') {
      cx = sx
      cy = sy - 62
      anchorY = sy - 44
    } else {
      cx = sx + side * 70
      cy = sy - 2
      anchorX = sx + side * 46
    }
    cx = Math.min(width - halfWidth - 8, Math.max(halfWidth + 8, cx))
    cy = Math.min(height - halfHeight - 10, Math.max(halfHeight + 8, cy))

    for (let attempt = 0; attempt < 4; attempt += 1) {
      const rect = {
        left: cx - halfWidth - 4,
        right: cx + halfWidth + 4,
        top: cy - halfHeight - 4,
        bottom: cy + halfHeight + 4,
      }
      if (!placed.some((candidate) => overlaps(rect, candidate))) break
      if (mode === 'top') {
        cy = Math.max(halfHeight + 8, cy - (size.height + 8))
      } else {
        cx = Math.min(
          width - halfWidth - 8,
          Math.max(halfWidth + 8, cx + side * (size.width + 8)),
        )
      }
    }

    placed.push({
      left: cx - halfWidth - 4,
      right: cx + halfWidth + 4,
      top: cy - halfHeight - 4,
      bottom: cy + halfHeight + 4,
    })

    const endX = mode === 'top' ? cx : cx - side * (halfWidth + 3)
    const endY = mode === 'top' ? cy + halfHeight + 3 : cy
    tag.style.transform = `translate3d(${cx.toFixed(1)}px, ${cy.toFixed(1)}px, 0) translate(-50%, -50%)`
    link.setAttribute('x1', anchorX.toFixed(1))
    link.setAttribute('y1', anchorY.toFixed(1))
    link.setAttribute('x2', endX.toFixed(1))
    link.setAttribute('y2', endY.toFixed(1))
  })
}

function renderFrame(now: number) {
  if (disposed) return
  animationFrame = requestAnimationFrame(renderFrame)
  if (!visible || document.hidden || !renderer || !scene || !camera || !world) {
    lastFrame = now
    return
  }
  const delta = Math.min(0.05, Math.max(0.001, (now - lastFrame) / 1000 || 0.016))
  lastFrame = now
  elapsed += delta
  const colors = palette()
  const easing = 1 - Math.exp(-delta * 5)
  pointer.lerp(pointerTarget, easing)
  scrollCurrent += (scrollTarget - scrollCurrent) * (1 - Math.exp(-delta * 4))

  world.rotation.y = pointer.x * 0.2 + scrollCurrent * 0.55
  world.rotation.x = -pointer.y * 0.06 + scrollCurrent * 0.06
  camera.position.x = pointer.x * 0.22
  camera.position.y = 0.6 - pointer.y * 0.12 + scrollCurrent * 0.14
  camera.position.z = cameraBaseZ - scrollCurrent * 1.15
  camera.lookAt(0, 0.6, 0)

  const response = 1 - Math.exp(-delta * 8)
  itemNodes.forEach((node, index) => {
    const active = activeIndex.value === index
    const targetScale = active ? 1.16 : 1
    node.scale += (targetScale - node.scale) * response
    node.spin += delta * (active ? 0.85 : 0.2)
    node.group.scale.setScalar(node.scale)
    node.group.rotation.y = node.baseRotY + node.spin + Math.sin(elapsed * 0.25 + node.phase) * 0.06
    node.group.rotation.x = node.baseRotX + Math.sin(elapsed * 0.32 + node.phase) * 0.03
    node.group.position.y = node.baseY + FIELD_LIFT + Math.sin(elapsed * 0.55 + node.phase) * 0.08
    node.halo.rotation.z += delta * (active ? 0.5 : 0.1)

    node.fillMaterial.opacity +=
      ((active ? colors.fillOpacity + 0.16 : colors.fillOpacity) - node.fillMaterial.opacity) *
      response
    node.fillMaterial.emissiveIntensity +=
      ((active ? 0.95 : 0.52) - node.fillMaterial.emissiveIntensity) * response
    node.edgeMaterial.opacity +=
      ((active ? 1 : colors.edgeOpacity) - node.edgeMaterial.opacity) * response
    node.haloMaterial.opacity +=
      ((active ? 0.62 : colors.haloOpacity) - node.haloMaterial.opacity) * response
    const glowTarget = active ? colors.glowOpacity * 1.7 : colors.glowOpacity
    node.glowMaterial.opacity += (glowTarget - node.glowMaterial.opacity) * response
    const glowScale = active ? 2.35 : 1.95
    const currentGlowScale = node.glow.scale.x + (glowScale - node.glow.scale.x) * response
    node.glow.scale.set(currentGlowScale, currentGlowScale, 1)
    node.plumbMaterial.opacity +=
      ((active ? colors.haloOpacity * 1.4 : colors.haloOpacity * 0.6) -
        node.plumbMaterial.opacity) *
      response
    node.baseMaterial.opacity +=
      ((active ? colors.haloOpacity * 1.8 : colors.haloOpacity) - node.baseMaterial.opacity) *
      response

    node.plumbPositions[4] = node.group.position.y - 0.46
    node.plumbGeometry.attributes.position.needsUpdate = true
  })

  if (core) {
    core.rotation.y += delta * 0.12
    core.rotation.x = Math.sin(elapsed * 0.24) * 0.16
  }
  if (surveyRing) surveyRing.rotation.z += delta * 0.01
  if (particleLayer) {
    particleLayer.rotation.y = elapsed * 0.012 + pointer.x * 0.03
    particleLayer.rotation.x = pointer.y * 0.014
  }

  world.updateMatrixWorld(true)
  castPointer()
  syncActiveIndex()
  updateTags()
  renderer.render(scene, camera)
}

function initScene() {
  const canvas = canvasRef.value
  if (!canvas || !rootRef.value) return
  try {
    renderer = new THREE.WebGLRenderer({
      canvas,
      alpha: true,
      antialias: true,
      powerPreference: 'high-performance',
    })
  } catch {
    emit('unavailable')
    return
  }

  renderer.setClearColor(0x000000, 0)
  renderer.outputColorSpace = THREE.SRGBColorSpace
  renderer.toneMapping = THREE.ACESFilmicToneMapping
  renderer.toneMappingExposure = props.isDark ? 1.12 : 1.2

  const colors = palette()
  scene = new THREE.Scene()
  camera = new THREE.PerspectiveCamera(38, 1, 0.1, 40)
  camera.position.set(0, 0.6, 8.7)
  camera.lookAt(0, 0.6, 0)
  world = new THREE.Group()
  scene.add(world)

  ambientLight = new THREE.AmbientLight(0xffffff, colors.ambient)
  keyLight = new THREE.DirectionalLight(0xffffff, colors.keyLight)
  keyLight.position.set(3, 4, 5)
  acidLight = new THREE.PointLight(colors.acid, 16, 14, 1.8)
  acidLight.position.set(-4, 2.2, 3)
  tealLight = new THREE.PointLight(colors.teal, 10, 12, 1.8)
  tealLight.position.set(4, -2, 1.5)
  scene.add(ambientLight, keyLight, acidLight, tealLight)

  grid = new THREE.GridHelper(13, 26, 0xffffff, 0xffffff)
  gridMaterial = grid.material as THREE.LineBasicMaterial
  gridMaterial.vertexColors = false
  gridMaterial.transparent = true
  gridMaterial.opacity = props.isDark ? 0.16 : 0.14
  gridMaterial.depthWrite = false
  gridMaterial.color.setHex(colors.grid)
  grid.position.y = FLOOR_Y
  world.add(grid)

  createFloorOrigin(colors)
  createSurveyRing(colors)
  createCore(colors)

  props.items.forEach((item, index) => createItemNode(item, index, colors))
  particleLayer = new THREE.Group()
  world.add(particleLayer)
  createParticles(props.particleCount, colors)

  canvas.addEventListener('webglcontextlost', contextLostHandler = (event: Event) => {
    event.preventDefault()
    if (!disposed) {
      teardown()
      emit('unavailable')
    }
  })

  resizeScene()
  resizeObserver = new ResizeObserver(resizeScene)
  resizeObserver.observe(rootRef.value)
  intersectionObserver = new IntersectionObserver(
    (entries) => {
      visible = Boolean(entries[0]?.isIntersecting)
    },
    { threshold: 0.02 },
  )
  intersectionObserver.observe(rootRef.value)

  window.addEventListener('resize', resizeScene, { passive: true })
  window.addEventListener('scroll', updateScrollProgress, { passive: true })
  updateScrollProgress()
  ready.value = true
  lastFrame = performance.now()
  animationFrame = requestAnimationFrame(renderFrame)
}

function teardown() {
  if (disposed) return
  disposed = true
  cancelAnimationFrame(animationFrame)
  resizeObserver?.disconnect()
  intersectionObserver?.disconnect()
  resizeObserver = null
  intersectionObserver = null
  window.removeEventListener('resize', resizeScene)
  window.removeEventListener('scroll', updateScrollProgress)
  if (canvasRef.value && contextLostHandler) {
    canvasRef.value.removeEventListener('webglcontextlost', contextLostHandler)
  }
  contextLostHandler = null

  if (scene) {
    scene.traverse((object) => {
      const renderable = object as THREE.Mesh
      renderable.geometry?.dispose()
      const materials = Array.isArray(renderable.material)
        ? renderable.material
        : renderable.material
          ? [renderable.material]
          : []
      materials.forEach((material) => material.dispose())
    })
  }
  glowTexture?.dispose()
  renderer?.dispose()
  renderer?.forceContextLoss()
  renderer = null
  scene = null
  camera = null
  world = null
  particleLayer = null
  particles = null
  particleGeometry = null
  particleMaterial = null
  grid = null
  gridMaterial = null
  surveyRing = null
  surveyRingMaterial = null
  originMaterial = null
  core = null
  glowTexture = null
  ambientLight = null
  keyLight = null
  acidLight = null
  tealLight = null
  itemNodes.length = 0
  hitMeshes.length = 0
  coreMaterials.length = 0
}

watch(
  () => props.isDark,
  () => applyTheme(),
)

watch(
  () => props.particleCount,
  () => rebuildParticles(),
)

onMounted(() => {
  initScene()
})

onBeforeUnmount(() => {
  teardown()
})
</script>

<style scoped>
.spatial-scene {
  position: relative;
  width: 100%;
  height: 100%;
  min-height: 360px;
  overflow: hidden;
  isolation: isolate;
}
.spatial-scene::before {
  content: '';
  position: absolute;
  inset: 6% 2%;
  pointer-events: none;
  background:
    radial-gradient(circle at 50% 44%, rgb(var(--fx-acid-rgb) / 0.1), transparent 38%),
    radial-gradient(circle at 16% 28%, rgb(var(--fx-teal-rgb) / 0.06), transparent 34%);
  filter: blur(18px);
}
.spatial-canvas {
  position: absolute;
  inset: 0;
  display: block;
  width: 100%;
  height: 100%;
  cursor: grab;
  outline: none;
  touch-action: pan-y;
}

/* 节点编号的引线：像制图里的标注线 */
.spatial-links {
  position: absolute;
  inset: 0;
  z-index: 2;
  width: 100%;
  height: 100%;
  overflow: visible;
  pointer-events: none;
}
.spatial-links line {
  --link-rgb: var(--acid-rgb);
  stroke: rgb(var(--link-rgb) / 0.52);
  stroke-width: 1;
  stroke-dasharray: 2 3;
  vector-effect: non-scaling-stroke;
  transition: stroke 0.2s;
}
.spatial-links line[data-type='work'] {
  --link-rgb: var(--ember-rgb);
}
.spatial-links line[data-type='lab'] {
  --link-rgb: var(--fx-teal-rgb);
}
.spatial-links line.is-active {
  stroke: rgb(var(--link-rgb) / 0.95);
}

.spatial-tags {
  position: absolute;
  inset: 0;
  z-index: 3;
  pointer-events: none;
}
.spatial-tag {
  --tag-rgb: var(--acid-rgb);
  position: absolute;
  top: 0;
  left: 0;
  display: inline-grid;
  min-width: 23px;
  height: 16px;
  place-items: center;
  padding: 0 4px;
  border: 1px solid rgb(var(--tag-rgb) / 0.5);
  background: rgb(var(--surface-rgb) / 0.42);
  color: rgb(var(--tag-rgb));
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 8px;
  font-weight: 600;
  letter-spacing: 0.06em;
  line-height: 1;
  opacity: 0.88;
  backdrop-filter: blur(8px);
  transition:
    opacity 0.2s,
    border-color 0.2s,
    background 0.2s,
    box-shadow 0.2s;
  will-change: transform;
}
.spatial-tag[data-type='work'] {
  --tag-rgb: var(--ember-rgb);
}
.spatial-tag[data-type='lab'] {
  --tag-rgb: var(--fx-teal-rgb);
}
.spatial-tag.is-active {
  border-color: rgb(var(--tag-rgb));
  background: rgb(var(--tag-rgb));
  color: rgb(var(--ink-rgb));
  box-shadow: 0 0 16px rgb(var(--tag-rgb) / 0.35);
  opacity: 1;
}

/* 底部索引：只保留一层很轻的渐变，让内容浮在页面上 */
.field-index {
  position: absolute;
  inset: auto 0 0;
  z-index: 4;
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  column-gap: 14px;
  padding: 18px 14px 10px;
  background: linear-gradient(
    to top,
    rgb(var(--surface-2-rgb) / 0.7) 0%,
    rgb(var(--surface-2-rgb) / 0.32) 56%,
    rgb(var(--surface-2-rgb) / 0) 100%
  );
  pointer-events: none;
}
[data-theme='light'] .field-index {
  background: linear-gradient(
    to top,
    rgb(var(--surface-rgb) / 0.6) 0%,
    rgb(var(--surface-rgb) / 0.24) 56%,
    rgb(var(--surface-rgb) / 0) 100%
  );
}
.field-index-row {
  --row-rgb: var(--acid-rgb);
  display: grid;
  grid-template-columns: auto minmax(0, 1fr) auto;
  align-items: start;
  gap: 8px;
  padding: 7px 8px 8px;
  border-top: 1px solid rgb(var(--paper-rgb) / 0.07);
  background: transparent;
  color: rgb(var(--paper-rgb));
  text-align: left;
  pointer-events: auto;
  transition:
    background 0.2s,
    box-shadow 0.2s;
}
.field-index-row[data-type='work'] {
  --row-rgb: var(--ember-rgb);
}
.field-index-row[data-type='lab'] {
  --row-rgb: var(--fx-teal-rgb);
}
.field-index-row:hover,
.field-index-row.is-active {
  background: rgb(var(--row-rgb) / 0.08);
  box-shadow: inset 2px 0 0 rgb(var(--row-rgb) / 0.85);
}
.field-index-row:focus-visible {
  outline: 1px solid rgb(var(--acid-rgb));
  outline-offset: -1px;
}
.row-no {
  padding-top: 2px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 9px;
  letter-spacing: 0.08em;
  color: rgb(var(--row-rgb));
}
.row-copy {
  display: flex;
  min-width: 0;
  flex-direction: column;
  gap: 3px;
}
.row-kind {
  display: flex;
  min-width: 0;
  gap: 6px;
  overflow: hidden;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 8px;
  letter-spacing: 0.14em;
  line-height: 1.2;
  color: rgb(var(--paper-rgb) / 0.42);
  white-space: nowrap;
}
.row-kind em {
  overflow: hidden;
  font-style: normal;
  color: rgb(var(--paper-rgb) / 0.28);
  text-overflow: ellipsis;
}
.row-copy strong {
  display: -webkit-box;
  overflow: hidden;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 12px;
  font-weight: 600;
  line-height: 1.35;
  letter-spacing: -0.01em;
  color: rgb(var(--paper-rgb) / 0.84);
}
.field-index-row:hover .row-copy strong,
.field-index-row.is-active .row-copy strong {
  color: rgb(var(--paper-rgb));
}
.row-arrow {
  margin-top: 3px;
  color: rgb(var(--paper-rgb) / 0.28);
  transition:
    color 0.2s,
    transform 0.2s;
}
.field-index-row:hover .row-arrow,
.field-index-row.is-active .row-arrow {
  color: rgb(var(--row-rgb));
  transform: translate(1px, -1px);
}

.scene-status {
  position: absolute;
  top: 50%;
  left: 50%;
  display: flex;
  align-items: center;
  gap: 9px;
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 10px;
  letter-spacing: 0.08em;
  color: rgb(var(--paper-rgb) / 0.46);
  transform: translate(-50%, -50%);
}
.status-dot {
  width: 6px;
  height: 6px;
  border-radius: 999px;
  background: rgb(var(--acid-rgb));
  box-shadow: 0 0 14px rgb(var(--acid-rgb) / 0.8);
  animation: status-pulse 1.2s ease-in-out infinite;
}
@keyframes status-pulse {
  50% {
    opacity: 0.3;
    transform: scale(0.7);
  }
}
@media (max-width: 720px) {
  .field-index {
    padding: 14px 12px 8px;
  }
  .row-copy strong {
    -webkit-line-clamp: 3;
    font-size: 11.5px;
  }
}
@media (prefers-reduced-motion: reduce) {
  .spatial-tag,
  .field-index-row,
  .spatial-links line {
    transition: none;
  }
  .status-dot {
    animation: none;
  }
}
</style>
