import http from './index'

/**
 * 课程 API
 */
export function getCourses(params) {
  return http.get('/courses', { params })
}

export function getCourse(id) {
  return http.get(`/courses/${id}`)
}

export function createCourse(data) {
  return http.post('/courses', data)
}

export function updateCourse(id, data) {
  return http.put(`/courses/${id}`, data)
}

export function deleteCourse(id) {
  return http.delete(`/courses/${id}`)
}

export function batchDeleteCourses(ids) {
  return http.delete('/courses/batch', { data: { ids } })
}

export function getTodayCourses() {
  return http.get('/courses/today')
}
