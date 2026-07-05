<script setup>
import { useBillStore } from '@/stores/bill'
import { useBillStats } from '@/composables/useBillStats'
import VChart from 'vue-echarts'
import { use } from 'echarts/core'
import { PieChart, LineChart } from 'echarts/charts'
import { TooltipComponent, GridComponent } from 'echarts/components'
import { CanvasRenderer } from 'echarts/renderers'

use([PieChart, LineChart, TooltipComponent, GridComponent, CanvasRenderer])

const store = useBillStore()
const { pieOption, trendOption } = useBillStats()
</script>

<template>
  <div class="stats-panel grid grid-cols-1 md:grid-cols-3 gap-4 mb-6">
    <!-- 总支出 -->
    <div class="stat-card stat-card-total">
      <div class="text-center py-2">
        <p class="stat-label">
          {{ store.currentView === 'month' ? '本月总支出' : '本周总支出' }}
        </p>
        <p class="expense-amount">
          ¥{{ store.stats?.totalExpense?.toFixed(2) || '0.00' }}
        </p>
        <p class="stat-sub">
          {{ store.stats?.totalCount || 0 }} 笔 · 日均 ¥{{ store.stats?.avgDaily?.toFixed(2) || '0.00' }}
        </p>
      </div>
    </div>

    <!-- 分类占比 -->
    <div class="stat-card stat-card-chart">
      <div class="stat-card-header">
        <span class="stat-card-title">分类占比</span>
      </div>
      <div class="h-[180px]">
        <v-chart v-if="store.stats" :option="pieOption" autoresize style="height:100%" />
        <el-empty v-else description="暂无数据" :image-size="60" />
      </div>
    </div>

    <!-- 每日趋势 -->
    <div class="stat-card stat-card-chart">
      <div class="stat-card-header">
        <span class="stat-card-title">每日趋势</span>
      </div>
      <div class="h-[180px]">
        <v-chart v-if="store.stats" :option="trendOption" autoresize style="height:100%" />
        <el-empty v-else description="暂无数据" :image-size="60" />
      </div>
    </div>
  </div>
</template>

<style scoped>
.stats-panel { margin-bottom: 24px; }

.stat-card {
  min-height: 240px;
  background: var(--glass-bill);
  backdrop-filter: blur(12px);
  -webkit-backdrop-filter: blur(12px);
  border: 1px solid var(--divider-bill);
  border-radius: var(--radius-md);
  box-shadow: var(--shadow-md);
  padding: 20px;
  transition: all 0.35s ease;
}
.stat-card:hover {
  box-shadow: var(--shadow-glow-bill);
  transform: translateY(-2px);
}

.stat-card-total {
  display: flex; align-items: center; justify-content: center;
}
.stat-card-chart {
  padding-top: 16px;
}

.stat-card-header {
  margin-bottom: 8px;
  padding-bottom: 10px;
  border-bottom: 1px solid var(--divider-bill);
}
.stat-card-title {
  font-size: 0.875rem; font-weight: 600; color: var(--text-primary);
}

.stat-label {
  font-size: 0.875rem; color: var(--text-secondary); margin-bottom: 4px;
}
.stat-sub {
  font-size: 0.75rem; color: var(--text-muted); margin-top: 4px;
}

.expense-amount {
  font-size: 1.875rem; line-height: 2.25rem; font-weight: 800;
  background: linear-gradient(135deg, #E74C3C, #C0392B);
  -webkit-background-clip: text; -webkit-text-fill-color: transparent;
  background-clip: text;
  font-variant-numeric: tabular-nums;
}
</style>
