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
  background: var(--glass-course);
  backdrop-filter: blur(8px);
  -webkit-backdrop-filter: blur(8px);
  border-left: 4px solid #4A90D9;
  border-radius: 10px;
  padding: 8px 12px;
  margin: 2px 0;
  cursor: pointer;
  transition: all 0.3s ease;
  font-size: 13px;
  min-height: 56px;
  display: flex;
  flex-direction: column;
  justify-content: center;
  border: 1px solid var(--divider-course);
  border-left-width: 4px;
}
.course-cell:hover {
  box-shadow: var(--shadow-glow-course);
  transform: translateY(-1px);
}
.course-cell.out-of-range { opacity: 0.35; }
.course-name { font-weight: 600; color: var(--text-primary); }
.course-info { font-size: 11px; color: var(--text-secondary); margin-top: 2px; }
.course-weeks { font-size: 10px; color: var(--text-muted); margin-top: 2px; }
.week-type-tag {
  background: rgba(61,122,124,0.08);
  padding: 0 4px; border-radius: 3px; margin-left: 4px;
}
</style>
