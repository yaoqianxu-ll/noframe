<template>
  <canvas
    ref="canvasRef"
    class="hyperspeed"
    :style="{ opacity: theme.isDark ? 0.72 : 0.16 }"
    aria-hidden="true"
  />
</template>

<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref } from 'vue'
import { useThemeStore } from '@/stores/theme'

const props = withDefaults(defineProps<{
  density?: number
  speed?: number
}>(), {
  density: 220,
  speed: 0.0042,
})

const canvasRef = ref<HTMLCanvasElement | null>(null)
const theme = useThemeStore()
let ctx: CanvasRenderingContext2D | null = null
let width = 0
let height = 0
let raf = 0
let particles: { x: number; y: number; z: number; pz: number }[] = []
let reduced = false
let hidden = false
let observer: ResizeObserver | null = null

function resetStar(star?: { x: number; y: number; z: number; pz: number }) {
  const target = star ?? { x: 0, y: 0, z: 0, pz: 0 }
  target.x = (Math.random() - 0.5) * 2
  target.y = (Math.random() - 0.5) * 2
  target.z = Math.random() * 0.92 + 0.08
  target.pz = target.z
  return target
}

function resize() {
  const canvas = canvasRef.value
  const parent = canvas?.parentElement
  if (!canvas || !parent) return
  const dpr = Math.min(window.devicePixelRatio || 1, 2)
  width = parent.clientWidth
  height = parent.clientHeight
  canvas.width = width * dpr
  canvas.height = height * dpr
  canvas.style.width = `${width}px`
  canvas.style.height = `${height}px`
  ctx = canvas.getContext('2d')
  ctx?.setTransform(dpr, 0, 0, dpr, 0, 0)
  const count = width < 768 ? Math.round(props.density * 0.45) : props.density
  particles = Array.from({ length: count }, () => resetStar())
}

function starColor(alpha: number): string {
  return theme.isDark
    ? `rgba(200, 255, 46, ${alpha})`
    : `rgba(90, 94, 102, ${alpha})`
}

function draw() {
  if (!ctx) return
  ctx.clearRect(0, 0, width, height)
  const cx = width / 2
  const cy = height / 2
  const projection = Math.max(width, height) * 0.9

  for (const star of particles) {
    const sx = cx + (star.x / star.z) * projection * 0.5
    const sy = cy + (star.y / star.z) * projection * 0.5
    const px = cx + (star.x / star.pz) * projection * 0.5
    const py = cy + (star.y / star.pz) * projection * 0.5

    if (sx < -40 || sx > width + 40 || sy < -40 || sy > height + 40) {
      resetStar(star)
      continue
    }

    const depth = 1 - star.z
    ctx.beginPath()
    ctx.moveTo(px, py)
    ctx.lineTo(sx, sy)
    ctx.strokeStyle = starColor(Math.min(0.7, depth * 0.65 + 0.06))
    ctx.lineWidth = Math.max(0.4, depth * 1.6)
    ctx.stroke()

    star.pz = star.z
    star.z -= props.speed
    if (star.z <= 0.06) {
      resetStar(star)
    }
  }

  raf = requestAnimationFrame(draw)
}

function drawStatic() {
  if (!ctx || reduced) return
  ctx.clearRect(0, 0, width, height)
  for (const star of particles.slice(0, Math.round(particles.length * 0.55))) {
    const x = width / 2 + (star.x / star.z) * width * 0.22
    const y = height / 2 + (star.y / star.z) * height * 0.22
    ctx.beginPath()
    ctx.arc(x, y, 1.1, 0, Math.PI * 2)
    ctx.fillStyle = starColor(0.35)
    ctx.fill()
  }
}

function onVisibility() {
  hidden = document.hidden
  if (!hidden && !reduced) {
    cancelAnimationFrame(raf)
    raf = requestAnimationFrame(draw)
  }
}

onMounted(() => {
  reduced = window.matchMedia('(prefers-reduced-motion: reduce)').matches
  resize()
  if (reduced) {
    drawStatic()
    return
  }
  raf = requestAnimationFrame(draw)
  document.addEventListener('visibilitychange', onVisibility)
  if (canvasRef.value?.parentElement) {
    observer = new ResizeObserver(() => resize())
    observer.observe(canvasRef.value.parentElement)
  }
})

onBeforeUnmount(() => {
  cancelAnimationFrame(raf)
  document.removeEventListener('visibilitychange', onVisibility)
  observer?.disconnect()
})
</script>

<style scoped>
.hyperspeed {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  pointer-events: none;
}
</style>
