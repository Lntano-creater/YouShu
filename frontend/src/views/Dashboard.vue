<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { getTodayCourses } from '@/api/course'
import { getPlans } from '@/api/plan'
import { getBillStats } from '@/api/bill'
import dayjs from 'dayjs'

const router = useRouter()

const todayCourses = ref([])
const allPlans = ref([])
const billStats = ref(null)
const loading = ref(true)
const showContent = ref(false) // triggers entry animations after load

// ---- urgent plans ----
const urgentPlans = computed(() => allPlans.value
  .filter(p => p.status !== 'DONE')
  .sort((a, b) => {
    const o = { URGENT: 0, IMPORTANT: 1, NORMAL: 2 }
    const d = (o[a.importance] ?? 2) - (o[b.importance] ?? 2)
    if (d) return d
    const ao = dayjs(a.deadline).isBefore(dayjs()) ? 0 : 1
    const bo = dayjs(b.deadline).isBefore(dayjs()) ? 0 : 1
    if (ao !== bo) return ao - bo
    return dayjs(a.deadline).diff(dayjs(b.deadline))
  })
  .slice(0, 6))

// ---- expense ----
const todayExpense = computed(() => {
  if (!billStats.value?.dailyTrend) return 0
  const e = billStats.value.dailyTrend.find(d => d.date === dayjs().format('YYYY-MM-DD'))
  return e ? Number(e.amount) : 0
})
const monthExpense = computed(() => Number(billStats.value?.totalExpense) || 0)
const monthBillCount = computed(() => billStats.value?.totalCount || 0)

// ---- helpers ----
function fmtPeriod(s, e) { if (!s || !e) return ''; return s === e ? `第${s}节` : `第${s}-${e}节` }
function fmtDeadline(dl, st) {
  if (st === 'DONE') return ''
  const d = dayjs(dl).diff(dayjs(), 'day')
  if (d < 0) return '已超期'
  if (d === 0) return '今天截止'
  if (d === 1) return '明天截止'
  if (d <= 3) return `还剩 ${d} 天`
  return dayjs(dl).format('MM/DD 截止')
}
function isOverdue(dl, st) { return st !== 'DONE' && dayjs(dl).isBefore(dayjs(), 'day') }
const impMap = { URGENT: { color: '#C0392B' }, IMPORTANT: { color: '#C89B6E' }, NORMAL: { color: '#7A9BAA' } }
function statusLabel(s) { return s === 'IN_PROGRESS' ? '进行中' : '待开始' }
function go(p) { router.push(p) }

async function load() {
  loading.value = true
  try {
    const [cr, pr, sr] = await Promise.all([
      getTodayCourses(), getPlans(),
      getBillStats({ type: 'month', date: dayjs().format('YYYY-MM') }),
    ])
    todayCourses.value = cr.data || []
    allPlans.value = pr.data || []
    billStats.value = sr.data || null
  } catch {} finally {
    loading.value = false
    // tiny delay to let v-loading clear before entry animation
    setTimeout(() => { showContent.value = true }, 50)
  }
}
onMounted(load)
</script>

<template>
  <div class="dash">
    <!-- greeting -->
    <div class="greeting">
      <h2 class="greeting-title">
        <span class="greeting-wave">🌸</span> 午安，又是元气满满的一天
      </h2>
      <p class="greeting-date">{{ dayjs().format('YYYY 年 M 月 D 日  dddd') }}</p>
    </div>

    <!-- three cards — each with distinct color identity -->
    <div class="card-grid" v-if="showContent || loading">

      <!-- ====== 今日课程 — Jade Teal ====== -->
      <div class="dash-card card-course card-enter-1" v-loading="loading">
        <div class="card-accent-strip strip-course" />
        <div class="card-head">
          <div class="card-head-left">
            <span class="card-dot dot-course" />
            <span class="card-title">今日课程</span>
          </div>
          <button class="card-link link-course" @click="go('/course')">课程表 →</button>
        </div>

        <div v-if="!loading && todayCourses.length === 0" class="card-empty">
          <span class="empty-icon">🎉</span>
          <p>今天没有课程安排</p>
          <button class="empty-btn btn-course" @click="go('/course')">去添加课程</button>
        </div>

        <div v-else-if="!loading" class="course-list">
          <div v-for="c in todayCourses" :key="c.id" class="course-row" :style="{ '--c': c.color || '#5B9C98' }">
            <span class="course-period" :style="{ background: c.color || '#5B9C98' }">{{ fmtPeriod(c.periodStart, c.periodEnd) }}</span>
            <div class="course-body">
              <span class="course-name">{{ c.name }}</span>
              <span class="course-detail" v-if="c.teacher || c.location">{{ [c.teacher, c.location].filter(Boolean).join(' · ') }}</span>
            </div>
          </div>
        </div>
      </div>

      <!-- ====== 紧急计划 — Copper Amber ====== -->
      <div class="dash-card card-plan card-enter-2" v-loading="loading">
        <div class="card-accent-strip strip-plan" />
        <div class="card-head">
          <div class="card-head-left">
            <span class="card-dot dot-plan" />
            <span class="card-title">紧急计划</span>
          </div>
          <button class="card-link link-plan" @click="go('/plan')">看板 →</button>
        </div>

        <div v-if="!loading && urgentPlans.length === 0" class="card-empty">
          <span class="empty-icon">📝</span>
          <p>暂无待办计划</p>
          <button class="empty-btn btn-plan" @click="go('/plan')">创建新计划</button>
        </div>

        <div v-else-if="!loading" class="plan-list">
          <div v-for="p in urgentPlans" :key="p.id" class="plan-row" :class="{ overdue: isOverdue(p.deadline, p.status) }">
            <span class="plan-dot" :style="{ background: impMap[p.importance]?.color }" />
            <div class="plan-body">
              <span class="plan-title">{{ p.title }}</span>
              <span class="plan-deadline" :class="{ red: isOverdue(p.deadline, p.status) }">{{ fmtDeadline(p.deadline, p.status) }}</span>
            </div>
            <span v-if="p.subtasks?.length" class="plan-prog">{{ p.subtasks.filter(s => s.isCompleted).length }}/{{ p.subtasks.length }}</span>
          </div>
        </div>
      </div>

      <!-- ====== 今日消费 — Sapphire Blue ====== -->
      <div class="dash-card card-bill card-enter-3" v-loading="loading">
        <div class="card-accent-strip strip-bill" />
        <div class="card-head">
          <div class="card-head-left">
            <span class="card-dot dot-bill" />
            <span class="card-title">今日消费</span>
          </div>
          <button class="card-link link-bill" @click="go('/bill')">记账 →</button>
        </div>

        <div v-if="!loading" class="spend-block">
          <div class="spend-amount-row">
            <span class="spend-symbol">¥</span>
            <span class="spend-num" :class="{ zero: todayExpense === 0 }">{{ todayExpense.toFixed(2) }}</span>
          </div>
          <p class="spend-sub" v-if="todayExpense === 0">今天还没有消费记录</p>
          <p class="spend-sub" v-else>
            本月累计 <b>¥{{ monthExpense.toFixed(2) }}</b
            ><template v-if="monthBillCount"> · {{ monthBillCount }} 笔</template>
          </p>
          <button v-if="todayExpense === 0" class="empty-btn btn-bill" @click="go('/bill')">去记一笔</button>
        </div>
      </div>

    </div>
  </div>
</template>

<style scoped>
.dash { max-width: 1160px; }

/* ---- greeting ---- */
.greeting { margin-bottom: 26px; }
.greeting-title { font-size: 1.5rem; font-weight: 700; color: var(--text-primary); margin: 0; }
.greeting-wave { display: inline-block; animation: wave 1.5s ease-in-out infinite; }
@keyframes wave {
  0%,100% { transform: rotate(0deg); }
  25% { transform: rotate(12deg); }
  75% { transform: rotate(-6deg); }
}
.greeting-date { margin: 4px 0 0; font-size: 0.9rem; color: var(--text-secondary); }

/* ---- grid ---- */
.card-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 22px;
}
@media (max-width: 1100px) { .card-grid { grid-template-columns: 1fr; } }

/* ============================================
   shared card — tinted glass per module
   ============================================ */
.dash-card {
  position: relative;
  border-radius: var(--radius-md);
  border: 1px solid var(--border-subtle);
  box-shadow: var(--shadow-md);
  padding: 0;
  min-height: 270px;
  overflow: hidden;
  transition: all 0.4s cubic-bezier(0.25, 0.46, 0.45, 0.94);
}

/* card accent strip (top gradient bar) */
.card-accent-strip {
  position: absolute; top: 0; left: 0; right: 0;
  height: 3px; border-radius: var(--radius-md) var(--radius-md) 0 0;
  opacity: 0; transition: opacity 0.4s;
}
.dash-card:hover .card-accent-strip { opacity: 1; }

/* ---- per-module card backgrounds ---- */
.card-course {
  background: linear-gradient(170deg, rgba(240,249,247,0.88) 0%, rgba(255,255,255,0.72) 100%);
  backdrop-filter: blur(12px); -webkit-backdrop-filter: blur(12px);
}
.card-plan {
  background: linear-gradient(170deg, rgba(252,247,241,0.88) 0%, rgba(255,255,255,0.72) 100%);
  backdrop-filter: blur(12px); -webkit-backdrop-filter: blur(12px);
}
.card-bill {
  background: linear-gradient(170deg, rgba(241,246,252,0.88) 0%, rgba(255,255,255,0.72) 100%);
  backdrop-filter: blur(12px); -webkit-backdrop-filter: blur(12px);
}

/* per-module accent strips */
.strip-course { background: linear-gradient(90deg, var(--jade-deep), var(--jade-light)); }
.strip-plan   { background: linear-gradient(90deg, var(--copper), var(--copper-light)); }
.strip-bill   { background: linear-gradient(90deg, var(--sapphire), var(--sapphire-light)); }

/* per-module hover glows */
.dash-card:hover { transform: translateY(-3px); }
.card-course:hover { box-shadow: var(--shadow-glow-course); }
.card-plan:hover   { box-shadow: var(--shadow-glow-plan); }
.card-bill:hover   { box-shadow: var(--shadow-glow-bill); }

/* ---- card inner padding ---- */
.card-head, .card-empty, .course-list, .plan-list, .spend-block {
  padding: 22px 24px 20px;
}
.course-list, .plan-list { padding-top: 0; }

/* ---- card head ---- */
.card-head {
  display: flex; justify-content: space-between; align-items: center;
  padding-bottom: 14px; margin-bottom: 6px;
  border-bottom: 1px solid var(--border-subtle);
}
.card-head-left { display: flex; align-items: center; gap: 10px; }
.card-dot { width: 9px; height: 9px; border-radius: 50%; }
.dot-course { background: var(--jade-mid); box-shadow: 0 0 8px rgba(61,122,124,0.3); }
.dot-plan   { background: var(--copper); box-shadow: 0 0 8px rgba(200,155,110,0.3); }
.dot-bill   { background: var(--sapphire); box-shadow: 0 0 8px rgba(91,130,175,0.3); }

.card-title { font-size: 0.98rem; font-weight: 650; color: var(--text-primary); }

.card-link {
  background: none; border: none; font-size: 0.8rem; cursor: pointer;
  padding: 3px 10px; border-radius: 6px; transition: all 0.2s;
}
.link-course { color: var(--jade-deep); }
.link-plan   { color: var(--copper); }
.link-bill   { color: var(--sapphire); }
.link-course:hover { background: rgba(61,122,124,0.07); }
.link-plan:hover   { background: rgba(200,155,110,0.07); }
.link-bill:hover   { background: rgba(91,130,175,0.07); }

/* ---- empty ---- */
.card-empty {
  display: flex; flex-direction: column; align-items: center;
  padding-top: 28px; text-align: center; color: var(--text-secondary); font-size: 0.9rem;
}
.empty-icon { font-size: 2.2rem; margin-bottom: 10px; }
.empty-btn {
  margin-top: 14px; color: #fff; border: none; padding: 8px 22px;
  border-radius: 20px; font-size: 0.85rem; cursor: pointer; transition: all 0.25s;
}
.btn-course { background: linear-gradient(135deg, var(--jade-deep), var(--jade-mid)); }
.btn-plan   { background: linear-gradient(135deg, var(--copper), #D4A87A); }
.btn-bill   { background: linear-gradient(135deg, var(--sapphire), var(--sapphire-light)); }
.empty-btn:hover { opacity: 0.88; transform: scale(1.04); }

/* ---- course list ---- */
.course-list { display: flex; flex-direction: column; gap: 8px; }
.course-row {
  display: flex; align-items: center; gap: 12px;
  padding: 10px 14px; border-radius: 10px;
  background: rgba(61,122,124,0.04); border-left: 3px solid var(--c);
  transition: all 0.2s;
}
.course-row:hover { background: rgba(61,122,124,0.1); }
.course-period {
  font-size: 0.74rem; font-weight: 550; color: #fff;
  padding: 3px 10px; border-radius: 6px; white-space: nowrap; flex-shrink: 0;
}
.course-body { min-width: 0; }
.course-name { font-size: 0.9rem; font-weight: 550; color: var(--text-primary); display: block; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.course-detail { font-size: 0.76rem; color: var(--text-secondary); display: block; margin-top: 2px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }

/* ---- plan list ---- */
.plan-list { display: flex; flex-direction: column; gap: 6px; }
.plan-row {
  display: flex; align-items: center; gap: 10px;
  padding: 10px 12px; border-radius: 10px;
  background: rgba(200,155,110,0.04); transition: all 0.2s;
}
.plan-row:hover { background: rgba(200,155,110,0.1); }
.plan-row.overdue { background: rgba(192,57,43,0.05); }
.plan-dot { width: 9px; height: 9px; border-radius: 50%; flex-shrink: 0; }
.plan-body { flex: 1; min-width: 0; display: flex; flex-direction: column; gap: 2px; }
.plan-title { font-size: 0.88rem; font-weight: 520; color: var(--text-primary); overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.plan-deadline { font-size: 0.74rem; color: var(--text-muted); }
.plan-deadline.red { color: var(--sakura); font-weight: 520; }
.plan-prog { font-size: 0.74rem; font-weight: 550; color: #6DAE6D; background: rgba(109,174,109,0.1); padding: 2px 9px; border-radius: 10px; flex-shrink: 0; }

/* ---- spend ---- */
.spend-block { display: flex; flex-direction: column; align-items: center; padding-top: 28px; }
.spend-amount-row { display: flex; align-items: baseline; margin-bottom: 8px; }
.spend-symbol { font-size: 1.15rem; color: var(--text-secondary); margin-right: 3px; }
.spend-num {
  font-size: 2.8rem; font-weight: 800;
  background: linear-gradient(135deg, var(--sapphire), var(--jade-mid));
  -webkit-background-clip: text; -webkit-text-fill-color: transparent;
  background-clip: text; line-height: 1;
}
.spend-num.zero { background: none; -webkit-text-fill-color: var(--text-muted); }
.spend-sub { font-size: 0.83rem; color: var(--text-secondary); margin: 0; }
.spend-sub b { color: var(--text-primary); }
</style>
