import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import {
  getPlans, getPlan, createPlan, updatePlan, deletePlan, updatePlanStatus,
  archivePlan, archiveAllDone, unarchivePlan, getArchivedPlans,
  addSubTask, toggleSubTask, updateSubTask, deleteSubTask,
} from '@/api/plan'

export const usePlanStore = defineStore('plan', () => {
  const plans = ref([])
  const archivedPlans = ref([])
  const archivedTotal = ref(0)
  const loading = ref(false)

  // 按重要性分组
  const groupedPlans = computed(() => {
    const groups = { URGENT: [], IMPORTANT: [], NORMAL: [] }
    for (const p of plans.value) {
      const key = p.importance || 'NORMAL'
      if (groups[key]) groups[key].push(p)
    }
    return groups
  })

  async function fetchPlans() {
    loading.value = true
    try {
      const res = await getPlans()
      plans.value = res.data || []
    } finally {
      loading.value = false
    }
  }

  async function addPlan(data) {
    await createPlan(data)
    await fetchPlans()
  }

  async function editPlan(id, data) {
    await updatePlan(id, data)
    await fetchPlans()
  }

  async function removePlan(id) {
    await deletePlan(id)
    await fetchPlans()
  }

  async function changeStatus(id, status) {
    await updatePlanStatus(id, status)
    await fetchPlans()
  }

  async function doArchive(id) {
    await archivePlan(id)
    await fetchPlans()
  }

  async function doArchiveAll() {
    await archiveAllDone()
    await fetchPlans()
  }

  async function doUnarchive(id) {
    await unarchivePlan(id)
    await fetchPlans()
  }

  async function fetchArchived(page = 1, pageSize = 20) {
    const res = await getArchivedPlans({ page, pageSize })
    archivedPlans.value = res.data?.records || []
    archivedTotal.value = res.data?.total || 0
    return res.data
  }

  // 子任务操作（操作后刷新看板）
  async function addSubTaskAction(planId, title) {
    await addSubTask(planId, title)
    await fetchPlans()
  }

  async function toggleSubTaskAction(subtaskId) {
    await toggleSubTask(subtaskId)
    await fetchPlans()
  }

  async function updateSubTaskAction(id, title) {
    await updateSubTask(id, title)
    await fetchPlans()
  }

  async function removeSubTaskAction(id) {
    await deleteSubTask(id)
    await fetchPlans()
  }

  return {
    plans, archivedPlans, archivedTotal, loading, groupedPlans,
    fetchPlans, addPlan, editPlan, removePlan,
    changeStatus, doArchive, doArchiveAll, doUnarchive, fetchArchived,
    addSubTaskAction, toggleSubTaskAction, updateSubTaskAction, removeSubTaskAction,
  }
})
