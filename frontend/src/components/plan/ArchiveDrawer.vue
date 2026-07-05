<script setup>
import { ref, watch } from 'vue'
import { usePlanStore } from '@/stores/plan'
import dayjs from 'dayjs'

const props = defineProps({
  visible: { type: Boolean, default: false },
})

const emit = defineEmits(['close'])

const planStore = usePlanStore()
const page = ref(1)

watch(() => props.visible, (val) => {
  if (val) {
    page.value = 1
    planStore.fetchArchived(1)
  }
})

function loadMore() {
  page.value++
  planStore.fetchArchived(page.value)
}

async function handleUnarchive(id) {
  await planStore.doUnarchive(id)
  page.value = 1
  planStore.fetchArchived(1)
}
</script>

<template>
  <el-drawer
    :model-value="visible"
    title="📦 已归档计划"
    size="400px"
    @close="emit('close')"
  >
    <div v-if="planStore.archivedPlans.length === 0 && !planStore.loading" class="text-center py-20">
      <p class="text-gray-400">暂无归档任务</p>
    </div>

    <div v-for="plan in planStore.archivedPlans" :key="plan.id" class="archive-card">
      <div class="flex items-center justify-between">
        <div class="flex-1 min-w-0">
          <p class="text-sm font-medium truncate">{{ plan.title }}</p>
          <p class="text-xs text-gray-400 mt-1">
            {{ plan.completedAt ? '完成于 ' + dayjs(plan.completedAt).format('YYYY-MM-DD HH:mm') : '' }}
          </p>
        </div>
        <el-button size="small" text type="primary" @click="handleUnarchive(plan.id)">
          恢复到看板
        </el-button>
      </div>
    </div>

    <div v-if="planStore.archivedTotal > planStore.archivedPlans.length" class="text-center mt-4">
      <el-button text @click="loadMore">加载更多</el-button>
    </div>
  </el-drawer>
</template>

<style scoped>
.archive-card {
  background: var(--glass-plan);
  backdrop-filter: blur(8px);
  -webkit-backdrop-filter: blur(8px);
  border: 1px solid var(--divider-plan);
  border-radius: var(--radius-md);
  padding: 12px;
  margin-bottom: 10px;
  transition: all 0.3s ease;
}
.archive-card:hover {
  box-shadow: var(--shadow-glow-plan);
  transform: translateY(-1px);
}
</style>
