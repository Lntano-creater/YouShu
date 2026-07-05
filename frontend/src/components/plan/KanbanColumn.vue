<script setup>
import PlanCard from './PlanCard.vue'

defineProps({
  title: { type: String, required: true },
  icon: { type: String, required: true },
  colorClass: { type: String, default: '' },
  plans: { type: Array, default: () => [] },
  emptyText: { type: String, default: '此列暂无任务' },
})

const emit = defineEmits([
  'status-change', 'edit', 'delete', 'archive', 'archive-all',
  'subtask-add', 'subtask-toggle', 'subtask-delete',
])

function activePlans(plans) {
  return plans.filter(p => p.status !== 'DONE')
}

function donePlans(plans) {
  return plans.filter(p => p.status === 'DONE')
}
</script>

<template>
  <div class="kanban-column flex flex-col bg-gray-50 rounded-lg p-3">
    <!-- 列头 -->
    <div class="flex items-center justify-between mb-3 px-1">
      <div class="flex items-center gap-2">
        <span class="text-lg">{{ icon }}</span>
        <span :class="['font-semibold text-sm', colorClass]">{{ title }}</span>
        <el-badge :value="activePlans(plans).length" type="info" />
      </div>
    </div>

    <!-- 活跃计划 -->
    <div class="flex-1 overflow-y-auto min-h-0">
      <PlanCard
        v-for="plan in activePlans(plans)"
        :key="plan.id"
        :plan="plan"
        @status-change="(id, s) => emit('status-change', id, s)"
        @edit="(id) => emit('edit', id)"
        @delete="(id) => emit('delete', id)"
        @archive="(id) => emit('archive', id)"
        @subtask-add="(pid, t) => emit('subtask-add', pid, t)"
        @subtask-toggle="(sid) => emit('subtask-toggle', sid)"
        @subtask-delete="(sid) => emit('subtask-delete', sid)"
      />

      <!-- 空状态 -->
      <div v-if="activePlans(plans).length === 0 && donePlans(plans).length === 0" class="text-center py-10">
        <p class="text-gray-400 text-sm">{{ emptyText }}</p>
      </div>
    </div>

    <!-- DONE 折叠区 -->
    <div v-if="donePlans(plans).length > 0" class="mt-3 pt-3 border-t border-gray-200">
      <div class="flex items-center justify-between mb-2 px-1">
        <span class="text-xs text-gray-400">已完成 · {{ donePlans(plans).length }}</span>
        <el-button size="small" text type="success" @click="emit('archive-all')">
          全部归档
        </el-button>
      </div>
      <PlanCard
        v-for="plan in donePlans(plans)"
        :key="plan.id"
        :plan="plan"
        @status-change="(id, s) => emit('status-change', id, s)"
        @edit="(id) => emit('edit', id)"
        @delete="(id) => emit('delete', id)"
        @archive="(id) => emit('archive', id)"
        @subtask-add="(pid, t) => emit('subtask-add', pid, t)"
        @subtask-toggle="(sid) => emit('subtask-toggle', sid)"
        @subtask-delete="(sid) => emit('subtask-delete', sid)"
      />
    </div>
  </div>
</template>

<style scoped>
.kanban-column {
  max-height: calc(100vh - 180px);
}
</style>
