<script setup>
import { ref, onMounted, onBeforeUnmount } from 'vue'

const canvasRef = ref(null)
let animId = null

// ---- config ----
const PETAL_COUNT = 55
const MOUSE_RADIUS = 180      // cursor attraction radius
const MOUSE_FORCE = 0.06      // cursor pull strength
const PEER_RADIUS = 70        // petal-petal interaction radius
const PEER_FORCE = 0.012      // petal-petal pull strength

const PETAL_COLORS = [
  'rgba(244, 194, 194, 0.72)',
  'rgba(250, 218, 221, 0.68)',
  'rgba(255, 228, 225, 0.64)',
  'rgba(240, 196, 200, 0.58)',
  'rgba(248, 210, 215, 0.72)',
  'rgba(252, 200, 205, 0.66)',
]

const SPARK_COLORS = [
  '#F4C2C2', '#FADADD', '#FFE4E1', '#FFB7C5',
  '#FFC0CB', '#FFD1DC', '#F8C8D8', '#FDE2E4',
]

// ============ PETAL ============
class Petal {
  constructor(w, h, init = false) {
    this.reset(w, h, init)
  }

  reset(w, h, init = false) {
    this.x = Math.random() * w
    this.y = init ? Math.random() * h : -60 - Math.random() * 200
    this.size = 10 + Math.random() * 20
    this.vx = (Math.random() - 0.5) * 0.6
    this.vy = 0.25 + Math.random() * 0.8
    this.rotation = Math.random() * Math.PI * 2
    this.rotSpeed = (Math.random() - 0.5) * 0.025
    this.opacity = 0.38 + Math.random() * 0.38
    this.color = PETAL_COLORS[Math.floor(Math.random() * PETAL_COLORS.length)]
    this.wobble = Math.random() * Math.PI * 2
    this.wobbleSpeed = 0.004 + Math.random() * 0.014
    this.drag = 0.985 + Math.random() * 0.01 // velocity damping
  }

  update(w, h, mx, my, mouseActive, petals, index) {
    // --- natural forces ---
    this.wobble += this.wobbleSpeed
    this.vx += Math.sin(this.wobble) * 0.015   // gentle sway
    this.vy += 0.004                           // micro gravity

    // --- mouse attraction ---
    if (mouseActive) {
      const dx = mx - this.x
      const dy = my - this.y
      const dist = Math.sqrt(dx * dx + dy * dy)
      if (dist < MOUSE_RADIUS && dist > 1) {
        const t = 1 - dist / MOUSE_RADIUS        // 0→1, stronger when closer
        const force = t * t * MOUSE_FORCE         // quadratic falloff
        this.vx += (dx / dist) * force
        this.vy += (dy / dist) * force
        this.rotSpeed += (Math.random() - 0.5) * 0.02 * t // spin up near cursor
      }
    }

    // --- petal-petal attraction (check only nearby petals) ---
    for (let i = index + 1; i < petals.length; i++) {
      const o = petals[i]
      const px = o.x - this.x
      const py = o.y - this.y
      const dist = Math.sqrt(px * px + py * py)
      if (dist < PEER_RADIUS && dist > 5) {
        const t = 1 - dist / PEER_RADIUS
        const f = t * t * PEER_FORCE
        const fx = (px / dist) * f
        const fy = (py / dist) * f
        this.vx += fx
        this.vy += fy
        o.vx -= fx
        o.vy -= fy
      }
    }

    // --- apply velocity ---
    this.vx *= this.drag
    this.vy *= this.drag
    this.x += this.vx
    this.y += this.vy
    this.rotation += this.rotSpeed
    this.rotSpeed *= 0.995 // slow down rotation over time

    // --- bounds: recycle to top ---
    if (this.y > h + 80) {
      this.y = -60 - Math.random() * 40
      this.x = Math.random() * w
      this.vy = 0.2 + Math.random() * 0.5
      this.vx = (Math.random() - 0.5) * 0.4
    }
    if (this.x > w + 80) this.x = -80
    if (this.x < -80) this.x = w + 80
  }

  draw(ctx) {
    ctx.save()
    ctx.translate(this.x, this.y)
    ctx.rotate(this.rotation)
    ctx.globalAlpha = this.opacity

    const s = this.size
    ctx.beginPath()
    ctx.moveTo(0, -s * 0.5)
    ctx.quadraticCurveTo(s * 0.38, -s * 0.12, 0, s * 0.55)
    ctx.quadraticCurveTo(-s * 0.38, -s * 0.12, 0, -s * 0.5)
    ctx.closePath()

    const grad = ctx.createLinearGradient(0, -s * 0.5, 0, s * 0.55)
    grad.addColorStop(0, this.color)
    grad.addColorStop(1, this.color.replace('0.7', '0.3').replace('0.6', '0.25').replace('0.5', '0.2'))
    ctx.fillStyle = grad
    ctx.fill()

    // vein
    ctx.beginPath()
    ctx.moveTo(0, -s * 0.42)
    ctx.lineTo(0, s * 0.42)
    ctx.strokeStyle = 'rgba(180, 120, 130, 0.22)'
    ctx.lineWidth = 0.5
    ctx.stroke()

    ctx.restore()
  }
}

// ============ SPARK (click bloom) ============
class Spark {
  constructor(x, y) {
    const angle = Math.random() * Math.PI * 2
    const speed = 1.2 + Math.random() * 4.5
    this.x = x
    this.y = y
    this.vx = Math.cos(angle) * speed
    this.vy = Math.sin(angle) * speed - Math.random() * 2  // bias upward
    this.life = 1.0
    this.decay = 0.012 + Math.random() * 0.028
    this.size = 2 + Math.random() * 6
    this.rotation = Math.random() * Math.PI * 2
    this.rotSpeed = (Math.random() - 0.5) * 0.15
    this.color = SPARK_COLORS[Math.floor(Math.random() * SPARK_COLORS.length)]
  }

  update() {
    this.x += this.vx
    this.y += this.vy
    this.vy += 0.06       // gravity on sparks
    this.vx *= 0.995
    this.vy *= 0.995
    this.rotation += this.rotSpeed
    this.life -= this.decay
  }

  get alive() { return this.life > 0 }

  draw(ctx) {
    ctx.save()
    ctx.translate(this.x, this.y)
    ctx.rotate(this.rotation)
    ctx.globalAlpha = this.life * 0.85

    const s = this.size
    // small petal shape
    ctx.beginPath()
    ctx.moveTo(0, -s * 0.7)
    ctx.quadraticCurveTo(s * 0.3, -s * 0.1, 0, s * 0.6)
    ctx.quadraticCurveTo(-s * 0.3, -s * 0.1, 0, -s * 0.7)
    ctx.closePath()
    ctx.fillStyle = this.color
    ctx.fill()

    // glow
    ctx.beginPath()
    ctx.arc(0, 0, s * 0.5, 0, Math.PI * 2)
    ctx.fillStyle = this.color.replace(')', ', 0.3)').replace('rgb', 'rgba')
    if (this.color.startsWith('#')) {
      ctx.fillStyle = this.color + '44'
    }
    ctx.fill()

    ctx.restore()
  }
}

// ============ CANVAS LOOP ============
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

  // state
  const petals = []
  for (let i = 0; i < PETAL_COUNT; i++) petals.push(new Petal(w, h, true))

  const sparks = []
  let mouseX = -1000
  let mouseY = -1000
  let mouseActive = false

  // ---- mouse tracking ----
  function onMove(e) {
    mouseX = e.clientX
    mouseY = e.clientY
    mouseActive = true
  }
  function onLeave() {
    mouseActive = false
  }
  function onClick(e) {
    // spawn bloom at click position
    const count = 18 + Math.floor(Math.random() * 12)
    for (let i = 0; i < count; i++) {
      sparks.push(new Spark(e.clientX, e.clientY))
    }
  }

  window.addEventListener('mousemove', onMove, { passive: true })
  window.addEventListener('mouseleave', onLeave)
  window.addEventListener('click', onClick)

  // ---- tick ----
  function tick() {
    ctx.clearRect(0, 0, w, h)

    // update + draw petals
    for (let i = 0; i < petals.length; i++) {
      petals[i].update(w, h, mouseX, mouseY, mouseActive, petals, i)
      petals[i].draw(ctx)
    }

    // update + draw sparks
    for (let i = sparks.length - 1; i >= 0; i--) {
      sparks[i].update()
      if (!sparks[i].alive) {
        sparks.splice(i, 1)
      } else {
        sparks[i].draw(ctx)
      }
    }

    animId = requestAnimationFrame(tick)
  }
  tick()

  // ---- cleanup ----
  onBeforeUnmount(() => {
    window.removeEventListener('resize', resize)
    window.removeEventListener('mousemove', onMove)
    window.removeEventListener('mouseleave', onLeave)
    window.removeEventListener('click', onClick)
    if (animId) cancelAnimationFrame(animId)
  })
})
</script>

<template>
  <canvas ref="canvasRef" class="sakura-canvas" aria-hidden="true" />
</template>
