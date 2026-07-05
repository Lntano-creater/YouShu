import http from './index'

// ===== 账单 =====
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

// ===== 分类 =====
export function getCategories() {
  return http.get('/categories')
}

export function createCategory(data) {
  return http.post('/categories', data)
}

export function updateCategory(id, data) {
  return http.put(`/categories/${id}`, data)
}

export function deleteCategory(id) {
  return http.delete(`/categories/${id}`)
}

// ===== 固定支出 =====
export function getFixedExpenses() {
  return http.get('/fixed-expenses')
}

export function createFixedExpense(data) {
  return http.post('/fixed-expenses', data)
}

export function updateFixedExpense(id, data) {
  return http.put(`/fixed-expenses/${id}`, data)
}

export function toggleFixedExpense(id) {
  return http.patch(`/fixed-expenses/${id}/toggle`)
}

export function deleteFixedExpense(id) {
  return http.delete(`/fixed-expenses/${id}`)
}

// ===== 快速记账模板 =====
export function getBillTemplates() {
  return http.get('/bill-templates')
}

export function createBillTemplate(data) {
  return http.post('/bill-templates', data)
}

export function deleteBillTemplate(id) {
  return http.delete(`/bill-templates/${id}`)
}
