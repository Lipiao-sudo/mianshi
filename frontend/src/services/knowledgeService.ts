import http from '@/utils/http'
import type { ApiResponse, PageResponse } from '@/types'

export interface KnowledgeItem {
  id: number
  questionId: number | null
  sessionId: number | null
  questionText: string
  answerText: string | null
  sessionNumber: string
  questionIndex: number
  notes: string | null
  createdAt: string
}

export const knowledgeService = {
  add(questionId: number) {
    return http.post<ApiResponse<KnowledgeItem>>('/knowledge', { questionId })
  },

  batchAdd(questionIds: number[]) {
    return http.post<ApiResponse<KnowledgeItem[]>>('/knowledge/batch', { questionIds })
  },

  getList(page = 1, pageSize = 20) {
    return http.get<ApiResponse<PageResponse<KnowledgeItem>>>('/knowledge', {
      params: { page, pageSize },
    })
  },

  remove(id: number) {
    return http.delete<ApiResponse<void>>(`/knowledge/${id}`)
  },
}
