<script setup>
import { ref, onMounted, onBeforeUnmount } from 'vue'

const canvasRef = ref(null)
let animId = null

const STAR_COUNT = 120
const STAR_COLORS = [
  'rgba(200,220,240,0.9)',
  'rgba(180,210,235,0.85)',
  'rgba(220,235,250,0.95)',
  'rgba(190,215,240,0.8)',
  'rgba(210,225,245,0.88)',
  'rgba(240,245,255,0.92)',
]

class Star {
  constructor(w, h, init = false) {
    this.reset(w, h, init)
  }

  reset(w, h, init = false) {
    this.x = Math.random() * w
    this.y = init ? Math.random() * h : -10 - Math.random() * 60
    this.size = 0.8 + Math.random() * 2.4
    this.baseAlpha = 0.3 + Math.random() * 0.55
    this.alpha = this.baseAlpha
    this.twinkleSpeed = 0.005 + Math.random() * 0.03
    this.twinklePhase = Math.random() * Math.PI * 2
    this.vy = 0.15 + Math.random() * 0.45
    this.vx = (Math.random() - 0.5) * 0.25
    this.color = STAR_COLORS[Math.floor(Math.random() * STAR_COLORS.length)]
    this.glowSize = this.size * (2 + Math.random() * 3)
  }

  update(w, h) {
    this.twinklePhase += this.twinkleSpeed
    this.alpha = this.baseAlpha + Math.sin(this.twinklePhase) * 0.25

    this.y += this.vy
    this.x += this.vx

    if (this.y > h + 20) {
      this.y = -20
      this.x = Math.random() * w
    }
    if (this.x > w + 20) this.x = -20
    if (this.x < -20) this.x = w + 20
  }

  draw(ctx) {
    ctx.save()
    ctx.globalAlpha = Math.max(0, Math.min(1, this.alpha))

    // glow
    const glow = ctx.createRadialGradient(this.x, this.y, 0, this.x, this.y, this.glowSize)
    glow.addColorStop(0, this.color)
    glow.addColorStop(1, 'transparent')
    ctx.fillStyle = glow
    ctx.beginPath()
    ctx.arc(this.x, this.y, this.glowSize, 0, Math.PI * 2)
    ctx.fill()

    // core dot
    ctx.fillStyle = this.color
    ctx.beginPath()
    ctx.arc(this.x, this.y, this.size * 0.5, 0, Math.PI * 2)
    ctx.fill()

    // cross sparkle for larger stars
    if (this.size > 1.8 && this.alpha > 0.65) {
      ctx.strokeStyle = this.color
      ctx.lineWidth = 0.4
      ctx.beginPath()
      ctx.moveTo(this.x - this.size * 2, this.y)
      ctx.lineTo(this.x + this.size * 2, this.y)
      ctx.moveTo(this.x, this.y - this.size * 2)
      ctx.lineTo(this.x, this.y + this.size * 2)
      ctx.stroke()
    }

    ctx.restore()
  }
}

onMounted(() => {
  const canvas = canvasRef.value
  if (!canvas) return
  const ctx = canvas.getContext('2d')

  let w, h
  function resize() {
    w = canvas.width = window.innerWidth
    h = canvas.height = window.innerHeight
  }
  resize()
  window.addEventListener('resize', resize)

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
  position: fixed; inset: 0; z-index: 0; pointer-events: none;
}
</style>
