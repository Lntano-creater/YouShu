<script setup>
import { ref, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useCourseStore } from '@/stores/course'

const props = defineProps({ visible: { type: Boolean, default: false } })
const emit = defineEmits(['update:visible'])

const store = useCourseStore()
const periods = ref([])

watch(() => props.visible, async (val) => {
  if (val) {
    await store.fetchPeriodSettings()
    periods.value = store.periodSettings.map(p => ({
      periodNumber: p.periodNumber,
      startTime: p.startTime,
      endTime: p.endTime,
      label: p.label || '',
    }))
  }
})

function addPeriod() {
  const maxNum = periods.value.length > 0 ? Math.max(...periods.value.map(p => p.periodNumber)) : 0
  periods.value.push({ periodNumber: maxNum + 1, startTime: '08:00', endTime: '08:45', label: `第${maxNum + 1}节` })
}

function removePeriod(index) { periods.value.splice(index, 1) }

async function handleSave() {
  try {
    await store.savePeriodSettings(periods.value)
    ElMessage.success('节次设置已保存')
    emit('update:visible', false)
  } catch { ElMessage.error('保存失败') }
}

async function handleReset() {
  try {
    await ElMessageBox.confirm('将恢复为默认 12 节模板，当前设置将被覆盖。确定？', '确认重置', { type: 'warning' })
    await store.resetToDefault()
    periods.value = store.periodSettings.map(p => ({
      periodNumber: p.periodNumber, startTime: p.startTime, endTime: p.endTime, label: p.label || '',
    }))
    ElMessage.success('已恢复默认模板')
  } catch { /* 取消 */ }
}
</script>

<template>
  <el-drawer
    :model-value="visible"
    @update:model-value="$emit('update:visible', $event)"
    title="节次设置"
    size="420px"
  >
    <div class="period-list">
      <div v-for="(p, idx) in periods" :key="idx" class="period-row">
        <span class="period-num">{{ p.periodNumber }}</span>
        <el-time-picker v-model="p.startTime" format="HH:mm" value-format="HH:mm" placeholder="开始" size="small" style="width: 110px" />
        <span class="dash">—</span>
        <el-time-picker v-model="p.endTime" format="HH:mm" value-format="HH:mm" placeholder="结束" size="small" style="width: 110px" />
        <el-input v-model="p.label" placeholder="标签" size="small" style="width: 70px" />
        <el-button :icon="'Delete'" circle size="small" type="danger" plain @click="removePeriod(idx)" />
      </div>
    </div>

    <div style="margin-top: 16px; display: flex; gap: 8px">
      <el-button @click="addPeriod">+ 添加节次</el-button>
      <el-button type="warning" plain @click="handleReset">恢复默认</el-button>
    </div>

    <template #footer>
      <el-button @click="$emit('update:visible', false)">取消</el-button>
      <el-button type="primary" @click="handleSave">保存设置</el-button>
    </template>
  </el-drawer>
</template>

<style scoped>
.period-list { display: flex; flex-direction: column; gap: 8px; }
.period-row {
  display: flex; align-items: center; gap: 6px;
  padding: 8px 10px;
  background: var(--glass-course);
  backdrop-filter: blur(6px);
  -webkit-backdrop-filter: blur(6px);
  border: 1px solid var(--divider-course);
  border-radius: var(--radius-sm);
  transition: all 0.2s ease;
}
.period-row:hover {
  box-shadow: var(--shadow-glow-course);
}
.period-num { width: 28px; text-align: center; font-weight: 600; font-size: 14px; }
.dash { color: var(--text-secondary); }
</style>
