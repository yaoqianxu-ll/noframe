<template>
  <canvas ref="canvasRef" class="click-spark" aria-hidden="true" />
</template>

<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref } from 'vue'
import { useThemeStore } from '@/stores/theme'

interface Spark {
  x: number
  y: number
  angle: number
  distance: number
  alpha: number
  speed: number
  color: string
}

const canvasRef = ref<HTMLCanvasElement | null>(null)
const theme = useThemeStore()
let ctx: CanvasRenderingContext2D | null = null
let width = 0
let height = 0
let sparks: Spark[] = []
let running = false
let reduced = false
let raf = 0

function resize() {
  const canvas = canvasRef.value
  if (!canvas) return
  const dpr = Math.min(window.devicePixelRatio || 1, 2)
  width = window.innerWidth
  height = window.innerHeight
  canvas.width = width * dpr
  canvas.height = height * dpr
  canvas.style.width = `${width}px`
  canvas.style.height = `${height}px`
  ctx = canvas.getContext('2d')
  ctx?.setTransform(dpr, 0, 0, dpr, 0, 0)
}

function spawn(x: number, y: number) {
  const colors = theme.isDark
    ? ['200, 255, 46', '255, 92, 40', '242, 239, 233']
    : ['95, 122, 0', '184, 67, 31', '23, 22, 20']
  for (let i = 0; i < 10; i++) {
    sparks.push({
      x,
      y,
      angle: (Math.PI * 2 * i) / 10 + Math.random() * 0.5,
      distance: 4,
      alpha: 1,
      speed: 2.2 + Math.random() * 2.4,
      color: colors[i % colors.length],
    })
  }
  if (!running) {
    running = true
    raf = requestAnimationFrame(animate)
  }
}

function animate() {
  if (!ctx) return
  ctx.clearRect(0, 0, width, height)
  for (const spark of sparks) {
    spark.distance += spark.speed
    spark.alpha -= 0.035
    const x = spark.x + Math.cos(spark.angle) * spark.distance
    const y = spark.y + Math.sin(spark.angle) * spark.distance
    ctx.beginPath()
    ctx.moveTo(x, y)
    ctx.lineTo(
      spark.x + Math.cos(spark.angle) * spark.distance * 0.55,
      spark.y + Math.sin(spark.angle) * spark.distance * 0.55,
    )
    ctx.strokeStyle = `rgba(${spark.color}, ${Math.max(spark.alpha, 0)})`
    ctx.lineWidth = 1.4
    ctx.stroke()
  }
  sparks = sparks.filter((spark) => spark.alpha > 0)
  if (sparks.length > 0) {
    raf = requestAnimationFrame(animate)
  } else {
    running = false
    ctx.clearRect(0, 0, width, height)
  }
}

function onClick(event: PointerEvent) {
  if (reduced) return
  spawn(event.clientX, event.clientY)
}

onMounted(() => {
  reduced = window.matchMedia('(prefers-reduced-motion: reduce)').matches
  if (reduced) return
  resize()
  window.addEventListener('resize', resize)
  window.addEventListener('pointerdown', onClick, { passive: true })
})

onBeforeUnmount(() => {
  cancelAnimationFrame(raf)
  window.removeEventListener('resize', resize)
  window.removeEventListener('pointerdown', onClick)
})
</script>

<style scoped>
.click-spark {
  position: fixed;
  inset: 0;
  z-index: 70;
  width: 100%;
  height: 100%;
  pointer-events: none;
}
</style>
