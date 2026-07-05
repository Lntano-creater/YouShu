<script setup>
import { ref, onMounted } from 'vue'
import { useBillStore } from '@/stores/bill'
import BillStatsPanel from '@/components/bill/BillStatsPanel.vue'
import QuickBillBar from '@/components/bill/QuickBillBar.vue'
import BillListGroup from '@/components/bill/BillListGroup.vue'
import BillFormDialog from '@/components/bill/BillFormDialog.vue'
import { Plus } from '@element-plus/icons-vue'

const store = useBillStore()

const showForm = ref(false)
const editTarget = ref(null)
const quickData = ref(null)

onMounted(async () => {
  await Promise.all([
    store.fetchCategories(),
    store.fetchBills(),
    store.fetchStats(),
    store.fetchTemplates()
  ])
})

function handleViewChange(view) {
  store.setView(view)
  const now = new Date()
  if (view === 'month') {
    store.setDate(now.toISOString().slice(0, 7))
  } else {
    store.setDate(now.toISOString().slice(0, 10))
  }
  store.fetchBills()
  store.fetchStats()
}

function handleAdd() {
  editTarget.value = null
  quickData.value = null
  showForm.value = true
}

function handleQuickCreate(data) {
  quickData.value = data
  editTarget.value = null
  showForm.value = true
}

function handleEdit(bill) {
  editTarget.value = bill
  quickData.value = null
  showForm.value = true
}
</script>

<template>
  <div class="bill-page">
    <div class="flex items-center justify-between mb-4">
      <h2 class="text-2xl font-semibold">💰 记账</h2>
      <div class="flex items-center gap-3">
        <el-radio-group v-model="store.currentView" size="small" @change="handleViewChange">
          <el-radio-button value="month">月</el-radio-button>
          <el-radio-button value="week">周</el-radio-button>
        </el-radio-group>
        <el-button type="primary" @click="handleAdd">
          <el-icon><Plus /></el-icon> 记一笔
        </el-button>
      </div>
    </div>

    <BillStatsPanel />

    <QuickBillBar @quick-create="handleQuickCreate" />

    <div class="bill-list-container">
      <BillListGroup @edit="handleEdit" />
    </div>

    <BillFormDialog
      v-model="showForm"
      :edit-bill="editTarget"
      :initial-data="quickData"
    />
  </div>
</template>

<style scoped>
.bill-page {
  max-width: 1200px;
  min-height: calc(100vh - 140px);
  background: radial-gradient(ellipse at 60% 0%, rgba(91,130,175,0.07) 0%, transparent 55%);
  border-radius: var(--radius-lg);
  padding: 8px 0;
}

.bill-list-container {
  background: var(--glass-bill);
  backdrop-filter: blur(12px);
  -webkit-backdrop-filter: blur(12px);
  border: 1px solid var(--divider-bill);
  border-radius: var(--radius-md);
  box-shadow: var(--shadow-md);
  padding: 20px 24px;
  transition: all 0.35s ease;
}
.bill-list-container:hover {
  box-shadow: var(--shadow-glow-bill);
}
</style>
