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
  ring: THREE.Line
  frameMaterial: THREE.LineBasicMaterial
  tickMaterial: THREE.LineBasicMaterial
  glyphMaterials: THREE.LineBasicMaterial[]
  ringMaterial: THREE.LineDashedMaterial
  plumbGeometry: THREE.BufferGeometry
  plumbPositions: Float32Array
  plumbMaterial: THREE.LineBasicMaterial
  baseMaterial: THREE.LineBasicMaterial
  baseY: number
  baseRotX: number
  baseRotY: number
  phase: number
  scale: number
  tagMode: 'top' | 'side'
  tagSide: -1 | 1
}

interface ScenePalette {
  acid: number
  ember: number
  teal: number
  particles: number
  grid: number
  frameOpacity: number
  glyphOpacity: number
  ringOpacity: number
  plumbOpacity: number
  baseOpacity: number
  surveyOpacity: number
  particleOpacity: number
  particleSize: number
}

const FLOOR_Y = -0.62
/** 整组节点整体上移，给底部索引留出稳定的阅读区 */
const FIELD_LIFT = 0.7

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
let contextLostHandler: ((event: Event) => void) | null = null

const itemNodes: SceneItemNode[] = []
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
      frameOpacity: 0.74,
      glyphOpacity: 0.92,
      ringOpacity: 0.32,
      plumbOpacity: 0.16,
      baseOpacity: 0.26,
      surveyOpacity: 0.18,
      particleOpacity: 0.42,
      particleSize: 0.026,
    }
  }
  return {
    acid: 0x5c7600,
    ember: 0xbe3e16,
    teal: 0x14b299,
    particles: 0x516600,
    grid: 0x6c685f,
    frameOpacity: 0.8,
    glyphOpacity: 0.95,
    ringOpacity: 0.28,
    plumbOpacity: 0.14,
    baseOpacity: 0.24,
    surveyOpacity: 0.16,
    particleOpacity: 0.3,
    particleSize: 0.028,
  }
}

function colorForType(type: SpatialItemType, colors: ScenePalette) {
  if (type === 'work') return colors.ember
  if (type === 'lab') return colors.teal
  return colors.acid
}

function createSquarePoints(size: number) {
  const half = size / 2
  return [
    new THREE.Vector3(-half, -half, 0),
    new THREE.Vector3(half, -half, 0),
    new THREE.Vector3(half, half, 0),
    new THREE.Vector3(-half, half, 0),
  ]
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

/** 画框四角的定位角标，像制图里的裁切标记 */
function createCornerTicks(size: number) {
  const offset = size / 2 + 0.045
  const tick = 0.085
  return [
    new THREE.Vector3(-offset, offset, 0),
    new THREE.Vector3(-offset + tick, offset, 0),
    new THREE.Vector3(-offset, offset, 0),
    new THREE.Vector3(-offset, offset - tick, 0),
    new THREE.Vector3(offset - tick, offset, 0),
    new THREE.Vector3(offset, offset, 0),
    new THREE.Vector3(offset, offset, 0),
    new THREE.Vector3(offset, offset - tick, 0),
    new THREE.Vector3(offset - tick, -offset, 0),
    new THREE.Vector3(offset, -offset, 0),
    new THREE.Vector3(offset, -offset, 0),
    new THREE.Vector3(offset, -offset + tick, 0),
    new THREE.Vector3(-offset, -offset, 0),
    new THREE.Vector3(-offset + tick, -offset, 0),
    new THREE.Vector3(-offset, -offset, 0),
    new THREE.Vector3(-offset, -offset + tick, 0),
  ]
}

/**
 * 内容类型用框内的小图形区分：文章是文字行，作品是偏移的画框，实验是轨道。
 * 这样 3D 里不再出现二十面体、环面结这类通用几何体。
 */
function createGlyph(type: SpatialItemType, material: THREE.LineBasicMaterial) {
  const group = new THREE.Group()
  if (type === 'article') {
    const geometry = new THREE.BufferGeometry().setFromPoints([
      new THREE.Vector3(-0.17, 0.11, 0),
      new THREE.Vector3(0.17, 0.11, 0),
      new THREE.Vector3(-0.17, 0, 0),
      new THREE.Vector3(0.1, 0, 0),
      new THREE.Vector3(-0.17, -0.11, 0),
      new THREE.Vector3(-0.02, -0.11, 0),
    ])
    group.add(new THREE.LineSegments(geometry, material))
  } else if (type === 'work') {
    const inner = new THREE.LineLoop(
      new THREE.BufferGeometry().setFromPoints(createSquarePoints(0.28)),
      material,
    )
    inner.position.set(0.045, 0.04, 0)
    const brackets = new THREE.LineSegments(
      new THREE.BufferGeometry().setFromPoints([
        new THREE.Vector3(-0.18, -0.15, 0),
        new THREE.Vector3(-0.07, -0.15, 0),
        new THREE.Vector3(0.18, 0.15, 0),
        new THREE.Vector3(0.07, 0.15, 0),
      ]),
      material,
    )
    group.add(inner, brackets)
  } else {
    const orbit = new THREE.LineLoop(
      new THREE.BufferGeometry().setFromPoints(createCirclePoints(0.135, 32)),
      material,
    )
    const dot = new THREE.LineLoop(
      new THREE.BufferGeometry().setFromPoints(createCirclePoints(0.022, 10)),
      material,
    )
    const axis = new THREE.LineSegments(
      new THREE.BufferGeometry().setFromPoints([
        new THREE.Vector3(-0.21, 0, 0),
        new THREE.Vector3(-0.17, 0, 0),
        new THREE.Vector3(0.17, 0, 0),
        new THREE.Vector3(0.21, 0, 0),
        new THREE.Vector3(0, -0.21, 0),
        new THREE.Vector3(0, -0.17, 0),
        new THREE.Vector3(0, 0.17, 0),
        new THREE.Vector3(0, 0.21, 0),
      ]),
      material,
    )
    group.add(orbit, dot, axis)
  }
  return group
}

/**
 * 上下两排的非对称布点：上排作为视觉重心，下排错开半个身位。
 * 这样六个节点在屏幕上有各自的落点，不会再在透视线里叠成一对。
 */
function nodeLayout(index: number, count: number) {
  const rows = count <= 3 ? 1 : 2
  const topCount = rows === 2 ? Math.ceil(count / 2) : count
  const row = index < topCount ? 0 : 1
  const col = row === 0 ? index : index - topCount
  const rowSize = row === 0 ? topCount : count - topCount
  const spread = rowSize <= 1 ? 0 : Math.min(2.05, 1.05 * (rowSize - 1))
  const rowOffset = rows === 2 ? (row === 0 ? 0.16 : -0.16) : 0
  const x =
    (rowSize <= 1 ? 0 : -spread + (col / (rowSize - 1)) * spread * 2) +
    rowOffset +
    Math.sin(index * 1.7 + 0.4) * 0.07
  const y = (rows === 1 ? 0.66 : row === 0 ? 1.1 : 0.18) + Math.cos(index * 1.9) * 0.04
  const z = ((index % 3) - 1) * 0.46 + (rows === 1 ? 0 : row === 0 ? -0.12 : 0.12)
  const tagMode: 'top' | 'side' = rows === 1 || row === 0 ? 'top' : 'side'
  return { x, y, z, tagMode, tagSide: (x < -0.25 ? -1 : 1) as -1 | 1 }
}

function createItemNode(item: SpatialItem, index: number, colors: ScenePalette) {
  if (!world) return
  const group = new THREE.Group()
  const color = colorForType(item.type, colors)

  const frameMaterial = new THREE.LineBasicMaterial({
    color,
    transparent: true,
    opacity: colors.frameOpacity,
    depthWrite: false,
  })
  const frame = new THREE.LineLoop(
    new THREE.BufferGeometry().setFromPoints(createSquarePoints(0.72)),
    frameMaterial,
  )
  frame.renderOrder = 3

  const tickMaterial = new THREE.LineBasicMaterial({
    color,
    transparent: true,
    opacity: colors.frameOpacity * 0.5,
    depthWrite: false,
  })
  const ticks = new THREE.LineSegments(
    new THREE.BufferGeometry().setFromPoints(createCornerTicks(0.72)),
    tickMaterial,
  )
  ticks.renderOrder = 3

  const glyphMaterials: THREE.LineBasicMaterial[] = []
  const glyphMaterial = new THREE.LineBasicMaterial({
    color,
    transparent: true,
    opacity: colors.glyphOpacity,
    depthWrite: false,
  })
  glyphMaterials.push(glyphMaterial)
  const glyph = createGlyph(item.type, glyphMaterial)
  glyph.children.forEach((child) => {
    child.renderOrder = 4
  })

  const ringMaterial = new THREE.LineDashedMaterial({
    color,
    transparent: true,
    opacity: colors.ringOpacity,
    dashSize: 0.045,
    gapSize: 0.085,
    depthWrite: false,
  })
  const ring = new THREE.Line(
    new THREE.BufferGeometry().setFromPoints(createCirclePoints(0.56, 72, true)),
    ringMaterial,
  )
  ring.computeLineDistances()
  ring.renderOrder = 2

  const hitMesh = new THREE.Mesh(
    new THREE.SphereGeometry(0.74, 10, 8),
    new THREE.MeshBasicMaterial({ transparent: true, opacity: 0, depthWrite: false, colorWrite: false }),
  )
  hitMesh.userData.itemIndex = index

  group.add(frame, ticks, glyph, ring, hitMesh)

  const layout = nodeLayout(index, Math.max(1, props.items.length))
  const baseRotX = -0.1 + (index % 3) * 0.05
  const baseRotY = Math.sin(index * 1.7 + 0.6) * 0.34
  group.position.set(layout.x, layout.y, layout.z)
  group.rotation.set(baseRotX, baseRotY, Math.sin(index * 2.3) * 0.05)

  world.add(group)
  hitMeshes.push(hitMesh)

  const plumbPositions = new Float32Array([
    layout.x,
    FLOOR_Y,
    layout.z,
    layout.x,
    layout.y - 0.36,
    layout.z,
  ])
  const plumbGeometry = new THREE.BufferGeometry()
  plumbGeometry.setAttribute('position', new THREE.BufferAttribute(plumbPositions, 3))
  const plumbMaterial = new THREE.LineBasicMaterial({
    color,
    transparent: true,
    opacity: colors.plumbOpacity,
    depthWrite: false,
  })
  const plumb = new THREE.Line(plumbGeometry, plumbMaterial)
  plumb.renderOrder = 1
  world.add(plumb)

  const baseMaterial = new THREE.LineBasicMaterial({
    color,
    transparent: true,
    opacity: colors.baseOpacity,
    depthWrite: false,
  })
  const baseMarker = new THREE.LineLoop(
    new THREE.BufferGeometry().setFromPoints(createCirclePoints(0.07, 20)),
    baseMaterial,
  )
  baseMarker.position.set(layout.x, FLOOR_Y + 0.002, layout.z)
  baseMarker.rotation.x = -Math.PI / 2
  baseMarker.renderOrder = 1
  world.add(baseMarker)

  itemNodes.push({
    type: item.type,
    group,
    ring,
    frameMaterial,
    tickMaterial,
    glyphMaterials,
    ringMaterial,
    plumbGeometry,
    plumbPositions,
    plumbMaterial,
    baseMaterial,
    baseY: layout.y,
    baseRotX,
    baseRotY,
    phase: index * 1.37,
    scale: 1,
    tagMode: layout.tagMode,
    tagSide: layout.tagSide,
  })
}

function createParticles(count: number, colors: ScenePalette) {
  const safeCount = Math.min(900, Math.max(80, Math.round(count)))
  const positions = new Float32Array(safeCount * 3)
  let seed = 481516
  const random = () => {
    seed = (seed * 1664525 + 1013904223) >>> 0
    return seed / 4294967296
  }
  for (let index = 0; index < safeCount; index += 1) {
    const radius = 2.4 + random() * 4.4
    const theta = random() * Math.PI * 2
    const phi = Math.acos(2 * random() - 1)
    positions[index * 3] = radius * Math.sin(phi) * Math.cos(theta)
    positions[index * 3 + 1] = radius * Math.cos(phi) * 0.46 + 0.55
    positions[index * 3 + 2] = radius * Math.sin(phi) * Math.sin(theta) * 0.7 - 0.4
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
    new THREE.BufferGeometry().setFromPoints(createCirclePoints(2.86, 160, true)),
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
    opacity: 0.36,
    depthWrite: false,
  })
  const cross = new THREE.LineSegments(
    new THREE.BufferGeometry().setFromPoints([
      new THREE.Vector3(-0.2, 0, 0),
      new THREE.Vector3(0.2, 0, 0),
      new THREE.Vector3(0, 0, -0.2),
      new THREE.Vector3(0, 0, 0.2),
    ]),
    originMaterial,
  )
  cross.position.y = FLOOR_Y + 0.003
  cross.renderOrder = 1
  world.add(cross)
}

function applyTheme() {
  if (!renderer) return
  const colors = palette()
  itemNodes.forEach((node) => {
    const color = colorForType(node.type, colors)
    node.frameMaterial.color.setHex(color)
    node.tickMaterial.color.setHex(color)
    node.glyphMaterials.forEach((material) => material.color.setHex(color))
    node.ringMaterial.color.setHex(color)
    node.plumbMaterial.color.setHex(color)
    node.baseMaterial.color.setHex(color)
    node.frameMaterial.opacity = colors.frameOpacity
    node.tickMaterial.opacity = colors.frameOpacity * 0.5
    node.glyphMaterials.forEach((material) => {
      material.opacity = colors.glyphOpacity
    })
    node.ringMaterial.opacity = colors.ringOpacity
    node.plumbMaterial.opacity = colors.plumbOpacity
    node.baseMaterial.opacity = colors.baseOpacity
  })
  if (surveyRingMaterial) {
    surveyRingMaterial.color.setHex(colors.grid)
    surveyRingMaterial.opacity = colors.surveyOpacity
  }
  if (originMaterial) {
    originMaterial.color.setHex(colors.acid)
  }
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
}

function resizeScene() {
  if (!rootRef.value || !renderer || !camera) return
  const rect = rootRef.value.getBoundingClientRect()
  width = Math.max(1, Math.round(rect.width))
  height = Math.max(1, Math.round(rect.height))
  renderer.setPixelRatio(Math.min(window.devicePixelRatio || 1, 1.75))
  renderer.setSize(width, height, false)
  camera.aspect = width / height
  camera.updateProjectionMatrix()
}

function updateScrollProgress() {
  if (!rootRef.value) return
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
      cy = sy - 50
      anchorY = sy - 34
    } else {
      cx = sx + side * 58
      cy = sy - 2
      anchorX = sx + side * 34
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

  world.rotation.y = pointer.x * 0.16 + scrollCurrent * 0.5
  world.rotation.x = -pointer.y * 0.045 + scrollCurrent * 0.06
  camera.position.x = pointer.x * 0.16
  camera.position.y = 0.56 - pointer.y * 0.1 + scrollCurrent * 0.12
  camera.position.z = 8.7 - scrollCurrent * 1.1
  camera.lookAt(0, 0.56, 0)

  const response = 1 - Math.exp(-delta * 8)
  itemNodes.forEach((node, index) => {
    const active = activeIndex.value === index
    const targetScale = active ? 1.18 : 1
    node.scale += (targetScale - node.scale) * response
    node.group.scale.setScalar(node.scale)
    node.group.rotation.y =
      node.baseRotY + Math.sin(elapsed * 0.2 + node.phase) * 0.1 + (active ? Math.sin(elapsed * 0.7) * 0.05 : 0)
    node.group.rotation.x = node.baseRotX + Math.sin(elapsed * 0.3 + node.phase) * 0.03
    node.group.position.y = node.baseY + FIELD_LIFT + Math.sin(elapsed * 0.55 + node.phase) * 0.07
    node.ring.rotation.z += delta * (active ? 0.9 : 0.22)

    node.frameMaterial.opacity +=
      ((active ? 1 : colors.frameOpacity) - node.frameMaterial.opacity) * response
    node.tickMaterial.opacity +=
      ((active ? 0.82 : colors.frameOpacity * 0.5) - node.tickMaterial.opacity) * response
    node.glyphMaterials.forEach((material) => {
      material.opacity += ((active ? 1 : colors.glyphOpacity) - material.opacity) * response
    })
    node.ringMaterial.opacity +=
      ((active ? 0.78 : colors.ringOpacity) - node.ringMaterial.opacity) * response
    node.plumbMaterial.opacity +=
      ((active ? 0.5 : colors.plumbOpacity) - node.plumbMaterial.opacity) * response
    node.baseMaterial.opacity +=
      ((active ? 0.62 : colors.baseOpacity) - node.baseMaterial.opacity) * response

    node.plumbPositions[4] = node.group.position.y - 0.36
    node.plumbGeometry.attributes.position.needsUpdate = true
  })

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

  const colors = palette()
  scene = new THREE.Scene()
  camera = new THREE.PerspectiveCamera(38, 1, 0.1, 40)
  camera.position.set(0, 0.56, 8.7)
  camera.lookAt(0, 0.56, 0)
  world = new THREE.Group()
  scene.add(world)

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
  itemNodes.length = 0
  hitMeshes.length = 0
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
  inset: 8% 4%;
  pointer-events: none;
  background:
    radial-gradient(circle at 50% 44%, rgb(var(--fx-acid-rgb) / 0.08), transparent 36%),
    radial-gradient(circle at 18% 24%, rgb(var(--fx-teal-rgb) / 0.05), transparent 32%);
  filter: blur(16px);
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
  background: rgb(var(--surface-rgb) / 0.55);
  color: rgb(var(--tag-rgb));
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 8px;
  font-weight: 600;
  letter-spacing: 0.06em;
  line-height: 1;
  opacity: 0.86;
  backdrop-filter: blur(6px);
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

/* 底部索引：编号、类型、标题都可读，替代原来的浮窗卡片 */
.field-index {
  position: absolute;
  inset: auto 0 0;
  z-index: 4;
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  column-gap: 14px;
  padding: 14px 14px 12px;
  border-top: 1px solid rgb(var(--paper-rgb) / 0.1);
  background: linear-gradient(
    to top,
    rgb(var(--surface-2-rgb) / 0.96) 0%,
    rgb(var(--surface-2-rgb) / 0.88) 64%,
    rgb(var(--surface-2-rgb) / 0) 100%
  );
  pointer-events: none;
}
[data-theme='light'] .field-index {
  background: linear-gradient(
    to top,
    rgb(var(--surface-rgb) / 0.94) 0%,
    rgb(var(--surface-rgb) / 0.82) 64%,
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
  border-top: 1px solid rgb(var(--paper-rgb) / 0.09);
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
