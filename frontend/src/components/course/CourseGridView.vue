<script setup>
import { computed } from 'vue'
import { useCourseStore } from '@/stores/course'
import CourseCell from './CourseCell.vue'

const emit = defineEmits(['edit-course'])
const store = useCourseStore()

const dayHeaders = ['周一', '周二', '周三', '周四', '周五', '周六', '周日']

function getCoursesAt(day, period) {
  return store.courses.filter(c => {
    if (!c.dayOfWeek?.includes(day)) return false
    return period >= c.periodStart && period <= c.periodEnd
  })
}

function isCourseStart(course, day, period) {
  return course.dayOfWeek?.includes(day) && period === course.periodStart
}

function getStartingCourses(day, period) {
  const courses = getCoursesAt(day, period)
  return courses.filter(c => isCourseStart(c, day, period))
}

const hasNoCourses = computed(() => store.courses.length === 0)
</script>

<template>
  <div class="grid-view">
    <el-empty v-if="hasNoCourses && !store.loading" description="还没有课程，点击「添加课程」开始吧" />

    <div v-else class="grid-table">
      <div class="grid-header">
        <div class="time-col-header">时间</div>
        <div v-for="day in dayHeaders" :key="day" class="day-col-header">{{ day }}</div>
      </div>

      <div v-for="ps in store.periodSettings" :key="ps.periodNumber" class="grid-row">
        <div class="time-cell">
          <div class="period-num">{{ ps.periodNumber }}</div>
          <div class="period-time">{{ ps.startTime?.slice(0, 5) }}-{{ ps.endTime?.slice(0, 5) }}</div>
        </div>

        <div v-for="dayIdx in 7" :key="dayIdx" class="day-cell">
          <div
            v-for="course in getStartingCourses(dayIdx, ps.periodNumber)"
            :key="course.id"
            class="cell-wrapper"
          >
            <CourseCell :course="course" :current-week="store.currentWeek" @click="emit('edit-course', $event)" />
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.grid-view { overflow-x: auto; }
.grid-table { min-width: 900px; border-radius: var(--radius-md); overflow: hidden; }

.grid-header {
  display: grid;
  grid-template-columns: 80px repeat(7, 1fr);
  border-bottom: 2px solid var(--divider-course);
  background: var(--header-course);
}
.time-col-header, .day-col-header {
  padding: 12px 4px; text-align: center; font-weight: 600; font-size: 14px;
  color: var(--text-secondary);
}

.grid-row {
  display: grid;
  grid-template-columns: 80px repeat(7, 1fr);
  border-bottom: 1px solid var(--divider-course);
  min-height: 64px;
  transition: background 0.2s ease;
}
.grid-row:hover { background: var(--stripe-course); }

.time-cell {
  padding: 4px; text-align: center;
  border-right: 1px solid var(--divider-course);
  background: var(--stripe-course);
  display: flex; flex-direction: column; justify-content: center; align-items: center;
}
.period-num { font-weight: 600; font-size: 13px; color: var(--text-primary); }
.period-time { font-size: 10px; color: var(--text-muted); }

.day-cell {
  padding: 2px; position: relative;
  border-right: 1px solid var(--divider-course);
}
.cell-wrapper { width: 100%; }
</style>
