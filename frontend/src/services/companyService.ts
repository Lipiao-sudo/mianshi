import http from '@/utils/http'
import type { ApiResponse, Company, CompanyRequest } from '@/types'

export const companyService = {
  create(data: CompanyRequest) {
    return http.post<ApiResponse<Company>>('/companies', data)
  },

  getList() {
    return http.get<ApiResponse<Company[]>>('/companies')
  },

  getDetail(id: number) {
    return http.get<ApiResponse<Company>>(`/companies/${id}`)
  },

  update(id: number, data: CompanyRequest) {
    return http.put<ApiResponse<Company>>(`/companies/${id}`, data)
  },

  delete(id: number) {
    return http.delete<ApiResponse<void>>(`/companies/${id}`)
  },
}
