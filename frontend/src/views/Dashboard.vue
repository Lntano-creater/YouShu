<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { getTodayCourses } from '@/api/course'
import { getPlans } from '@/api/plan'
import { getBillStats } from '@/api/bill'
import dayjs from 'dayjs'

const router = useRouter()

// ---- state ----
const todayCourses = ref([])
const allPlans = ref([])
const billStats = ref(null)
const loading = ref(true)

// ---- computed: urgent plans (non-DONE, sorted: importance > overdue > deadline) ----
const urgentPlans = computed(() => {
  return allPlans.value
    .filter(p => p.status !== 'DONE')
    .sort((a, b) => {
      const order = { URGENT: 0, IMPORTANT: 1, NORMAL: 2 }
      const impDiff = (order[a.importance] ?? 2) - (order[b.importance] ?? 2)
      if (impDiff !== 0) return impDiff
      // overdue first
      const aOver = dayjs(a.deadline).isBefore(dayjs()) && a.status !== 'DONE' ? 0 : 1
      const bOver = dayjs(b.deadline).isBefore(dayjs()) && b.status !== 'DONE' ? 0 : 1
      if (aOver !== bOver) return aOver - bOver
      // then closest deadline first
      return dayjs(a.deadline).diff(dayjs(b.deadline))
    })
    .slice(0, 6)
})

// ---- computed: today's expense ----
const todayExpense = computed(() => {
  if (!billStats.value?.dailyTrend) return 0
  const today = dayjs().format('YYYY-MM-DD')
  const entry = billStats.value.dailyTrend.find(d => d.date === today)
  return entry ? Number(entry.amount) : 0
})

const monthExpense = computed(() => {
  if (!billStats.value) return 0
  return Number(billStats.value.totalExpense) || 0
})

const monthBillCount = computed(() => {
  return billStats.value?.totalCount || 0
})

// ---- helpers ----
function formatPeriod(start, end) {
  if (!start || !end) return ''
  if (start === end) return `第${start}节`
  return `第${start}-${end}节`
}

function formatCountdown(deadline, status) {
  if (status === 'DONE') return ''
  const now = dayjs()
  const dl = dayjs(deadline)
  const days = dl.diff(now, 'day')
  if (days < 0) return '已超期'
  if (days === 0) return '今天截止'
  if (days === 1) return '明天截止'
  if (days <= 3) return `还剩 ${days} 天`
  return `${dl.format('MM/DD')} 截止`
}

function isOverdue(deadline, status) {
  if (status === 'DONE') return false
  return dayjs(deadline).isBefore(dayjs(), 'day')
}

const importanceConfig = {
  URGENT: { label: '特别重要', color: '#D9534F' },
  IMPORTANT: { label: '重要', color: '#F0AD4E' },
  NORMAL: { label: '普通', color: '#909399' },
}

function statusTagType(status) {
  return status === 'IN_PROGRESS' ? 'warning' : 'info'
}

function statusLabel(status) {
  return status === 'IN_PROGRESS' ? '进行中' : '待开始'
}

function navigateTo(path) {
  router.push(path)
}

// ---- data loading ----
async function loadData() {
  loading.value = true
  try {
    const [coursesRes, plansRes, statsRes] = await Promise.all([
      getTodayCourses(),
      getPlans(),
      getBillStats({ type: 'month', date: dayjs().format('YYYY-MM') }),
    ])
    todayCourses.value = coursesRes.data || []
    allPlans.value = plansRes.data || []
    billStats.value = statsRes.data || null
  } catch (e) {
    // individual API errors already handled by http interceptor
    console.error('Dashboard load error:', e)
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  loadData()
})
</script>

<template>
  <div class="dashboard-page">
    <h2 class="page-title">📊 首页概览</h2>
    <p class="page-subtitle">{{ dayjs().format('YYYY年M月D日 dddd') }}</p>

    <div class="card-grid">
      <!-- ====== 今日课程卡片 ====== -->
      <el-card shadow="hover" class="dash-card" v-loading="loading">
        <template #header>
          <div class="card-header">
            <span class="card-title">📅 今日课程</span>
            <el-button text type="primary" size="small" @click="navigateTo('/course')">
              课程表 →
            </el-button>
          </div>
        </template>

        <!-- empty -->
        <div v-if="!loading && todayCourses.length === 0" class="empty-state">
          <div class="empty-icon">🎉</div>
          <p class="empty-text">今天没有课程安排</p>
          <el-button type="primary" size="small" @click="navigateTo('/course')">
            去添加课程
          </el-button>
        </div>

        <!-- course list -->
        <div v-else-if="!loading" class="course-list">
          <div
            v-for="course in todayCourses"
            :key="course.id"
            class="course-item"
            :style="{ borderLeftColor: course.color || '#4A90D9' }"
          >
            <div class="course-time">
              <span class="period-badge">{{ formatPeriod(course.periodStart, course.periodEnd) }}</span>
            </div>
            <div class="course-info">
              <div class="course-name">{{ course.name }}</div>
              <div class="course-meta">
                <span v-if="course.teacher">{{ course.teacher }}</span>
                <span v-if="course.teacher && course.location"> · </span>
                <span v-if="course.location">{{ course.location }}</span>
              </div>
            </div>
          </div>
        </div>
      </el-card>

      <!-- ====== 紧急计划卡片 ====== -->
      <el-card shadow="hover" class="dash-card" v-loading="loading">
        <template #header>
          <div class="card-header">
            <span class="card-title">📋 紧急计划</span>
            <el-button text type="primary" size="small" @click="navigateTo('/plan')">
              看板 →
            </el-button>
          </div>
        </template>

        <!-- empty -->
        <div v-if="!loading && urgentPlans.length === 0" class="empty-state">
          <div class="empty-icon">📝</div>
          <p class="empty-text">暂无待办计划</p>
          <el-button type="primary" size="small" @click="navigateTo('/plan')">
            创建新计划
          </el-button>
        </div>

        <!-- plan list -->
        <div v-else-if="!loading" class="plan-list">
          <div
            v-for="plan in urgentPlans"
            :key="plan.id"
            class="plan-item"
            :class="{ 'is-overdue': isOverdue(plan.deadline, plan.status) }"
          >
            <div class="plan-left">
              <span
                class="importance-dot"
                :style="{ background: importanceConfig[plan.importance]?.color || '#909399' }"
              ></span>
            </div>
            <div class="plan-body">
              <div class="plan-title">{{ plan.title }}</div>
              <div class="plan-meta">
                <el-tag
                  :type="statusTagType(plan.status)"
                  size="small"
                  effect="plain"
                >
                  {{ statusLabel(plan.status) }}
                </el-tag>
                <span
                  class="plan-countdown"
                  :class="{ 'text-danger': isOverdue(plan.deadline, plan.status) }"
                >
                  {{ formatCountdown(plan.deadline, plan.status) }}
                </span>
              </div>
            </div>
            <!-- subtask progress -->
            <div
              v-if="plan.subtasks && plan.subtasks.length > 0"
              class="plan-progress"
            >
              {{ plan.subtasks.filter(s => s.isCompleted).length }}/{{ plan.subtasks.length }}
            </div>
          </div>
        </div>
      </el-card>

      <!-- ====== 今日消费卡片 ====== -->
      <el-card shadow="hover" class="dash-card" v-loading="loading">
        <template #header>
          <div class="card-header">
            <span class="card-title">💰 今日消费</span>
            <el-button text type="primary" size="small" @click="navigateTo('/bill')">
              记账 →
            </el-button>
          </div>
        </template>

        <!-- data -->
        <div v-if="!loading" class="spend-display">
          <div class="spend-today">
            <span class="spend-currency">¥</span>
            <span class="spend-amount">{{ todayExpense.toFixed(2) }}</span>
          </div>
          <div class="spend-meta">
            <span v-if="todayExpense === 0" class="text-gray-400">今天还没有消费记录</span>
            <span v-else>
              本月累计 <strong>¥{{ monthExpense.toFixed(2) }}</strong>
              <template v-if="monthBillCount > 0">，共 {{ monthBillCount }} 笔</template>
            </span>
          </div>
          <el-button
            v-if="todayExpense === 0"
            type="primary"
            size="small"
            style="margin-top: 12px"
            @click="navigateTo('/bill')"
          >
            去记一笔
          </el-button>
        </div>
      </el-card>
    </div>
  </div>
</template>

<style scoped>
.dashboard-page {
  max-width: 1200px;
}

.page-title {
  font-size: 1.5rem;
  font-weight: 600;
  color: var(--text-primary, #303133);
  margin: 0 0 4px;
}

.page-subtitle {
  font-size: 0.9rem;
  color: var(--text-secondary, #909399);
  margin: 0 0 24px;
}

/* ---- 3-column grid ---- */
.card-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 20px;
}

@media (max-width: 1024px) {
  .card-grid {
    grid-template-columns: 1fr;
  }
}

/* ---- shared card styles ---- */
.dash-card {
  min-height: 260px;
  border-radius: 12px;
  transition: box-shadow 0.2s;
}

.dash-card :deep(.el-card__header) {
  padding: 16px 20px 12px;
  border-bottom: 1px solid #f0f0f0;
}

.dash-card :deep(.el-card__body) {
  padding: 12px 20px 20px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.card-title {
  font-size: 1rem;
  font-weight: 600;
}

/* ---- empty state ---- */
.empty-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 28px 0 16px;
  text-align: center;
}

.empty-icon {
  font-size: 2.5rem;
  margin-bottom: 12px;
}

.empty-text {
  color: #909399;
  font-size: 0.9rem;
  margin: 0 0 14px;
}

/* ---- course list ---- */
.course-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.course-item {
  display: flex;
  align-items: flex-start;
  gap: 12px;
  padding: 10px 12px;
  border-left: 3px solid #4A90D9;
  border-radius: 0 6px 6px 0;
  background: #fafbfc;
  transition: background 0.15s;
}

.course-item:hover {
  background: #f0f5ff;
}

.period-badge {
  display: inline-block;
  font-size: 0.75rem;
  color: #fff;
  background: #4A90D9;
  padding: 2px 8px;
  border-radius: 4px;
  white-space: nowrap;
  min-width: 56px;
  text-align: center;
}

.course-info {
  flex: 1;
  min-width: 0;
}

.course-name {
  font-size: 0.9rem;
  font-weight: 500;
  color: #303133;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.course-meta {
  font-size: 0.78rem;
  color: #909399;
  margin-top: 2px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

/* ---- plan list ---- */
.plan-list {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.plan-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 8px 10px;
  border-radius: 8px;
  background: #fafbfc;
  transition: background 0.15s;
}

.plan-item:hover {
  background: #f0f5ff;
}

.plan-item.is-overdue {
  background: #fef2f2;
}

.plan-left {
  flex-shrink: 0;
}

.importance-dot {
  display: block;
  width: 10px;
  height: 10px;
  border-radius: 50%;
}

.plan-body {
  flex: 1;
  min-width: 0;
}

.plan-title {
  font-size: 0.88rem;
  font-weight: 500;
  color: #303133;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.plan-meta {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-top: 4px;
}

.plan-countdown {
  font-size: 0.75rem;
  color: #909399;
}

.plan-countdown.text-danger {
  color: #D9534F;
  font-weight: 500;
}

.plan-progress {
  flex-shrink: 0;
  font-size: 0.75rem;
  color: #67C23A;
  font-weight: 500;
  background: #f0f9eb;
  padding: 2px 8px;
  border-radius: 10px;
}

/* ---- spend display ---- */
.spend-display {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 16px 0 8px;
}

.spend-today {
  display: flex;
  align-items: baseline;
  margin-bottom: 8px;
}

.spend-currency {
  font-size: 1.2rem;
  font-weight: 500;
  color: #303133;
  margin-right: 2px;
}

.spend-amount {
  font-size: 2.4rem;
  font-weight: 700;
  color: #4A90D9;
  line-height: 1;
}

.spend-meta {
  font-size: 0.82rem;
  color: #909399;
}

.spend-meta strong {
  color: #303133;
}
</style>
