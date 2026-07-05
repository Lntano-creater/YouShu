<script setup>
import { useRouter, useRoute } from 'vue-router'
import { computed } from 'vue'
import StarryBg from '@/components/common/StarryBg.vue'

const router = useRouter()
const route = useRoute()

const menuItems = [
  { path: '/dashboard', title: '首页',   icon: 'DataAnalysis', desc: 'Dashboard' },
  { path: '/course',    title: '课程表', icon: 'Calendar',     desc: 'Courses' },
  { path: '/plan',      title: '计划看板', icon: 'List',       desc: 'Kanban' },
  { path: '/bill',      title: '记账',   icon: 'Money',        desc: 'Bills' },
  { path: '/settings',  title: '设置',   icon: 'Setting',      desc: 'Settings' },
]

const activePath = computed(() => route.path)
function navigate(p) { router.push(p) }
</script>

<template>
  <aside class="sidebar">
    <StarryBg />
    <div class="sidebar-glow" />

    <!-- brand -->
    <div class="brand">
      <div class="brand-mark"><span class="brand-emoji">🌸</span></div>
      <div>
        <h1 class="brand-name">有数</h1>
        <span class="brand-sub">YouShu</span>
      </div>
    </div>

    <div class="sidebar-divider" />

    <!-- nav -->
    <nav class="nav">
      <div
        v-for="item in menuItems" :key="item.path"
        class="nav-item" :class="{ active: activePath === item.path }"
        @click="navigate(item.path)"
      >
        <div class="nav-icon-box">
          <el-icon class="nav-icon"><component :is="item.icon" /></el-icon>
        </div>
        <div class="nav-text">
          <span class="nav-title">{{ item.title }}</span>
          <span class="nav-desc">{{ item.desc }}</span>
        </div>
        <span v-if="activePath === item.path" class="nav-indicator" />
      </div>
    </nav>

    <div class="sidebar-footer">
      <div class="footer-line" />
      <span class="footer-text">课有数 · 事有数 · 钱有数</span>
    </div>
  </aside>
</template>

<style scoped>
/* ============================================
   Dark sidebar — 翠澜 (Jade Wave) edition
   ============================================ */
.sidebar {
  width: 220px; height: 100vh;
  background: linear-gradient(180deg, #172026 0%, #1A242A 40%, #162025 100%);
  border-right: 1px solid rgba(255,255,255,0.05);
  display: flex; flex-direction: column;
  position: fixed; left: 0; top: 0; z-index: 100;
  overflow: hidden;
}

/* ambient glow — jade toned */
.sidebar-glow {
  position: absolute; top: -70px; right: -30px;
  width: 160px; height: 160px; border-radius: 50%;
  background: radial-gradient(circle, rgba(61,122,124,0.14) 0%, transparent 70%);
  pointer-events: none;
}

/* ---- brand ---- */
.brand {
  display: flex; align-items: center; gap: 12px;
  padding: 28px 20px 20px; position: relative; z-index: 1;
}
.brand-mark {
  width: 38px; height: 38px; border-radius: 10px;
  background: linear-gradient(135deg, rgba(61,122,124,0.3), rgba(200,155,110,0.2));
  border: 1px solid rgba(255,255,255,0.07);
  display: flex; align-items: center; justify-content: center;
}
.brand-emoji { font-size: 1.15rem; }
.brand-name {
  font-size: 1.2rem; font-weight: 700;
  color: #D8E0DD; margin: 0; letter-spacing: 0.06em;
}
.brand-sub {
  font-size: 0.68rem; color: rgba(170,190,185,0.45);
  text-transform: uppercase; letter-spacing: 0.12em;
}

/* ---- divider ---- */
.sidebar-divider {
  margin: 0 20px; height: 1px;
  background: linear-gradient(90deg, transparent, rgba(255,255,255,0.05) 20%, rgba(255,255,255,0.05) 80%, transparent);
}

/* ---- nav ---- */
.nav { flex: 1; padding: 14px 12px; display: flex; flex-direction: column; gap: 3px; position: relative; z-index: 1; }

.nav-item {
  position: relative; display: flex; align-items: center; gap: 12px;
  padding: 10px 16px; border-radius: 10px; cursor: pointer;
  transition: all 0.25s ease; overflow: hidden;
}
.nav-item::before {
  content: ''; position: absolute; inset: 0; border-radius: 10px;
  background: linear-gradient(135deg, rgba(255,255,255,0.03), transparent);
  opacity: 0; transition: opacity 0.25s;
}
.nav-item:hover::before { opacity: 1; }
.nav-item.active {
  background: linear-gradient(135deg, rgba(61,122,124,0.14), rgba(200,155,110,0.06));
  border: 1px solid rgba(61,122,124,0.15);
}

.nav-icon-box {
  width: 32px; height: 32px; border-radius: 8px;
  background: rgba(255,255,255,0.03);
  display: flex; align-items: center; justify-content: center;
  transition: all 0.25s; flex-shrink: 0;
}
.nav-item:hover .nav-icon-box { background: rgba(255,255,255,0.07); }
.nav-item.active .nav-icon-box {
  background: linear-gradient(135deg, rgba(61,122,124,0.22), rgba(200,155,110,0.14));
}

.nav-icon { font-size: 1.05rem; color: rgba(185,200,195,0.6); transition: all 0.25s; }
.nav-item:hover .nav-icon { color: rgba(210,225,220,0.85); }
.nav-item.active .nav-icon { color: #B8D8D4; }

.nav-text { flex: 1; display: flex; flex-direction: column; gap: 1px; }
.nav-title { font-size: 0.9rem; font-weight: 500; color: rgba(190,200,196,0.65); transition: color 0.25s; }
.nav-item:hover .nav-title { color: rgba(215,225,221,0.9); }
.nav-item.active .nav-title { color: #D0E0DC; font-weight: 580; }
.nav-desc { font-size: 0.66rem; color: rgba(160,175,170,0.3); text-transform: uppercase; letter-spacing: 0.08em; }

.nav-indicator {
  position: absolute; right: 4px; top: 50%; transform: translateY(-50%);
  width: 4px; height: 24px; border-radius: 2px;
  background: linear-gradient(180deg, var(--jade-mid), rgba(61,122,124,0.3));
  box-shadow: 0 0 12px rgba(61,122,124,0.35);
}

/* ---- footer ---- */
.sidebar-footer { padding: 18px 20px 22px; position: relative; z-index: 1; }
.footer-line {
  height: 1px;
  background: linear-gradient(90deg, transparent, rgba(255,255,255,0.03) 30%, rgba(255,255,255,0.03) 70%, transparent);
  margin-bottom: 14px;
}
.footer-text {
  font-size: 0.7rem; color: rgba(160,175,170,0.25);
  letter-spacing: 0.06em; display: block; text-align: center;
}
</style>
