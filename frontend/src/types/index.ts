/** 通用 API 响应 */
export interface ApiResponse<T = any> {
  code: number
  message: string
  data: T
  timestamp: number
}

/** 分页响应 */
export interface PageResponse<T> {
  total: number
  page: number
  pageSize: number
  records: T[]
}

/** 用户信息 */
export interface User {
  id: number
  username: string
  email: string
  fullName: string | null
  avatarUrl: string | null
  preferredAiModel: string
  preferredAsrProvider: string
  openaiApiKey: string | null
  openaiBaseUrl: string | null
  deepseekApiKey: string | null
  deepseekBaseUrl: string | null
  groqApiKey: string | null
  groqBaseUrl: string | null
  createdAt: string
}

/** 登录响应 */
export interface LoginResponse {
  token: string
  tokenType: string
  expiresIn: number
  user: User
}

/** 简历信息 */
export interface Resume {
  id: number
  fileName: string
  fileSize: number
  parsedContent?: string
  isDefault: boolean
  createdAt: string
}

/** 公司信息 */
export interface Company {
  id: number
  companyName: string
  companyInfo?: string
  industry: string
  website?: string
  createdAt: string
}

/** 公司请求 */
export interface CompanyRequest {
  companyName: string
  companyInfo?: string
  industry?: string
  website?: string
}

/** 面试会话 */
export interface InterviewSession {
  id: number
  resumeId: number | null
  companyId: number | null
  companyName?: string
  jobTitle?: string
  jobDescription?: string
  aiModel: string
  asrProvider: string
  sessionStatus: 'ongoing' | 'completed' | 'paused'
  durationSeconds: number
  notes?: string
  questionCount?: number
  questions?: InterviewQuestion[]
  createdAt: string
}

/** 问答记录 */
export interface InterviewQuestion {
  id: number
  sessionId: number
  questionText: string
  questionSource: 'recognized' | 'manual'
  aiAnswerText: string
  aiModelUsed: string
  responseTimeMs: number
  userFeedback: number | null
  createdAt: string
}

/** 创建会话请求 */
export interface CreateSessionRequest {
  resumeId?: number
  companyId?: number
  jobTitle?: string
  jobDescription?: string
  aiModel?: string
  asrProvider?: string
}

/** AI 回答请求 */
export interface AskQuestionRequest {
  sessionId: number
  question: string
  resumeId?: number
  companyId?: number
  jobTitle?: string
  aiModel?: string
}

/** AI 回答响应 */
export interface AskQuestionResponse {
  answer: string
  aiModel: string
  responseTimeMs: number
  questionId: number
}

/** 语音识别结果 */
export interface TranscribeResponse {
  text: string
  language: string
  duration: number
}

/** SSE 事件 */
export interface SSEEvent {
  type: 'start' | 'content' | 'done' | 'error'
  text?: string
  questionId?: number
  responseTimeMs?: number
  error?: string
}
