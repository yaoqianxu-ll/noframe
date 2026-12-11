<template>
  <canvas ref="canvasRef" class="particle-field" aria-hidden="true" />
</template>

<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref } from 'vue'

interface Particle {
  x: number
  y: number
  vx: number
  vy: number
  r: number
  alpha: number
  phase: number
}

const props = withDefaults(defineProps<{
  density?: number
  color?: string
  opacity?: number
  interactive?: boolean
}>(), {
  density: 64,
  color: '200, 255, 46',
  opacity: 1,
  interactive: true,
})

const canvasRef = ref<HTMLCanvasElement | null>(null)
let ctx: CanvasRenderingContext2D | null = null
let particles: Particle[] = []
let raf = 0
let width = 0
let height = 0
let mouse = { x: -9999, y: -9999 }
let reducedMotion = false
let hidden = false

function resize() {
  const canvas = canvasRef.value
  if (!canvas) return
  const parent = canvas.parentElement
  if (!parent) return
  const dpr = Math.min(window.devicePixelRatio || 1, 2)
  width = parent.clientWidth
  height = parent.clientHeight
  canvas.width = width * dpr
  canvas.height = height * dpr
  canvas.style.width = `${width}px`
  canvas.style.height = `${height}px`
  ctx = canvas.getContext('2d')
  ctx?.setTransform(dpr, 0, 0, dpr, 0, 0)
  createParticles()
}

function createParticles() {
  const count = width < 768 ? Math.round(props.density * 0.45) : props.density
  particles = Array.from({ length: count }, () => ({
    x: Math.random() * width,
    y: Math.random() * height,
    vx: (Math.random() - 0.5) * 0.3,
    vy: (Math.random() - 0.5) * 0.3,
    r: Math.random() * 1.5 + 0.5,
    alpha: Math.random() * 0.45 + 0.18,
    phase: Math.random() * Math.PI * 2,
  }))
}

function step(time: number) {
  if (!ctx) return
  ctx.clearRect(0, 0, width, height)
  const linkEnabled = width >= 768
  const t = time / 1000

  for (const p of particles) {
    p.x += p.vx
    p.y += p.vy
    if (p.x < 0 || p.x > width) p.vx *= -1
    if (p.y < 0 || p.y > height) p.vy *= -1

    if (props.interactive) {
      const dx = p.x - mouse.x
      const dy = p.y - mouse.y
      const distance = Math.hypot(dx, dy)
      if (distance < 110 && distance > 0.1) {
        const force = (110 - distance) / 110
        p.x += (dx / distance) * force * 1.4
        p.y += (dy / distance) * force * 1.4
      }
    }

    const twinkle = 0.72 + 0.28 * Math.sin(t * 0.9 + p.phase)
    ctx.beginPath()
    ctx.arc(p.x, p.y, p.r, 0, Math.PI * 2)
    ctx.fillStyle = `rgba(${props.color}, ${p.alpha * twinkle * props.opacity})`
    ctx.fill()
  }

  if (linkEnabled) {
    for (let i = 0; i < particles.length; i++) {
      for (let j = i + 1; j < particles.length; j++) {
        const a = particles[i]
        const b = particles[j]
        const distance = Math.hypot(a.x - b.x, a.y - b.y)
        if (distance < 104) {
          ctx.beginPath()
          ctx.moveTo(a.x, a.y)
          ctx.lineTo(b.x, b.y)
          ctx.strokeStyle = `rgba(${props.color}, ${0.07 * (1 - distance / 104) * props.opacity})`
          ctx.lineWidth = 0.6
          ctx.stroke()
        }
      }
    }
  }

  raf = requestAnimationFrame(step)
}

function drawStatic() {
  if (!ctx) return
  ctx.clearRect(0, 0, width, height)
  for (const p of particles) {
    ctx.beginPath()
    ctx.arc(p.x, p.y, p.r, 0, Math.PI * 2)
    ctx.fillStyle = `rgba(${props.color}, ${p.alpha * 0.6 * props.opacity})`
    ctx.fill()
  }
}

function onMouseMove(event: MouseEvent) {
  const rect = canvasRef.value?.getBoundingClientRect()
  if (!rect) return
  mouse = { x: event.clientX - rect.left, y: event.clientY - rect.top }
}

function onMouseLeave() {
  mouse = { x: -9999, y: -9999 }
}

function onVisibilityChange() {
  hidden = document.hidden
  if (!hidden && !reducedMotion) {
    cancelAnimationFrame(raf)
    raf = requestAnimationFrame(step)
  }
}

let resizeObserver: ResizeObserver | null = null

onMounted(() => {
  reducedMotion = window.matchMedia('(prefers-reduced-motion: reduce)').matches
  resize()
  if (reducedMotion) {
    drawStatic()
    return
  }
  raf = requestAnimationFrame(step)
  window.addEventListener('mousemove', onMouseMove, { passive: true })
  window.addEventListener('mouseout', onMouseLeave)
  document.addEventListener('visibilitychange', onVisibilityChange)
  if (canvasRef.value?.parentElement) {
    resizeObserver = new ResizeObserver(() => resize())
    resizeObserver.observe(canvasRef.value.parentElement)
  }
})

onBeforeUnmount(() => {
  cancelAnimationFrame(raf)
  window.removeEventListener('mousemove', onMouseMove)
  window.removeEventListener('mouseout', onMouseLeave)
  document.removeEventListener('visibilitychange', onVisibilityChange)
  resizeObserver?.disconnect()
})
</script>

<style scoped>
.particle-field {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  pointer-events: none;
}
</style>
