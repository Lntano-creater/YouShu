<script setup>
import { ref, computed } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useCourseStore } from '@/stores/course'

const emit = defineEmits(['edit-course'])
const store = useCourseStore()

const selectedIds = ref([])
const keyword = ref('')

const filteredCourses = computed(() => {
  if (!keyword.value) return store.courses
  const kw = keyword.value.toLowerCase()
  return store.courses.filter(c =>
    c.name.toLowerCase().includes(kw) || (c.teacher && c.teacher.toLowerCase().includes(kw))
  )
})

const weekDayLabel = (days) => {
  const map = { 1: '一', 2: '二', 3: '三', 4: '四', 5: '五', 6: '六', 7: '日' }
  return (days || []).map(d => '周' + map[d]).join('、')
}

const weekTypeLabel = { ALL: '每周', ODD: '单周', EVEN: '双周' }
const courseTypeLabel = { REQUIRED: '必修', ELECTIVE: '选修', PUBLIC: '公选' }

async function handleBatchDelete() {
  if (selectedIds.value.length === 0) { ElMessage.warning('请先选择课程'); return }
  try {
    await ElMessageBox.confirm(`确定删除选中的 ${selectedIds.value.length} 门课程？`, '批量删除', { type: 'warning' })
    await store.batchRemoveCourses(selectedIds.value)
    ElMessage.success('批量删除成功')
    selectedIds.value = []
  } catch { /* 取消 */ }
}
</script>

<template>
  <div class="list-view">
    <div class="list-toolbar">
      <el-input v-model="keyword" placeholder="搜索课程名或教师" clearable style="width: 260px" />
      <el-button type="danger" plain :disabled="selectedIds.length === 0" @click="handleBatchDelete">
        批量删除 ({{ selectedIds.length }})
      </el-button>
    </div>

    <el-table
      :data="filteredCourses"
      v-loading="store.loading"
      @selection-change="(rows) => selectedIds = rows.map(r => r.id)"
      stripe
    >
      <el-table-column type="selection" width="45" />
      <el-table-column prop="name" label="课程名称" min-width="140">
        <template #default="{ row }">
          <span class="course-link" @click="$emit('edit-course', row)">{{ row.name }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="teacher" label="教师" width="100" />
      <el-table-column label="上课时间" width="180">
        <template #default="{ row }">
          {{ weekDayLabel(row.dayOfWeek) }} 第{{ row.periodStart }}-{{ row.periodEnd }}节
        </template>
      </el-table-column>
      <el-table-column label="周数" width="140">
        <template #default="{ row }">
          第{{ row.weekStart }}-{{ row.weekEnd }}周 · {{ weekTypeLabel[row.weekType] || row.weekType }}
        </template>
      </el-table-column>
      <el-table-column label="类型" width="80">
        <template #default="{ row }">{{ courseTypeLabel[row.courseType] || '-' }}</template>
      </el-table-column>
      <el-table-column label="操作" width="120" fixed="right">
        <template #default="{ row }">
          <el-button size="small" @click="$emit('edit-course', row)">编辑</el-button>
          <el-button size="small" type="danger" @click="store.removeCourse(row.id)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>
  </div>
</template>

<style scoped>
.list-toolbar {
  display: flex; gap: 12px; margin-bottom: 16px;
  padding-bottom: 14px;
  border-bottom: 1px solid var(--divider-course);
}
.course-link { color: var(--el-color-primary); cursor: pointer; font-weight: 500; }
.course-link:hover { text-decoration: underline; }

/* el-table 模块色覆盖 */
:deep(.el-table th.el-table__cell) {
  background: var(--header-course) !important;
  border-bottom: 2px solid var(--divider-course) !important;
}
:deep(.el-table--striped .el-table__body tr.el-table__row--striped td.el-table__cell) {
  background: var(--stripe-course) !important;
}
:deep(.el-table__body tr:hover > td.el-table__cell) {
  background: var(--hover-course) !important;
}
:deep(.el-table td.el-table__cell) {
  border-bottom: 1px solid var(--divider-course);
}
</style>
