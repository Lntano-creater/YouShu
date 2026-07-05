import http from './index'

/**
 * 用户认证 API
 */
export function login(data) {
  return http.post('/auth/login', data)
}

export function register(data) {
  return http.post('/auth/register', data)
}

export function validateInvite(code) {
  return http.get(`/invites/validate/${code}`)
}
