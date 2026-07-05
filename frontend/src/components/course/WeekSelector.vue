<script setup>
import { useCourseStore } from '@/stores/course'

const store = useCourseStore()
</script>

<template>
  <div class="week-selector">
    <el-button :icon="'ArrowLeft'" circle size="small" :disabled="store.currentWeek <= 1" @click="store.setWeek(store.currentWeek - 1)" />
    <span class="week-label">第 {{ store.currentWeek }} 周</span>
    <el-button :icon="'ArrowRight'" circle size="small" :disabled="store.currentWeek >= store.maxWeek" @click="store.setWeek(store.currentWeek + 1)" />
    <span class="week-hint">
      <el-tag size="small" type="info">单周 ●</el-tag>
      <el-tag size="small">双周 ○</el-tag>
    </span>
  </div>
</template>

<style scoped>
.week-selector { display: flex; align-items: center; gap: 8px; }
.week-label { font-weight: 600; font-size: 15px; min-width: 70px; text-align: center; }
.week-hint { display: flex; gap: 4px; margin-left: 4px; }
</style>
