<script setup>
import { ref } from 'vue'
import dayjs from 'dayjs'

const props = defineProps({
  plan: { type: Object, required: true },
})

const emit = defineEmits([
  'status-change', 'edit', 'delete', 'archive',
  'subtask-add', 'subtask-toggle', 'subtask-delete',
])

const expanded = ref(false)
const newSubTaskTitle = ref('')

function toggleExpand() {
  expanded.value = !expanded.value
}

function handleStatusChange(status) {
  emit('status-change', props.plan.id, status)
}

function handleAddSubTask() {
  const title = newSubTaskTitle.value.trim()
  if (!title) return
  emit('subtask-add', props.plan.id, title)
  newSubTaskTitle.value = ''
}

const isDone = () => props.plan.status === 'DONE'

const progressPercent = () => {
  const subs = props.plan.subtasks || []
  if (subs.length === 0) return 0
  return Math.round((subs.filter(s => s.isCompleted).length / subs.length) * 100)
}

const progressText = () => {
  const subs = props.plan.subtasks || []
  return `${subs.filter(s => s.isCompleted).length}/${subs.length}`
}

const deadlineText = () => {
  if (!props.plan.deadline) return ''
  return dayjs(props.plan.deadline).format('MM-DD HH:mm')
}

const statusTagType = () => {
  switch (props.plan.status) {
    case 'TODO': return 'info'
    case 'IN_PROGRESS': return 'warning'
    case 'DONE': return 'success'
    default: return 'info'
  }
}

const statusLabel = () => {
  switch (props.plan.status) {
    case 'TODO': return '待开始'
    case 'IN_PROGRESS': return '进行中'
    case 'DONE': return '已完成'
    default: return props.plan.status
  }
}
</script>

<template>
  <div
    :class="[
      'plan-card',
      { 'border-l-4 border-red-500': plan.isOverdue },
      { 'is-done': isDone() },
    ]"
    @click="toggleExpand"
  >
    <!-- 收起状态 -->
    <div class="flex items-center justify-between">
      <div class="flex-1 min-w-0">
        <span :class="['text-sm font-medium', { 'line-through text-gray-400': isDone() }]">
          {{ plan.title }}
        </span>
        <div class="flex items-center gap-2 mt-1 text-xs text-gray-500">
          <span :class="{ 'text-red-500 font-semibold': plan.isOverdue }">
            {{ plan.isOverdue ? '⚠ 超期 ' : '' }}{{ deadlineText() }}
          </span>
          <el-tag :type="statusTagType()" size="small">{{ statusLabel() }}</el-tag>
          <span v-if="plan.courseName" class="text-blue-500">📘 {{ plan.courseName }}</span>
        </div>
      </div>
      <div v-if="(plan.subtasks || []).length > 0" class="ml-2 flex items-center gap-1 flex-shrink-0">
        <el-progress
          :percentage="progressPercent()"
          :stroke-width="6"
          :show-text="false"
          style="width: 48px"
        />
        <span class="text-xs text-gray-400">{{ progressText() }}</span>
      </div>
    </div>

    <!-- 展开状态 -->
    <div v-if="expanded" class="plan-expand" @click.stop>
      <!-- 描述 + 预计耗时 -->
      <p v-if="plan.description" class="text-xs text-gray-600 mb-2">{{ plan.description }}</p>
      <div class="flex gap-4 text-xs text-gray-500 mb-2">
        <span v-if="plan.estimatedHours">⏱ {{ plan.estimatedHours }}h</span>
      </div>

      <!-- 子任务列表 -->
      <div v-if="(plan.subtasks || []).length > 0" class="space-y-1 mb-2">
        <div v-for="st in plan.subtasks" :key="st.id" class="flex items-center gap-2 text-xs">
          <input
            type="checkbox"
            :checked="st.isCompleted"
            class="w-3.5 h-3.5 rounded"
            @click.stop="emit('subtask-toggle', st.id)"
          />
          <span :class="{ 'line-through text-gray-400': st.isCompleted }">{{ st.title }}</span>
          <button
            class="ml-auto text-gray-400 hover:text-red-500 text-sm"
            @click.stop="emit('subtask-delete', st.id)"
          >&times;</button>
        </div>
      </div>

      <!-- 内联添加子任务 -->
      <div class="flex gap-1 mb-3" @click.stop>
        <input
          v-model="newSubTaskTitle"
          type="text"
          placeholder="+ 添加子任务，回车提交"
          class="flex-1 text-xs border border-gray-200 rounded px-2 py-1 focus:outline-none focus:border-blue-400"
          @keyup.enter="handleAddSubTask"
        />
      </div>

      <!-- 操作按钮 -->
      <div class="flex items-center justify-between">
        <el-dropdown @command="handleStatusChange">
          <el-button size="small" plain>
            {{ statusLabel() }}
            <el-icon class="el-icon--right"><ArrowDown /></el-icon>
          </el-button>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="TODO">待开始</el-dropdown-item>
              <el-dropdown-item command="IN_PROGRESS">进行中</el-dropdown-item>
              <el-dropdown-item command="DONE">已完成</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>

        <div class="flex gap-1">
          <el-button size="small" text @click.stop="emit('edit', plan.id)">编辑</el-button>
          <el-button
            v-if="isDone()"
            size="small"
            text
            type="success"
            @click.stop="emit('archive', plan.id)"
          >归档</el-button>
          <el-button size="small" text type="danger" @click.stop="emit('delete', plan.id)">删除</el-button>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.plan-card {
  margin-bottom: 8px;
  background: linear-gradient(170deg, rgba(255,255,255,0.94) 0%, rgba(254,252,249,0.88) 100%);
  backdrop-filter: blur(10px);
  -webkit-backdrop-filter: blur(10px);
  border: 1px solid rgba(200,155,110,0.12);
  border-radius: var(--radius-md);
  box-shadow: 0 1px 4px rgba(38,51,53,0.05);
  padding: 12px;
  cursor: pointer;
  transition: all 0.35s ease;
}
.plan-card:hover {
  box-shadow: var(--shadow-glow-plan);
  transform: translateY(-2px);
}
.plan-card.is-done {
  opacity: 0.55;
  background: linear-gradient(170deg, rgba(245,242,238,0.65) 0%, rgba(252,250,246,0.5) 100%);
}
.plan-card.is-done:hover {
  box-shadow: var(--shadow-md);
  transform: translateY(-1px);
}

.plan-expand {
  margin-top: 12px;
  padding-top: 12px;
  border-top: 1px solid var(--divider-plan);
}
</style>
