import http from './index'

/**
 * 计划 API（Phase 1.4 实现）
 */
export function getPlans(params) {
  return http.get('/plans', { params })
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
