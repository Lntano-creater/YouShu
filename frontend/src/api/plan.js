import http from './index'

/**
 * 计划 API
 */
export function getPlans() {
  return http.get('/plans')
}

export function getPlan(id) {
  return http.get(`/plans/${id}`)
}

export function createPlan(data) {
  return http.post('/plans', data)
}

export function updatePlan(id, data) {
  return http.put(`/plans/${id}`, data)
}

export function deletePlan(id) {
  return http.delete(`/plans/${id}`)
}

export function updatePlanStatus(id, status) {
  return http.patch(`/plans/${id}/status`, { status })
}

export function archivePlan(id) {
  return http.patch(`/plans/${id}/archive`)
}

export function archiveAllDone() {
  return http.patch('/plans/archive-all')
}

export function unarchivePlan(id) {
  return http.patch(`/plans/${id}/unarchive`)
}

export function getArchivedPlans(params) {
  return http.get('/plans/archived', { params })
}

export function addSubTask(planId, title) {
  return http.post(`/plans/${planId}/subtasks`, { title })
}

export function toggleSubTask(id) {
  return http.patch(`/subtasks/${id}/toggle`)
}

export function updateSubTask(id, title) {
  return http.put(`/subtasks/${id}`, { title })
}

export function deleteSubTask(id) {
  return http.delete(`/subtasks/${id}`)
}
