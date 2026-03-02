import http from '@/utils/http'
import type {
  ApiResponse,
  PageResponse,
  InterviewSession,
  CreateSessionRequest,
  AskQuestionRequest,
  AskQuestionResponse,
  TranscribeResponse,
} from '@/types'

export const interviewService = {
  createSession(data: CreateSessionRequest) {
    return http.post<ApiResponse<InterviewSession>>('/interviews/sessions', data)
  },

  completeSession(id: number, durationSeconds?: number, notes?: string) {
    return http.put<ApiResponse<InterviewSession>>(`/interviews/sessions/${id}/complete`, {
      durationSeconds,
      notes,
    })
  },

  getSessionList(page = 1, pageSize = 10) {
    return http.get<ApiResponse<PageResponse<InterviewSession>>>('/interviews/sessions', {
      params: { page, pageSize },
    })
  },

  getSessionDetail(id: number) {
    return http.get<ApiResponse<InterviewSession>>(`/interviews/sessions/${id}`)
  },

  transcribe(audioFile: File, language = 'zh', provider = 'openai') {
    const formData = new FormData()
    formData.append('audio', audioFile)
    formData.append('language', language)
    formData.append('provider', provider)
    return http.post<ApiResponse<TranscribeResponse>>('/interviews/transcribe', formData, {
      headers: { 'Content-Type': 'multipart/form-data' },
      timeout: 60000,
    })
  },

  askQuestion(data: AskQuestionRequest) {
    return http.post<ApiResponse<AskQuestionResponse>>('/interviews/ask', data)
  },

  submitFeedback(questionId: number, feedback: number) {
    return http.post<ApiResponse<void>>(`/interviews/questions/${questionId}/feedback`, {
      feedback,
    })
  },

  deleteSession(id: number) {
    return http.delete<ApiResponse<void>>(`/interviews/sessions/${id}`)
  },

  analyzeScreenshot(imageBlob: Blob) {
    const formData = new FormData()
    formData.append('image', imageBlob, 'screenshot.png')
    return http.post<ApiResponse<{ text: string }>>('/interviews/analyze-screenshot', formData, {
      headers: { 'Content-Type': 'multipart/form-data' },
      timeout: 30000,
    })
  },
}
