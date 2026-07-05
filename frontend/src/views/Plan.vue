<script setup>
import { ref, onMounted } from 'vue'
import { usePlanStore } from '@/stores/plan'
import { ElMessage, ElMessageBox } from 'element-plus'
import KanbanBoard from '@/components/plan/KanbanBoard.vue'
import PlanEditDialog from '@/components/plan/PlanEditDialog.vue'
import ArchiveDrawer from '@/components/plan/ArchiveDrawer.vue'

const planStore = usePlanStore()

const editVisible = ref(false)
const editingPlan = ref(null)
const archiveVisible = ref(false)

onMounted(() => {
  planStore.fetchPlans()
})

function handleCreate() {
  editingPlan.value = null
  editVisible.value = true
}

function handleEdit(id) {
  const plan = planStore.plans.find(p => p.id === id)
  if (plan) {
    editingPlan.value = plan
    editVisible.value = true
  }
}

async function handleSave(data) {
  try {
    if (editingPlan.value) {
      await planStore.editPlan(editingPlan.value.id, data)
      ElMessage.success('计划更新成功')
    } else {
      await planStore.addPlan(data)
      ElMessage.success('计划创建成功')
    }
  } catch {
    ElMessage.error('操作失败')
  }
}

async function handleDelete(id) {
  try {
    await ElMessageBox.confirm('确定删除该计划？子任务将一并删除。', '确认删除', { type: 'warning' })
    await planStore.removePlan(id)
    ElMessage.success('已删除')
  } catch {
    // 取消
  }
}

async function handleStatusChange(id, status) {
  await planStore.changeStatus(id, status)
}

async function handleArchive(id) {
  try {
    await planStore.doArchive(id)
    ElMessage.success('已归档')
  } catch {
    ElMessage.error('归档失败')
  }
}

async function handleArchiveAll() {
  try {
    await planStore.doArchiveAll()
    ElMessage.success('已完成任务已全部归档')
  } catch {
    ElMessage.error('操作失败')
  }
}

async function handleSubTaskAdd(planId, title) {
  await planStore.addSubTaskAction(planId, title)
}

async function handleSubTaskToggle(subtaskId) {
  await planStore.toggleSubTaskAction(subtaskId)
}

async function handleSubTaskDelete(subtaskId) {
  await planStore.removeSubTaskAction(subtaskId)
}
</script>

<template>
  <div class="plan-page">
    <!-- 顶部工具栏 -->
    <div class="flex items-center justify-between mb-6">
      <h2 class="text-2xl font-semibold">📋 计划看板</h2>
      <div class="flex gap-3">
        <el-button @click="archiveVisible = true">📦 归档记录</el-button>
        <el-button type="primary" @click="handleCreate">新建计划</el-button>
      </div>
    </div>

    <!-- 看板 -->
    <KanbanBoard
      @status-change="handleStatusChange"
      @edit="handleEdit"
      @delete="handleDelete"
      @archive="handleArchive"
      @archive-all="handleArchiveAll"
      @subtask-add="handleSubTaskAdd"
      @subtask-toggle="handleSubTaskToggle"
      @subtask-delete="handleSubTaskDelete"
    />

    <!-- 创建/编辑弹窗 -->
    <PlanEditDialog
      :visible="editVisible"
      :plan="editingPlan"
      @close="editVisible = false"
      @save="handleSave"
    />

    <!-- 归档抽屉 -->
    <ArchiveDrawer
      :visible="archiveVisible"
      @close="archiveVisible = false"
    />
  </div>
</template>

<style scoped>
.plan-page {
  min-height: calc(100vh - 120px);
  background: radial-gradient(ellipse at 50% 0%, rgba(200,155,110,0.05) 0%, transparent 55%);
  border-radius: var(--radius-lg);
  padding: 8px 0;
}
</style>
