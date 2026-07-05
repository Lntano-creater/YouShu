<script setup>
import { usePlanStore } from '@/stores/plan'
import KanbanColumn from './KanbanColumn.vue'

const planStore = usePlanStore()

const emit = defineEmits([
  'status-change', 'edit', 'delete', 'archive', 'archive-all',
  'subtask-add', 'subtask-toggle', 'subtask-delete',
])
</script>

<template>
  <div class="kanban-board grid grid-cols-3 gap-4">
    <KanbanColumn
      title="特别重要"
      icon="🔴"
      color-class="text-red-600"
      :plans="planStore.groupedPlans.URGENT"
      empty-text="暂无特别重要任务"
      @status-change="(id, s) => emit('status-change', id, s)"
      @edit="(id) => emit('edit', id)"
      @delete="(id) => emit('delete', id)"
      @archive="(id) => emit('archive', id)"
      @archive-all="emit('archive-all')"
      @subtask-add="(pid, t) => emit('subtask-add', pid, t)"
      @subtask-toggle="(sid) => emit('subtask-toggle', sid)"
      @subtask-delete="(sid) => emit('subtask-delete', sid)"
    />
    <KanbanColumn
      title="重要"
      icon="🟡"
      color-class="text-yellow-600"
      :plans="planStore.groupedPlans.IMPORTANT"
      empty-text="暂无重要任务"
      @status-change="(id, s) => emit('status-change', id, s)"
      @edit="(id) => emit('edit', id)"
      @delete="(id) => emit('delete', id)"
      @archive="(id) => emit('archive', id)"
      @archive-all="emit('archive-all')"
      @subtask-add="(pid, t) => emit('subtask-add', pid, t)"
      @subtask-toggle="(sid) => emit('subtask-toggle', sid)"
      @subtask-delete="(sid) => emit('subtask-delete', sid)"
    />
    <KanbanColumn
      title="普通"
      icon="⚪"
      color-class="text-gray-500"
      :plans="planStore.groupedPlans.NORMAL"
      empty-text="暂无普通任务"
      @status-change="(id, s) => emit('status-change', id, s)"
      @edit="(id) => emit('edit', id)"
      @delete="(id) => emit('delete', id)"
      @archive="(id) => emit('archive', id)"
      @archive-all="emit('archive-all')"
      @subtask-add="(pid, t) => emit('subtask-add', pid, t)"
      @subtask-toggle="(sid) => emit('subtask-toggle', sid)"
      @subtask-delete="(sid) => emit('subtask-delete', sid)"
    />
  </div>
</template>

<style scoped>
.kanban-board {
  min-height: calc(100vh - 200px);
}
</style>
