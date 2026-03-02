import { ref } from 'vue'
import type { SSEEvent } from '@/types'

export function useSSE() {
  const content = ref('')
  const isStreaming = ref(false)
  const error = ref<string | null>(null)
  const questionId = ref<number | null>(null)
  const responseTimeMs = ref<number | null>(null)

  let abortController: AbortController | null = null

  async function startStream(url: string, body: object) {
    content.value = ''
    error.value = null
    isStreaming.value = true
    questionId.value = null
    responseTimeMs.value = null

    abortController = new AbortController()
    const token = localStorage.getItem('token')

    try {
      const response = await fetch(url, {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
          Authorization: `Bearer ${token}`,
        },
        body: JSON.stringify(body),
        signal: abortController.signal,
      })

      if (!response.ok) {
        throw new Error(`HTTP ${response.status}`)
      }

      const reader = response.body?.getReader()
      if (!reader) {
        throw new Error('无法读取响应流')
      }

      const decoder = new TextDecoder()
      let buffer = '' // 缓冲区处理跨块的不完整行

      while (true) {
        const { done, value } = await reader.read()
        if (done) break

        buffer += decoder.decode(value, { stream: true })

        // 按换行符分割，保留最后一个可能不完整的行在缓冲区
        const lines = buffer.split('\n')
        buffer = lines.pop() || '' // 最后一段可能不完整，留在缓冲区

        for (const line of lines) {
          const trimmed = line.trim()
          if (!trimmed || !trimmed.startsWith('data:')) continue

          const data = trimmed.slice(5).trim()
          if (!data) continue

          try {
            const event: SSEEvent = JSON.parse(data)

            if (event.type === 'start') {
              questionId.value = event.questionId || null
            } else if (event.type === 'content') {
              content.value += event.text || ''
            } else if (event.type === 'done') {
              responseTimeMs.value = event.responseTimeMs || null
            } else if (event.type === 'error') {
              error.value = event.error || 'AI 服务出错'
            }
          } catch {
            // 忽略解析错误
          }
        }
      }

      // 处理缓冲区中剩余的数据
      if (buffer.trim()) {
        const trimmed = buffer.trim()
        if (trimmed.startsWith('data:')) {
          const data = trimmed.slice(5).trim()
          if (data) {
            try {
              const event: SSEEvent = JSON.parse(data)
              if (event.type === 'content') {
                content.value += event.text || ''
              } else if (event.type === 'done') {
                responseTimeMs.value = event.responseTimeMs || null
              } else if (event.type === 'error') {
                error.value = event.error || 'AI 服务出错'
              }
            } catch {
              // 忽略
            }
          }
        }
      }
    } catch (e: any) {
      if (e.name !== 'AbortError') {
        error.value = e.message || '流式请求失败'
      }
    } finally {
      isStreaming.value = false
      abortController = null
    }
  }

  function stopStream() {
    if (abortController) {
      abortController.abort()
      abortController = null
    }
    isStreaming.value = false
  }

  function reset() {
    content.value = ''
    error.value = null
    questionId.value = null
    responseTimeMs.value = null
  }

  return {
    content,
    isStreaming,
    error,
    questionId,
    responseTimeMs,
    startStream,
    stopStream,
    reset,
  }
}
