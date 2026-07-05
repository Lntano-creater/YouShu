import http from './index'

/**
 * 节次设置 API
 */
export function getPeriodSettings(semester) {
  return http.get('/period-settings', { params: { semester } })
}

export function updatePeriodSettings(data) {
  return http.put('/period-settings', data)
}

export function resetPeriodSettings(semester) {
  return http.post('/period-settings/reset', null, { params: { semester } })
}
