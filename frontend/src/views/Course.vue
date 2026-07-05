<script setup>
import { ref, onMounted, computed } from 'vue'
import { useCourseStore } from '@/stores/course'
import CourseGridView from '@/components/course/CourseGridView.vue'
import CourseListView from '@/components/course/CourseListView.vue'
import CourseEditDialog from '@/components/course/CourseEditDialog.vue'
import PeriodSettingPanel from '@/components/course/PeriodSettingPanel.vue'
import WeekSelector from '@/components/course/WeekSelector.vue'

const store = useCourseStore()

const dialogVisible = ref(false)
const editingCourse = ref(null)
const periodPanelVisible = ref(false)

const semesterOptions = computed(() => {
  const options = []
  const now = new Date()
  const baseYear = now.getMonth() >= 8 ? now.getFullYear() : now.getFullYear() - 1
  for (let y = baseYear - 2; y <= baseYear + 2; y++) {
    options.push({ label: `${y}-${y + 1} 第1学期`, value: `${y}-${y + 1}-1` })
    options.push({ label: `${y}-${y + 1} 第2学期`, value: `${y}-${y + 1}-2` })
  }
  return options
})

const isCurrentSemester = (sem) => sem === store.currentSemester

onMounted(async () => {
  await Promise.all([store.fetchCourses(), store.fetchPeriodSettings()])
})

function handleAddCourse() {
  editingCourse.value = null
  dialogVisible.value = true
}

function handleEditCourse(course) {
  editingCourse.value = course
  dialogVisible.value = true
}

function handleSaved() {
  store.fetchCourses()
}

function handleSemesterChange(sem) {
  store.setSemester(sem)
}
</script>

<template>
  <div class="course-page">
    <!-- 顶部工具栏 -->
    <div class="toolbar">
      <div class="toolbar-left">
        <h2 class="page-title">📅 课程表</h2>
        <el-select
          :model-value="store.currentSemester"
          @change="handleSemesterChange"
          style="width: 200px"
        >
          <el-option
            v-for="opt in semesterOptions"
            :key="opt.value"
            :label="opt.label + (isCurrentSemester(opt.value) ? ' · 当前学期' : '')"
            :value="opt.value"
          />
        </el-select>
      </div>

      <div class="toolbar-center">
        <WeekSelector />
      </div>

      <div class="toolbar-right">
        <el-button @click="periodPanelVisible = true">⚙ 节次设置</el-button>
        <el-button type="primary" @click="handleAddCourse">+ 添加课程</el-button>
      </div>
    </div>

    <!-- Tab 切换 -->
    <el-tabs v-model="store.activeView" class="view-tabs">
      <el-tab-pane label="网格视图" name="grid">
        <CourseGridView @edit-course="handleEditCourse" />
      </el-tab-pane>
      <el-tab-pane label="列表视图" name="list">
        <CourseListView @edit-course="handleEditCourse" />
      </el-tab-pane>
    </el-tabs>

    <!-- 编辑弹窗 -->
    <CourseEditDialog
      v-model:visible="dialogVisible"
      :course="editingCourse"
      @saved="handleSaved"
    />

    <!-- 节次设置抽屉 -->
    <PeriodSettingPanel v-model:visible="periodPanelVisible" />
  </div>
</template>

<style scoped>
.course-page {
  padding: 8px 0;
  position: relative;
  min-height: calc(100vh - 140px);
  background: radial-gradient(ellipse at 70% 0%, rgba(61,122,124,0.05) 0%, transparent 55%);
  border-radius: var(--radius-lg);
}

.toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 16px;
  flex-wrap: wrap;
  gap: 12px;
}

.toolbar-left { display: flex; align-items: center; gap: 16px; }
.toolbar-center { display: flex; align-items: center; }
.toolbar-right { display: flex; align-items: center; gap: 8px; }

.page-title {
  font-size: 1.5rem; font-weight: 600; margin: 0; white-space: nowrap;
}

.view-tabs { margin-top: 8px; }
</style>
