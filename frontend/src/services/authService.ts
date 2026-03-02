import http from '@/utils/http'
import type { ApiResponse, User, LoginResponse } from '@/types'

export const authService = {
  login(username: string, password: string) {
    return http.post<ApiResponse<LoginResponse>>('/auth/login', { username, password })
  },

  register(data: { username: string; email: string; password: string; fullName?: string }) {
    return http.post<ApiResponse<User>>('/auth/register', data)
  },

  getCurrentUser() {
    return http.get<ApiResponse<User>>('/auth/me')
  },

  updateProfile(data: Partial<User>) {
    return http.put<ApiResponse<User>>('/auth/profile', data)
  },

  changePassword(oldPassword: string, newPassword: string) {
    return http.put<ApiResponse<void>>('/auth/password', { oldPassword, newPassword })
  },
}
