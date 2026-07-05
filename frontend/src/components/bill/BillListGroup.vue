<script setup>
import { useBillStore } from '@/stores/bill'
import { ElMessageBox } from 'element-plus'

const store = useBillStore()
const emit = defineEmits(['edit'])

function handleEdit(bill) {
  emit('edit', bill)
}

async function handleDelete(bill) {
  try {
    await ElMessageBox.confirm('确定删除该条账单？', '删除确认', {
      type: 'warning',
      confirmButtonText: '删除',
      cancelButtonText: '取消'
    })
    await store.deleteBill(bill.id)
  } catch {
    // 取消
  }
}

function dayLabel(dateStr) {
  const today = new Date().toISOString().slice(0, 10)
  const yesterday = new Date(Date.now() - 86400000).toISOString().slice(0, 10)
  if (dateStr === today) return '今天'
  if (dateStr === yesterday) return '昨天'
  const [y, m, d] = dateStr.split('-')
  return `${parseInt(m)}月${parseInt(d)}日`
}

function dayTotal(bills) {
  return bills.reduce((sum, b) => sum + Number(b.amount), 0).toFixed(2)
}
</script>

<template>
  <div class="bill-list">
    <template v-if="store.groupedBills.length">
      <div v-for="[date, bills] in store.groupedBills" :key="date" class="date-group mb-4">
        <div class="flex items-center justify-between py-2 px-1 border-b border-gray-100">
          <span class="text-sm font-semibold text-gray-700">📅 {{ dayLabel(date) }}</span>
          <span class="text-sm text-red-400 font-mono">¥{{ dayTotal(bills) }}</span>
        </div>

        <div
          v-for="bill in bills" :key="bill.id"
          class="bill-item flex items-center justify-between py-3 px-1 hover:bg-blue-50 rounded transition-colors"
        >
          <div class="flex items-center gap-3">
            <span class="text-xl">{{ bill.categoryIcon || '📦' }}</span>
            <div>
              <p class="text-sm text-gray-800">
                {{ bill.remark || bill.categoryName }}
                <el-tag v-if="bill.source === 'AUTO'" size="small" type="info" class="ml-1" style="transform: scale(0.8)">自动</el-tag>
              </p>
              <p class="text-xs text-gray-400">{{ bill.categoryName }}</p>
            </div>
          </div>

          <div class="flex items-center gap-3">
            <span class="text-sm font-semibold text-red-500">-¥{{ Number(bill.amount).toFixed(2) }}</span>
            <el-dropdown trigger="click" v-if="bill.source !== 'AUTO'">
              <el-button text size="small" type="default" class="!px-1">···</el-button>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item @click="handleEdit(bill)">编辑</el-dropdown-item>
                  <el-dropdown-item @click="handleDelete(bill)" divided>删除</el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </div>
        </div>
      </div>

      <div class="flex justify-center mt-4" v-if="store.billTotal > store.billPageSize">
        <el-pagination
          v-model:current-page="store.billPage"
          :page-size="store.billPageSize"
          :total="store.billTotal"
          layout="prev, pager, next"
          small
          @current-change="() => store.fetchBills()"
        />
      </div>
    </template>

    <el-empty v-else description="还没有记账记录，记第一笔 →" />
  </div>
</template>
