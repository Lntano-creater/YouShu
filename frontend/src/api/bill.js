import http from './index'

/**
 * 记账 API（Phase 1.5 实现）
 */
export function getBills(params) {
  return http.get('/bills', { params })
}

export function createBill(data) {
  return http.post('/bills', data)
}

export function updateBill(id, data) {
  return http.put(`/bills/${id}`, data)
}

export function deleteBill(id) {
  return http.delete(`/bills/${id}`)
}

export function getBillStats(params) {
  return http.get('/bills/stats', { params })
}

export function getCategories() {
  return http.get('/categories')
}

export function createCategory(data) {
  return http.post('/categories', data)
}

export function deleteCategory(id) {
  return http.delete(`/categories/${id}`)
}
