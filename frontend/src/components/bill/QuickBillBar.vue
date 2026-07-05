<script setup>
import { useBillStore } from '@/stores/bill'
import { ElMessageBox } from 'element-plus'

const store = useBillStore()
const emit = defineEmits(['quick-create'])

async function handleQuickClick(template) {
  try {
    await ElMessageBox.confirm(
      `${template.categoryIcon || ''} ${template.categoryName} · ¥${template.amount}`,
      template.source === 'AUTO_RECOMMEND' ? '常用记账' : template.name,
      { confirmButtonText: '确认记账', cancelButtonText: '取消', type: 'info' }
    )
    emit('quick-create', {
      amount: template.amount,
      categoryId: template.categoryId,
      saveAsTemplate: false
    })
  } catch {
    // 取消
  }
}
</script>

<template>
  <div class="quick-bill-bar mb-4" v-if="store.templates.length">
    <div class="flex items-center gap-2 overflow-x-auto py-2">
      <span class="text-xs text-gray-400 whitespace-nowrap">快速记账:</span>
      <el-button
        v-for="tpl in store.templates"
        :key="tpl.id || (tpl.categoryId + ':' + tpl.amount)"
        size="small"
        :type="tpl.source === 'AUTO_RECOMMEND' ? 'default' : 'primary'"
        plain
        @click="handleQuickClick(tpl)"
      >
        {{ tpl.categoryIcon }} {{ tpl.name || tpl.categoryName }} ¥{{ Number(tpl.amount).toFixed(2) }}
      </el-button>
    </div>
  </div>
</template>

<style scoped>
.quick-bill-bar {
  overflow-x: auto;
  white-space: nowrap;
  scrollbar-width: thin;
}
:deep(.el-button--primary.is-plain) {
  border-color: var(--sapphire-light);
  color: var(--sapphire);
}
:deep(.el-button--primary.is-plain:hover) {
  box-shadow: var(--shadow-glow-bill);
  border-color: var(--sapphire);
}
</style>
