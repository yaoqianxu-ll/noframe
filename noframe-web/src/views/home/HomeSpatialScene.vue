<template>
  <div ref="rootRef" class="spatial-scene" role="group" aria-label="3D 内容星图，可点击作品、文章与实验进入详情">
    <canvas
      ref="canvasRef"
      class="spatial-canvas"
      aria-hidden="true"
      @pointermove="handlePointerMove"
      @pointerleave="handlePointerLeave"
      @click="handleCanvasClick"
    />

    <div v-if="ready" class="spatial-labels" aria-label="内容入口">
      <button
        v-for="(item, index) in items"
        :key="item.id"
        :ref="(element) => setLabelRef(element, index)"
        type="button"
        class="spatial-label"
        :class="{ 'is-active': activeIndex === index }"
        :data-type="item.type"
        :aria-label="`进入${SPATIAL_TYPE_LABELS[item.type]}：${item.title}`"
        @mouseenter="setLabelHover(index)"
        @mouseleave="clearLabelHover(index)"
        @focus="setLabelHover(index)"
        @blur="clearLabelHover(index)"
        @click="emit('select', item.path)"
      >
        <span class="label-signal" aria-hidden="true" />
        <span class="label-copy">
          <span class="label-kind">{{ SPATIAL_TYPE_LABELS[item.type] }}</span>
          <strong>{{ item.title }}</strong>
        </span>
        <ArrowUpRight :size="12" class="label-arrow" aria-hidden="true" />
      </button>
    </div>

    <div v-if="!ready" class="scene-status" role="status" aria-live="polite">
      <span class="status-dot" aria-hidden="true" />
      <span>正在构建空间场景</span>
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
  fillMaterial: THREE.MeshStandardMaterial
  edgeMaterial: THREE.LineBasicMaterial
  haloMaterial: THREE.MeshBasicMaterial
  baseY: number
  baseRotX: number
  phase: number
  scale: number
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
  coreOpacity: number
  particleOpacity: number
  particleSize: number
}

const rootRef = ref<HTMLElement | null>(null)
const canvasRef = ref<HTMLCanvasElement | null>(null)
const ready = ref(false)
const activeIndex = ref(-1)
const labelRefs: Array<HTMLElement | undefined> = []
const labelSizes: Array<{ width: number; height: number } | undefined> = []

let renderer: THREE.WebGLRenderer | null = null
let scene: THREE.Scene | null = null
let camera: THREE.PerspectiveCamera | null = null
let world: THREE.Group | null = null
let core: THREE.Group | null = null
let particleLayer: THREE.Group | null = null
let particles: THREE.Points | null = null
let particleGeometry: THREE.BufferGeometry | null = null
let particleMaterial: THREE.PointsMaterial | null = null
let grid: THREE.GridHelper | null = null
let gridMaterial: THREE.LineBasicMaterial | null = null
let ambientLight: THREE.AmbientLight | null = null
let keyLight: THREE.DirectionalLight | null = null
let acidLight: THREE.PointLight | null = null
let tealLight: THREE.PointLight | null = null
let contextLostHandler: ((event: Event) => void) | null = null

const itemNodes: SceneItemNode[] = []
const hitMeshes: THREE.Mesh[] = []
const coreMaterials: Array<{ material: THREE.Material & { color?: THREE.Color }; tone: 'acid' | 'teal' }> = []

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
let labelHoverIndex = -1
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
      ambient: 0.85,
      keyLight: 2.2,
      fillOpacity: 0.24,
      edgeOpacity: 0.82,
      haloOpacity: 0.22,
      coreOpacity: 0.78,
      particleOpacity: 0.58,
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
    keyLight: 2.7,
    fillOpacity: 0.3,
    edgeOpacity: 0.9,
    haloOpacity: 0.26,
    coreOpacity: 0.74,
    particleOpacity: 0.42,
    particleSize: 0.032,
  }
}

function colorForType(type: SpatialItemType, colors: ScenePalette) {
  if (type === 'work') return colors.ember
  if (type === 'lab') return colors.teal
  return colors.acid
}

function geometryForType(type: SpatialItemType) {
  if (type === 'work') return new THREE.BoxGeometry(0.8, 0.8, 0.8, 1, 1, 1)
  if (type === 'lab') return new THREE.TorusKnotGeometry(0.43, 0.125, 48, 6, 2, 3)
  return new THREE.IcosahedronGeometry(0.64, 1)
}

function createItemNode(item: SpatialItem, index: number, colors: ScenePalette) {
  if (!world) return
  const group = new THREE.Group()
  const color = colorForType(item.type, colors)
  const geometry = geometryForType(item.type)

  const fillMaterial = new THREE.MeshStandardMaterial({
    color,
    emissive: color,
    emissiveIntensity: 0.46,
    transparent: true,
    opacity: colors.fillOpacity,
    roughness: 0.25,
    metalness: 0.56,
    flatShading: true,
    depthWrite: false,
    side: THREE.DoubleSide,
  })
  const fillMesh = new THREE.Mesh(geometry, fillMaterial)
  fillMesh.renderOrder = 2

  const edgeGeometry = new THREE.EdgesGeometry(geometry, 18)
  const edgeMaterial = new THREE.LineBasicMaterial({
    color,
    transparent: true,
    opacity: colors.edgeOpacity,
    depthWrite: false,
  })
  const edges = new THREE.LineSegments(edgeGeometry, edgeMaterial)
  edges.renderOrder = 3

  const haloMaterial = new THREE.MeshBasicMaterial({
    color,
    transparent: true,
    opacity: colors.haloOpacity,
    depthWrite: false,
  })
  const halo = new THREE.Mesh(new THREE.TorusGeometry(0.84, 0.0055, 4, 72), haloMaterial)
  halo.rotation.set(Math.PI / 2 + (index % 2) * 0.4, index * 0.62, index * 0.31)

  const hitMesh = new THREE.Mesh(
    new THREE.SphereGeometry(0.95, 12, 10),
    new THREE.MeshBasicMaterial({ transparent: true, opacity: 0, depthWrite: false, colorWrite: false }),
  )
  hitMesh.userData.itemIndex = index

  group.add(fillMesh, edges, halo, hitMesh)
  if (item.type === 'work') {
    group.rotation.set(0.55, 0.7, 0.18)
  } else if (item.type === 'lab') {
    group.rotation.set(0.3, index * 0.7, 0.2)
  }

  const count = Math.max(1, props.items.length)
  const angle = -Math.PI / 2 + (index / count) * Math.PI * 2
  const baseX = count === 1 ? 0 : Math.cos(angle) * 2.36
  const baseZ = count === 1 ? 0 : Math.sin(angle) * 1.38
  const baseY = count === 1 ? 0 : Math.sin(index * 2.15 + 0.45) * 0.68
  group.position.set(baseX, baseY, baseZ)

  world.add(group)
  hitMeshes.push(hitMesh)
  itemNodes.push({
    type: item.type,
    group,
    halo,
    fillMaterial,
    edgeMaterial,
    haloMaterial,
    baseY,
    baseRotX: group.rotation.x,
    phase: index * 1.37,
    scale: 1,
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
    const radius = 2.3 + random() * 4.6
    const theta = random() * Math.PI * 2
    const phi = Math.acos(2 * random() - 1)
    positions[index * 3] = radius * Math.sin(phi) * Math.cos(theta)
    positions[index * 3 + 1] = radius * Math.cos(phi) * 0.62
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

function createCore(colors: ScenePalette) {
  core = new THREE.Group()
  const geometry = new THREE.IcosahedronGeometry(0.23, 1)

  const solidMaterial = new THREE.MeshStandardMaterial({
    color: colors.acid,
    emissive: colors.acid,
    emissiveIntensity: 1.35,
    roughness: 0.22,
    metalness: 0.55,
    transparent: true,
    opacity: 0.9,
  })
  const solid = new THREE.Mesh(geometry, solidMaterial)
  coreMaterials.push({ material: solidMaterial, tone: 'acid' })

  const wireMaterial = new THREE.LineBasicMaterial({
    color: colors.acid,
    transparent: true,
    opacity: colors.coreOpacity,
  })
  const wire = new THREE.LineSegments(new THREE.EdgesGeometry(geometry), wireMaterial)
  coreMaterials.push({ material: wireMaterial, tone: 'acid' })
  core.add(solid, wire)

  ;[
    { radius: 0.58, rotation: [Math.PI / 2.2, 0.2, 0.4], tone: 'acid' as const },
    { radius: 0.76, rotation: [0.2, Math.PI / 2.6, -0.35], tone: 'teal' as const },
  ].forEach((ring) => {
    const material = new THREE.MeshBasicMaterial({
      color: ring.tone === 'acid' ? colors.acid : colors.teal,
      transparent: true,
      opacity: colors.haloOpacity + 0.08,
      depthWrite: false,
    })
    const mesh = new THREE.Mesh(new THREE.TorusGeometry(ring.radius, 0.0045, 4, 80), material)
    mesh.rotation.set(ring.rotation[0], ring.rotation[1], ring.rotation[2])
    coreMaterials.push({ material, tone: ring.tone })
    core?.add(mesh)
  })

  world?.add(core)
}

function applyTheme() {
  if (!renderer) return
  const colors = palette()
  itemNodes.forEach((node) => {
    const color = colorForType(node.type, colors)
    node.fillMaterial.color.setHex(color)
    node.fillMaterial.emissive.setHex(color)
    node.edgeMaterial.color.setHex(color)
    node.haloMaterial.color.setHex(color)
  })
  coreMaterials.forEach(({ material, tone }) => {
    material.color?.setHex(tone === 'acid' ? colors.acid : colors.teal)
  })
  if (particleMaterial) {
    particleMaterial.color.setHex(colors.particles)
    particleMaterial.opacity = colors.particleOpacity
    particleMaterial.size = colors.particleSize
    particleMaterial.blending = props.isDark ? THREE.AdditiveBlending : THREE.NormalBlending
    particleMaterial.needsUpdate = true
  }
  if (gridMaterial) {
    gridMaterial.color.setHex(colors.grid)
    gridMaterial.opacity = props.isDark ? 0.15 : 0.13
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

function setLabelRef(element: unknown, index: number) {
  if (element instanceof HTMLElement) {
    labelRefs[index] = element
    labelSizes[index] = {
      width: element.offsetWidth || 148,
      height: element.offsetHeight || 36,
    }
  }
}

function setLabelHover(index: number) {
  labelHoverIndex = index
  syncActiveIndex()
}

function clearLabelHover(index: number) {
  if (labelHoverIndex === index) labelHoverIndex = -1
  syncActiveIndex()
}

function syncActiveIndex() {
  const nextIndex = labelHoverIndex >= 0 ? labelHoverIndex : rayHoverIndex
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

function updateLabels() {
  const activeCamera = camera
  if (!activeCamera) return
  const placements: Array<{ left: number; right: number; top: number; bottom: number }> = []
  const overlaps = (
    a: { left: number; right: number; top: number; bottom: number },
    b: { left: number; right: number; top: number; bottom: number },
  ) =>
    a.left < b.right + 6 &&
    a.right + 6 > b.left &&
    a.top < b.bottom + 6 &&
    a.bottom + 6 > b.top

  itemNodes.forEach((node, index) => {
    const label = labelRefs[index]
    if (!label) return
    projected.set(0, 0.8, 0)
    node.group.localToWorld(projected)
    projected.project(activeCamera)
    if (projected.z > 1 || projected.z < -1) {
      label.style.visibility = 'hidden'
      return
    }
    label.style.visibility = 'visible'
    const size = labelSizes[index] ?? { width: 148, height: 36 }
    const halfWidth = Math.min(size.width / 2, width / 2 - 8)
    const x = Math.min(width - halfWidth - 6, Math.max(halfWidth + 6, (projected.x * 0.5 + 0.5) * width))
    const rawBottom = (-projected.y * 0.5 + 0.5) * height
    const minBottom = size.height + 6
    const maxBottom = height - 6
    let bottom = Math.min(maxBottom, Math.max(minBottom, rawBottom))
    const makeRect = (candidateX: number, candidateBottom: number) => ({
      left: candidateX - halfWidth,
      right: candidateX + halfWidth,
      top: candidateBottom - size.height,
      bottom: candidateBottom,
    })

    let rect = makeRect(x, bottom)
    if (placements.some((placed) => overlaps(rect, placed))) {
      const step = size.height + 8
      const directions = rawBottom < height * 0.55 ? [-1, 1] : [1, -1]
      let resolved = rect
      for (const direction of directions) {
        for (let attempt = 1; attempt <= 3; attempt += 1) {
          const candidateBottom = Math.min(
            maxBottom,
            Math.max(minBottom, bottom + direction * step * attempt),
          )
          const candidate = makeRect(x, candidateBottom)
          if (!placements.some((placed) => overlaps(candidate, placed))) {
            bottom = candidateBottom
            resolved = candidate
            break
          }
        }
        if (resolved !== rect) break
      }
      rect = resolved
    }
    placements.push(rect)
    label.style.transform = `translate3d(${x.toFixed(1)}px, ${bottom.toFixed(1)}px, 0) translate(-50%, -100%) translateY(-8px)`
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

  world.rotation.y = pointer.x * 0.17 + scrollCurrent * 0.62
  world.rotation.x = -pointer.y * 0.055 + scrollCurrent * 0.08
  camera.position.x = pointer.x * 0.22
  camera.position.y = 0.25 - pointer.y * 0.12 + scrollCurrent * 0.16
  camera.position.z = 8.8 - scrollCurrent * 1.25
  camera.lookAt(0, 0.03, 0)

  const response = 1 - Math.exp(-delta * 8)
  itemNodes.forEach((node, index) => {
    const active = activeIndex.value === index
    const targetScale = active ? 1.16 : 1
    node.scale += (targetScale - node.scale) * response
    node.group.scale.setScalar(node.scale)
    node.group.rotation.y += delta * (active ? 1.1 : 0.27)
    node.group.rotation.x =
      node.baseRotX +
      Math.sin(elapsed * 0.36 + node.phase) * 0.06 +
      (active ? Math.cos(elapsed * 0.8) * 0.025 : 0)
    node.group.position.y = node.baseY + Math.sin(elapsed * 0.72 + node.phase) * 0.1
    node.halo.rotation.z += delta * (active ? 0.45 : 0.08)
    node.fillMaterial.opacity +=
      ((active ? colors.fillOpacity + 0.22 : colors.fillOpacity) - node.fillMaterial.opacity) *
      response
    node.fillMaterial.emissiveIntensity +=
      ((active ? 0.86 : 0.46) - node.fillMaterial.emissiveIntensity) * response
    node.edgeMaterial.opacity +=
      ((active ? 1 : colors.edgeOpacity) - node.edgeMaterial.opacity) * response
    node.haloMaterial.opacity +=
      ((active ? 0.72 : colors.haloOpacity) - node.haloMaterial.opacity) * response
  })

  if (core) {
    core.rotation.y += delta * 0.1
    core.rotation.x = Math.sin(elapsed * 0.24) * 0.18
  }
  if (particleLayer) {
    particleLayer.rotation.y = elapsed * 0.012 + pointer.x * 0.03
    particleLayer.rotation.x = pointer.y * 0.014
  }

  world.updateMatrixWorld(true)
  castPointer()
  syncActiveIndex()
  updateLabels()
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
  camera = new THREE.PerspectiveCamera(40, 1, 0.1, 40)
  camera.position.set(0, 0.25, 8.8)
  camera.lookAt(0, 0, 0)
  world = new THREE.Group()
  scene.add(world)

  ambientLight = new THREE.AmbientLight(0xffffff, colors.ambient)
  keyLight = new THREE.DirectionalLight(0xffffff, colors.keyLight)
  keyLight.position.set(3, 4, 5)
  acidLight = new THREE.PointLight(colors.acid, 16, 12, 1.8)
  acidLight.position.set(-4, 2.2, 3)
  tealLight = new THREE.PointLight(colors.teal, 11, 11, 1.8)
  tealLight.position.set(4, -2, 1.5)
  scene.add(ambientLight, keyLight, acidLight, tealLight)

  grid = new THREE.GridHelper(13, 22, 0xffffff, 0xffffff)
  gridMaterial = grid.material as THREE.LineBasicMaterial
  gridMaterial.vertexColors = false
  gridMaterial.transparent = true
  gridMaterial.opacity = props.isDark ? 0.15 : 0.13
  gridMaterial.depthWrite = false
  gridMaterial.color.setHex(colors.grid)
  grid.position.y = -2.05
  world.add(grid)

  core = null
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
  renderer?.dispose()
  renderer?.forceContextLoss()
  renderer = null
  scene = null
  camera = null
  world = null
  core = null
  particleLayer = null
  particles = null
  particleGeometry = null
  particleMaterial = null
  grid = null
  gridMaterial = null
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
  min-height: 420px;
  overflow: hidden;
  isolation: isolate;
}
.spatial-scene::before {
  content: '';
  position: absolute;
  inset: 8% 4%;
  pointer-events: none;
  background:
    radial-gradient(circle at 50% 48%, rgb(var(--fx-acid-rgb) / 0.12), transparent 34%),
    radial-gradient(circle at 18% 24%, rgb(var(--fx-teal-rgb) / 0.08), transparent 32%);
  filter: blur(14px);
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
.spatial-labels {
  position: absolute;
  inset: 0;
  pointer-events: none;
}
.spatial-label {
  --label-rgb: var(--acid-rgb);
  position: absolute;
  top: 0;
  left: 0;
  display: flex;
  width: max-content;
  max-width: min(182px, 46%);
  align-items: center;
  gap: 8px;
  padding: 7px 9px;
  border: 1px solid rgb(var(--paper-rgb) / 0.14);
  background: rgb(var(--surface-2-rgb) / 0.72);
  color: rgb(var(--paper-rgb));
  text-align: left;
  pointer-events: auto;
  opacity: 0.84;
  backdrop-filter: blur(12px);
  transition:
    opacity 0.2s,
    border-color 0.2s,
    background 0.2s,
    box-shadow 0.2s;
  will-change: transform;
}
.spatial-label[data-type='article'] {
  --label-rgb: var(--acid-rgb);
}
.spatial-label[data-type='work'] {
  --label-rgb: var(--ember-rgb);
}
.spatial-label[data-type='lab'] {
  --label-rgb: var(--fx-teal-rgb);
}
.spatial-label.is-active,
.spatial-label:hover,
.spatial-label:focus-visible {
  z-index: 2;
  border-color: rgb(var(--label-rgb) / 0.7);
  background: rgb(var(--surface-rgb) / 0.95);
  box-shadow:
    0 10px 28px rgb(0 0 0 / 0.2),
    0 0 20px rgb(var(--label-rgb) / 0.12);
  outline: none;
  opacity: 1;
}
.spatial-label:focus-visible {
  box-shadow: 0 0 0 2px rgb(var(--acid-rgb) / 0.7);
}
.label-signal {
  width: 6px;
  height: 6px;
  flex: none;
  border-radius: 999px;
  background: rgb(var(--label-rgb));
  box-shadow: 0 0 10px rgb(var(--label-rgb) / 0.75);
}
.label-copy {
  display: flex;
  min-width: 0;
  flex-direction: column;
  gap: 2px;
}
.label-kind {
  font-family: 'JetBrains Mono', 'Microsoft YaHei UI', 'Microsoft YaHei', monospace;
  font-size: 8px;
  line-height: 1;
  letter-spacing: 0.16em;
  color: rgb(var(--label-rgb));
}
.label-copy strong {
  display: block;
  overflow: hidden;
  font-family: 'Space Grotesk', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  font-size: 11.5px;
  font-weight: 600;
  line-height: 1.25;
  letter-spacing: -0.01em;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.label-arrow {
  flex: none;
  margin-left: auto;
  color: rgb(var(--paper-rgb) / 0.36);
  transition:
    color 0.2s,
    transform 0.2s;
}
.spatial-label.is-active .label-arrow,
.spatial-label:hover .label-arrow {
  color: rgb(var(--label-rgb));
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
@media (max-width: 760px) {
  .spatial-scene {
    min-height: 360px;
  }
}
@media (prefers-reduced-motion: reduce) {
  .spatial-label,
  .label-arrow {
    transition: none;
  }
  .status-dot {
    animation: none;
  }
}
</style>
