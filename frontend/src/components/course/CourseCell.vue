<script setup>
import { computed } from 'vue'

const props = defineProps({
  course: { type: Object, required: true },
  currentWeek: { type: Number, required: true },
})
const emit = defineEmits(['click'])

const isOutOfRange = computed(() => {
  return props.currentWeek < props.course.weekStart || props.currentWeek > props.course.weekEnd
})

const isHidden = computed(() => {
  const wt = props.course.weekType
  const week = props.currentWeek
  if (wt === 'ODD' && week % 2 === 0) return true
  if (wt === 'EVEN' && week % 2 === 1) return true
  return false
})

const weekTypeLabel = computed(() => {
  return { ODD: '单周', EVEN: '双周', ALL: '' }[props.course.weekType] || ''
})
</script>

<template>
  <div
    v-if="!isHidden"
    class="course-cell"
    :class="{ 'out-of-range': isOutOfRange }"
    :style="{ borderLeftColor: course.color }"
    @click="$emit('click', course)"
  >
    <div class="course-name">{{ course.name }}</div>
    <div v-if="course.teacher || course.location" class="course-info">
      {{ [course.location, course.teacher].filter(Boolean).join(' / ') }}
    </div>
    <div class="course-weeks">
      第 {{ course.weekStart }}-{{ course.weekEnd }} 周
      <span v-if="weekTypeLabel" class="week-type-tag">{{ weekTypeLabel }}</span>
    </div>
  </div>
</template>

<style scoped>
.course-cell {
  background: var(--el-bg-color);
  border-left: 4px solid #4A90D9;
  border-radius: 6px;
  padding: 6px 10px;
  margin: 2px 0;
  cursor: pointer;
  transition: all 0.2s;
  font-size: 13px;
  min-height: 56px;
  display: flex;
  flex-direction: column;
  justify-content: center;
}
.course-cell:hover {
  box-shadow: 0 2px 8px rgba(0,0,0,0.1);
  transform: translateY(-1px);
}
.course-cell.out-of-range { opacity: 0.35; }
.course-name { font-weight: 600; color: var(--el-text-color-primary); }
.course-info { font-size: 11px; color: var(--el-text-color-secondary); margin-top: 2px; }
.course-weeks { font-size: 10px; color: var(--el-text-color-placeholder); margin-top: 2px; }
.week-type-tag {
  background: var(--el-color-info-light-9);
  padding: 0 4px; border-radius: 3px; margin-left: 4px;
}
</style>
