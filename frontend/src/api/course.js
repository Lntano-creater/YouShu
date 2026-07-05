import http from './index'

/**
 * 课程 API（Phase 1.3 实现）
 */
export function getCourses(params) {
  return http.get('/courses', { params })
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
