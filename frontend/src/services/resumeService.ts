import http from '@/utils/http'
import type { ApiResponse, Resume } from '@/types'

export const resumeService = {
  upload(file: File, isDefault = false) {
    const formData = new FormData()
    formData.append('file', file)
    formData.append('isDefault', String(isDefault))
    return http.post<ApiResponse<Resume>>('/resumes/upload', formData, {
      headers: { 'Content-Type': 'multipart/form-data' },
    })
  },

  getList() {
    return http.get<ApiResponse<Resume[]>>('/resumes')
  },

  getDetail(id: number) {
    return http.get<ApiResponse<Resume>>(`/resumes/${id}`)
  },

  setDefault(id: number) {
    return http.put<ApiResponse<void>>(`/resumes/${id}/default`)
  },

  delete(id: number) {
    return http.delete<ApiResponse<void>>(`/resumes/${id}`)
  },
}
