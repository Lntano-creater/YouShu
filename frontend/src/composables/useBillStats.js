import { computed } from 'vue'
import { useBillStore } from '@/stores/bill'

export function useBillStats() {
  const store = useBillStore()

  const pieOption = computed(() => {
    if (!store.stats?.categoryBreakdown) return {}
    return {
      tooltip: { trigger: 'item' },
      series: [{
        type: 'pie',
        radius: ['50%', '75%'],
        center: ['50%', '55%'],
        label: { show: false },
        data: store.stats.categoryBreakdown.map(item => ({
          name: item.categoryName,
          value: Number(item.amount)
        })),
        itemStyle: {
          color: (params) => store.stats.categoryBreakdown[params.dataIndex]?.color || '#95A5A6'
        }
      }]
    }
  })

  const trendOption = computed(() => {
    if (!store.stats?.dailyTrend) return {}
    return {
      tooltip: { trigger: 'axis' },
      grid: { left: 40, right: 16, top: 20, bottom: 24 },
      xAxis: {
        type: 'category',
        data: store.stats.dailyTrend.map(d => d.date.slice(8)),
        axisLabel: { fontSize: 11 }
      },
      yAxis: {
        type: 'value',
        minInterval: 1,
        axisLabel: { fontSize: 11, formatter: '¥{value}' }
      },
      series: [{
        type: 'line',
        data: store.stats.dailyTrend.map(d => Number(d.amount)),
        smooth: true,
        lineStyle: { color: '#4A90D9', width: 2 },
        areaStyle: { color: 'rgba(74, 144, 217, 0.1)' },
        itemStyle: { color: '#4A90D9' }
      }]
    }
  })

  return { pieOption, trendOption }
}
