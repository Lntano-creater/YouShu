<script setup>
import { ref, onMounted, onBeforeUnmount } from 'vue'

const canvasRef = ref(null)
let animId = null
let observer = null

const STAR_COUNT = 60
const STAR_COLORS = [
  'rgba(200,220,240,0.85)',
  'rgba(180,210,235,0.8)',
  'rgba(220,235,250,0.9)',
  'rgba(190,215,240,0.75)',
  'rgba(210,225,245,0.82)',
  'rgba(240,245,255,0.88)',
]

class Star {
  constructor(w, h, init = false) {
    this.reset(w, h, init)
  }

  reset(w, h, init = false) {
    this.x = Math.random() * w
    this.y = init ? Math.random() * h : -10 - Math.random() * 40
    this.size = 0.6 + Math.random() * 1.8
    this.baseAlpha = 0.25 + Math.random() * 0.45
    this.alpha = this.baseAlpha
    this.twinkleSpeed = 0.006 + Math.random() * 0.025
    this.twinklePhase = Math.random() * Math.PI * 2
    this.vy = 0.1 + Math.random() * 0.3
    this.vx = (Math.random() - 0.5) * 0.15
    this.color = STAR_COLORS[Math.floor(Math.random() * STAR_COLORS.length)]
    this.glowSize = this.size * (1.5 + Math.random() * 2.5)
  }

  update(w, h) {
    this.twinklePhase += this.twinkleSpeed
    this.alpha = this.baseAlpha + Math.sin(this.twinklePhase) * 0.2

    this.y += this.vy
    this.x += this.vx

    if (this.y > h + 10) {
      this.y = -10
      this.x = Math.random() * w
    }
    if (this.x > w + 10) this.x = -10
    if (this.x < -10) this.x = w + 10
  }

  draw(ctx) {
    ctx.save()
    ctx.globalAlpha = Math.max(0, Math.min(1, this.alpha))

    const glow = ctx.createRadialGradient(this.x, this.y, 0, this.x, this.y, this.glowSize)
    glow.addColorStop(0, this.color)
    glow.addColorStop(1, 'transparent')
    ctx.fillStyle = glow
    ctx.beginPath()
    ctx.arc(this.x, this.y, this.glowSize, 0, Math.PI * 2)
    ctx.fill()

    ctx.fillStyle = this.color
    ctx.beginPath()
    ctx.arc(this.x, this.y, this.size * 0.4, 0, Math.PI * 2)
    ctx.fill()

    if (this.size > 1.4 && this.alpha > 0.6) {
      ctx.strokeStyle = this.color
      ctx.lineWidth = 0.35
      ctx.beginPath()
      ctx.moveTo(this.x - this.size * 1.6, this.y)
      ctx.lineTo(this.x + this.size * 1.6, this.y)
      ctx.moveTo(this.x, this.y - this.size * 1.6)
      ctx.lineTo(this.x, this.y + this.size * 1.6)
      ctx.stroke()
    }

    ctx.restore()
  }
}

onMounted(() => {
  const canvas = canvasRef.value
  if (!canvas) return
  const ctx = canvas.getContext('2d')
  const parent = canvas.parentElement

  let w = 0, h = 0

  function resize() {
    const rect = parent.getBoundingClientRect()
    w = canvas.width = rect.width || 220
    h = canvas.height = rect.height || 52
  }
  resize()

  if (window.ResizeObserver) {
    observer = new ResizeObserver(() => resize())
    observer.observe(parent)
  } else {
    window.addEventListener('resize', resize)
  }

  const stars = []
  for (let i = 0; i < STAR_COUNT; i++) stars.push(new Star(w, h, true))

  function tick() {
    ctx.clearRect(0, 0, w, h)
    for (let i = 0; i < stars.length; i++) {
      stars[i].update(w, h)
      stars[i].draw(ctx)
    }
    animId = requestAnimationFrame(tick)
  }
  tick()

  onBeforeUnmount(() => {
    if (observer) observer.disconnect()
    window.removeEventListener('resize', resize)
    if (animId) cancelAnimationFrame(animId)
  })
})
</script>

<template>
  <canvas ref="canvasRef" class="starry-canvas" aria-hidden="true" />
</template>

<style scoped>
.starry-canvas {
  position: absolute; inset: 0; z-index: 0; pointer-events: none;
}
</style>
