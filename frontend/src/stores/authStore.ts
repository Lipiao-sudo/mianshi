import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import type { User } from '@/types'
import { authService } from '@/services/authService'

export const useAuthStore = defineStore('auth', () => {
  const token = ref<string | null>(localStorage.getItem('token'))
  const user = ref<User | null>(JSON.parse(localStorage.getItem('user') || 'null'))

  const isLoggedIn = computed(() => !!token.value)

  async function login(username: string, password: string) {
    const res = await authService.login(username, password)
    const data = res.data.data
    token.value = data.token
    user.value = data.user
    localStorage.setItem('token', data.token)
    localStorage.setItem('user', JSON.stringify(data.user))
  }

  async function register(data: { username: string; email: string; password: string; fullName?: string }) {
    await authService.register(data)
  }

  async function fetchCurrentUser() {
    const res = await authService.getCurrentUser()
    user.value = res.data.data
    localStorage.setItem('user', JSON.stringify(res.data.data))
  }

  async function updateProfile(data: Partial<User>) {
    const res = await authService.updateProfile(data)
    user.value = res.data.data
    localStorage.setItem('user', JSON.stringify(res.data.data))
  }

  function logout() {
    token.value = null
    user.value = null
    localStorage.removeItem('token')
    localStorage.removeItem('user')
  }

  return {
    token,
    user,
    isLoggedIn,
    login,
    register,
    fetchCurrentUser,
    updateProfile,
    logout,
  }
})
