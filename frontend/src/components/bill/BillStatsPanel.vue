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
    <el-card shadow="hover" class="stat-card">
      <div class="text-center py-2">
        <p class="text-sm text-gray-500 mb-1">
          {{ store.currentView === 'month' ? '本月总支出' : '本周总支出' }}
        </p>
        <p class="expense-amount">
          ¥{{ store.stats?.totalExpense?.toFixed(2) || '0.00' }}
        </p>
        <p class="text-xs text-gray-400 mt-1">
          {{ store.stats?.totalCount || 0 }} 笔 · 日均 ¥{{ store.stats?.avgDaily?.toFixed(2) || '0.00' }}
        </p>
      </div>
    </el-card>

    <el-card shadow="hover" class="stat-card">
      <template #header>
        <span class="text-sm font-medium">分类占比</span>
      </template>
      <div class="h-[180px]">
        <v-chart v-if="store.stats" :option="pieOption" autoresize style="height:100%" />
        <el-empty v-else description="暂无数据" :image-size="60" />
      </div>
    </el-card>

    <el-card shadow="hover" class="stat-card">
      <template #header>
        <span class="text-sm font-medium">每日趋势</span>
      </template>
      <div class="h-[180px]">
        <v-chart v-if="store.stats" :option="trendOption" autoresize style="height:100%" />
        <el-empty v-else description="暂无数据" :image-size="60" />
      </div>
    </el-card>
  </div>
</template>

<style scoped>
.stat-card {
  min-height: 240px;
}
.expense-amount {
  font-size: 1.875rem; line-height: 2.25rem; font-weight: 800;
  background: linear-gradient(135deg, #E74C3C, #C0392B);
  -webkit-background-clip: text; -webkit-text-fill-color: transparent;
  background-clip: text;
  font-variant-numeric: tabular-nums;
}
:deep(.el-card__header) {
  border-bottom: 1px solid var(--divider-bill) !important;
}
</style>
