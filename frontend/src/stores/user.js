import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import http from '@/api'

export const useUserStore = defineStore('user', () => {
  const token = ref(localStorage.getItem('token') || '')
  const username = ref(localStorage.getItem('username') || '')
  const userId = ref(null)

  const isLoggedIn = computed(() => !!token.value)

  async function login(credentials) {
    const res = await http.post('/auth/login', credentials)
    const { token: jwtToken, username: uname, userId: uid } = res.data
    token.value = jwtToken
    username.value = uname
    userId.value = uid
    localStorage.setItem('token', jwtToken)
    localStorage.setItem('username', uname)
    return res
  }

  async function register(data) {
    return http.post('/auth/register', data)
  }

  function logout() {
    token.value = ''
    username.value = ''
    userId.value = null
    localStorage.removeItem('token')
    localStorage.removeItem('username')
  }

  return { token, username, userId, isLoggedIn, login, register, logout }
})
