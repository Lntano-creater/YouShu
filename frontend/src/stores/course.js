import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { getCourses, createCourse, updateCourse, deleteCourse, batchDeleteCourses, getTodayCourses } from '@/api/course'
import { getPeriodSettings, updatePeriodSettings, resetPeriodSettings } from '@/api/period-setting'

export const useCourseStore = defineStore('course', () => {
  // ===== 状态 =====
  const courses = ref([])
  const periodSettings = ref([])
  const currentSemester = ref(computeCurrentSemester())
  const currentWeek = ref(1)
  const activeView = ref('grid') // 'grid' | 'list'
  const loading = ref(false)

  // ===== 计算属性 =====
  const maxWeek = computed(() => Math.max(...courses.value.map(c => c.weekEnd), 16))

  // ===== 学期自动计算 =====
  function computeCurrentSemester() {
    const now = new Date()
    const year = now.getFullYear()
    const month = now.getMonth() + 1
    if (month >= 8) {
      return `${year}-${year + 1}-1`
    } else {
      return `${year - 1}-${year}-2`
    }
  }

  // ===== 课程操作 =====
  async function fetchCourses(keyword = '') {
    loading.value = true
    try {
      const params = { semester: currentSemester.value, pageSize: 100 }
      if (keyword) params.keyword = keyword
      const res = await getCourses(params)
      courses.value = res.data.records || []
      return res
    } finally {
      loading.value = false
    }
  }

  async function addCourse(data) {
    const res = await createCourse(data)
    if (res.data?.conflicts?.length > 0) {
      return { conflicts: res.data.conflicts }
    }
    await fetchCourses()
    return { success: true }
  }

  async function editCourse(id, data) {
    const res = await updateCourse(id, data)
    if (res.data?.conflicts?.length > 0) {
      return { conflicts: res.data.conflicts }
    }
    await fetchCourses()
    return { success: true }
  }

  async function removeCourse(id) {
    await deleteCourse(id)
    await fetchCourses()
  }

  async function batchRemoveCourses(ids) {
    await batchDeleteCourses(ids)
    await fetchCourses()
  }

  // ===== 节次操作 =====
  async function fetchPeriodSettings() {
    const res = await getPeriodSettings(currentSemester.value)
    periodSettings.value = res.data || []
    return res
  }

  async function savePeriodSettings(data) {
    const res = await updatePeriodSettings({
      semester: currentSemester.value,
      periods: data,
    })
    periodSettings.value = res.data || []
    return res
  }

  async function resetToDefault() {
    const res = await resetPeriodSettings(currentSemester.value)
    periodSettings.value = res.data || []
    return res
  }

  // ===== 视图切换 =====
  function setView(view) {
    activeView.value = view
  }

  function setSemester(semester) {
    currentSemester.value = semester
    fetchCourses()
    fetchPeriodSettings()
  }

  function setWeek(week) {
    currentWeek.value = week
  }

  return {
    courses, periodSettings, currentSemester, currentWeek, activeView, loading, maxWeek,
    fetchCourses, addCourse, editCourse, removeCourse, batchRemoveCourses,
    fetchPeriodSettings, savePeriodSettings, resetToDefault,
    setView, setSemester, setWeek,
  }
})
