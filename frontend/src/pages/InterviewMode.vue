<template>
  <div class="interview-layout">
    <!-- 左侧：面试控制面板 -->
    <div class="interview-left">
      <!-- 面试配置 -->
      <div class="page-card" v-if="!session">
        <h3 style="margin-bottom: 16px">开始新面试</h3>
        <el-form label-position="top" size="default">
          <el-form-item label="选择简历">
            <el-select v-model="config.resumeId" placeholder="请选择简历" style="width: 100%" clearable>
              <el-option
                v-for="r in resumes"
                :key="r.id"
                :label="r.fileName + (r.isDefault ? ' (默认)' : '')"
                :value="r.id"
              />
            </el-select>
          </el-form-item>
          <el-form-item label="选择公司">
            <el-select v-model="config.companyId" placeholder="请选择公司" style="width: 100%" clearable>
              <el-option
                v-for="c in companies"
                :key="c.id"
                :label="c.companyName"
                :value="c.id"
              />
            </el-select>
          </el-form-item>
          <el-form-item label="面试岗位">
            <el-input v-model="config.jobTitle" placeholder="如：高级Java工程师" />
          </el-form-item>
          <el-form-item label="AI 模型">
            <el-select v-model="config.aiModel" style="width: 100%">
              <el-option label="GPT-4o-mini (推荐)" value="gpt-4o-mini" />
              <el-option label="DeepSeek-V3 (中文强)" value="deepseek-chat" />
              <el-option label="Groq Llama 3 (免费)" value="llama-3.3-70b-versatile" />
            </el-select>
          </el-form-item>
          <el-form-item label="语音识别">
            <el-select v-model="config.asrProvider" style="width: 100%">
              <el-option label="OpenAI Whisper" value="openai" />
              <el-option label="Groq Whisper (免费)" value="groq" />
            </el-select>
          </el-form-item>
          <el-button type="primary" style="width: 100%" :loading="starting" @click="startInterview">
            开始面试
          </el-button>
        </el-form>
      </div>

      <!-- 面试中的控制 -->
      <template v-if="session">
        <div class="page-card" style="text-align: center">
          <div style="font-size: 14px; color: var(--text-secondary); margin-bottom: 8px">面试进行中</div>
          <div style="font-size: 32px; font-weight: 700; font-variant-numeric: tabular-nums">
            {{ formatInterviewDuration }}
          </div>
        </div>

        <!-- 录音控制 -->
        <div class="page-card" style="text-align: center">
          <!-- 自动模式开关 -->
          <div style="display: flex; align-items: center; justify-content: center; margin-bottom: 12px; gap: 8px">
            <span style="font-size: 13px; color: var(--text-secondary)">自动识别</span>
            <el-switch
              v-model="autoMode"
              :disabled="sse.isStreaming.value"
              @change="onAutoModeChange"
            />
          </div>

          <div
            class="record-btn"
            :class="{ recording: recorder.isRecording.value, auto: autoMode && recorder.isRecording.value }"
            @click="toggleRecording"
          >
            <el-icon :size="36" :color="recorder.isRecording.value ? '#f56c6c' : '#409eff'">
              <Microphone />
            </el-icon>
          </div>

          <!-- 音量指示器 -->
          <div v-if="recorder.isRecording.value && autoMode" class="audio-level-bar">
            <div class="audio-level-fill" :style="{ width: Math.min(100, recorder.audioLevel.value / 1.5) + '%' }"></div>
          </div>

          <div style="margin-top: 12px; font-size: 13px; color: var(--text-secondary)">
            <template v-if="recorder.isRecording.value && autoMode">
              <template v-if="recorder.hasSpeechStarted.value">
                录音中 {{ recorder.formatDuration(recorder.duration.value) }}（说完自动识别）
              </template>
              <template v-else>
                等待说话中...
              </template>
            </template>
            <template v-else-if="recorder.isRecording.value">
              录音中 {{ recorder.formatDuration(recorder.duration.value) }}
              <br />点击停止并识别
            </template>
            <template v-else-if="transcribing">
              语音识别中...
            </template>
            <template v-else-if="autoMode && sse.isStreaming.value">
              AI 回答中，稍后自动继续录音...
            </template>
            <template v-else>
              {{ autoMode ? '自动模式已开启，点击开始' : '点击开始录音' }}
            </template>
          </div>
          <div v-if="recorder.error.value" style="color: var(--danger-color); margin-top: 8px; font-size: 13px">
            {{ recorder.error.value }}
          </div>
        </div>

        <!-- 屏幕共享 -->
        <div class="page-card">
          <div style="display: flex; align-items: center; justify-content: space-between; margin-bottom: 10px">
            <span style="font-size: 13px; color: var(--text-secondary)">屏幕共享</span>
            <el-button
              v-if="!screenCapture.isSharing.value"
              size="small"
              type="primary"
              plain
              @click="screenCapture.startCapture()"
            >
              <el-icon style="margin-right: 4px"><Monitor /></el-icon>
              共享屏幕
            </el-button>
            <div v-else style="display: flex; gap: 6px">
              <el-button
                size="small"
                type="success"
                :loading="analyzingScreenshot"
                @click="captureAndAnalyze"
              >
                截图识别
              </el-button>
              <el-button size="small" type="danger" plain @click="stopScreenShare">
                停止共享
              </el-button>
            </div>
          </div>

          <!-- 共享中的控制面板 -->
          <template v-if="screenCapture.isSharing.value">
            <!-- 屏幕预览 -->
            <div class="screen-preview">
              <video ref="screenVideoRef" autoplay muted playsinline></video>
            </div>

            <!-- 快捷键 & 定时截图 -->
            <div class="screen-controls">
              <!-- 快捷键设置 -->
              <div class="control-row">
                <span class="control-label">截图快捷键</span>
                <div
                  class="hotkey-input"
                  :class="{ recording: recordingHotkey }"
                  tabindex="0"
                  @click="startRecordHotkey"
                  @keydown.prevent="onHotkeyKeydown"
                  @blur="cancelRecordHotkey"
                >
                  <template v-if="recordingHotkey">
                    请按下快捷键...
                  </template>
                  <template v-else-if="screenshotHotkey">
                    {{ screenshotHotkey }}
                  </template>
                  <template v-else>
                    点击设置
                  </template>
                </div>
                <el-button v-if="screenshotHotkey" size="small" text type="danger" @click="clearHotkey">
                  清除
                </el-button>
              </div>

              <!-- 定时自动截图 -->
              <div class="control-row">
                <span class="control-label">定时截图</span>
                <el-switch v-model="autoCapture" @change="onAutoCaptureChange" />
                <el-input-number
                  v-if="autoCapture"
                  v-model="autoCaptureInterval"
                  :min="5"
                  :max="120"
                  :step="5"
                  size="small"
                  style="width: 100px; margin-left: 8px"
                  @change="restartAutoCapture"
                />
                <span v-if="autoCapture" style="font-size: 12px; color: var(--text-secondary); margin-left: 4px">秒</span>
              </div>
              <div v-if="autoCapture" style="font-size: 12px; color: var(--text-secondary); margin-top: 4px">
                下次截图：{{ autoCaptureCountdown }}秒后
              </div>
            </div>
          </template>

          <div v-if="screenCapture.error.value" style="color: var(--danger-color); font-size: 13px; margin-top: 6px">
            {{ screenCapture.error.value }}
          </div>
        </div>

        <!-- 识别结果 / 手动输入 -->
        <div class="page-card">
          <div style="font-size: 13px; color: var(--text-secondary); margin-bottom: 8px">
            识别结果 / 手动输入问题
            <span v-if="isTyping" class="typing-indicator">识别输出中...</span>
            <span v-if="analyzingScreenshot" class="typing-indicator">截图分析中...</span>
          </div>
          <el-input
            v-model="currentQuestion"
            type="textarea"
            :rows="3"
            :class="{ 'typing-textarea': isTyping }"
            placeholder="面试官的问题会显示在这里，也可以手动输入..."
          />
          <el-button
            type="primary"
            style="width: 100%; margin-top: 12px"
            :loading="sse.isStreaming.value"
            :disabled="!currentQuestion.trim()"
            @click="getAIAnswer"
          >
            获取 AI 回答
          </el-button>
        </div>

        <!-- 结束面试 -->
        <el-button type="danger" plain style="width: 100%" @click="endInterview">
          结束面试
        </el-button>
      </template>
    </div>

    <!-- 右侧：问答展示 -->
    <div class="interview-right">
      <div style="padding: 16px 20px; border-bottom: 1px solid var(--border-color); font-weight: 600">
        {{ session ? 'AI 回答建议' : '请先配置并开始面试' }}
      </div>
      <div class="qa-list" ref="qaListRef">
        <div v-if="qaList.length === 0" style="text-align: center; padding: 60px 0; color: var(--text-secondary)">
          <el-icon :size="48" style="margin-bottom: 12px"><ChatDotRound /></el-icon>
          <div>面试问答将在这里展示</div>
        </div>

        <div v-for="(item, index) in qaList" :key="index" class="qa-item">
          <div class="question">
            <span class="badge">Q{{ index + 1 }}</span>
            <span class="text">{{ item.question }}</span>
          </div>
          <div class="answer">
            <template v-if="item.answer">
              {{ item.answer }}
            </template>
            <template v-else-if="item.streaming">
              {{ sse.content.value }}<span class="streaming-cursor"></span>
            </template>
            <template v-else>
              <span style="color: var(--text-secondary)">正在生成回答...</span>
            </template>
          </div>
          <div class="meta" v-if="item.answer && !item.streaming">
            <span>{{ item.model }}</span>
            <span>{{ item.responseTimeMs }}ms</span>
            <span style="display: flex; gap: 4px">
              <el-button
                :type="item.feedback === 1 ? 'success' : 'default'"
                size="small"
                circle
                @click="submitFeedback(item, 1)"
              >
                <el-icon><Check /></el-icon>
              </el-button>
              <el-button
                :type="item.feedback === 0 ? 'danger' : 'default'"
                size="small"
                circle
                @click="submitFeedback(item, 0)"
              >
                <el-icon><Close /></el-icon>
              </el-button>
            </span>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, onMounted, onUnmounted, nextTick, watch } from 'vue'
import { useResumeStore } from '@/stores/resumeStore'
import { useCompanyStore } from '@/stores/companyStore'
import { interviewService } from '@/services/interviewService'
import { useAudioRecorder } from '@/composables/useAudioRecorder'
import { useScreenCapture } from '@/composables/useScreenCapture'
import { useSSE } from '@/composables/useSSE'
import { ElMessage, ElMessageBox } from 'element-plus'
import type { InterviewSession } from '@/types'

interface QAItem {
  question: string
  answer: string
  streaming: boolean
  model: string
  responseTimeMs: number
  questionId: number | null
  feedback: number | null
}

const resumeStore = useResumeStore()
const companyStore = useCompanyStore()
const recorder = useAudioRecorder()
const screenCapture = useScreenCapture()
const sse = useSSE()

const resumes = computed(() => resumeStore.resumes)
const companies = computed(() => companyStore.companies)

const session = ref<InterviewSession | null>(null)
const starting = ref(false)
const transcribing = ref(false)
const currentQuestion = ref('')
const qaList = ref<QAItem[]>([])
const qaListRef = ref<HTMLElement>()
const interviewDuration = ref(0)
const autoMode = ref(false)
const isTyping = ref(false) // 打字机效果进行中
const analyzingScreenshot = ref(false)
const screenVideoRef = ref<HTMLVideoElement | null>(null)

// 快捷键 & 定时截图
const screenshotHotkey = ref(localStorage.getItem('screenshot_hotkey') || '')
const recordingHotkey = ref(false)
const autoCapture = ref(false)
const autoCaptureInterval = ref(15) // 默认 15 秒
const autoCaptureCountdown = ref(0)

let durationTimer: number | null = null
let typewriterTimer: number | null = null
let autoCaptureTimer: number | null = null
let countdownTimer: number | null = null

const config = reactive({
  resumeId: undefined as number | undefined,
  companyId: undefined as number | undefined,
  jobTitle: '',
  aiModel: 'llama-3.3-70b-versatile',
  asrProvider: 'groq',
})

const formatInterviewDuration = computed(() => {
  const mins = Math.floor(interviewDuration.value / 60)
  const secs = interviewDuration.value % 60
  return `${mins.toString().padStart(2, '0')}:${secs.toString().padStart(2, '0')}`
})

// 自动滚动到底部
watch(
  () => [qaList.value.length, sse.content.value],
  () => {
    nextTick(() => {
      if (qaListRef.value) {
        qaListRef.value.scrollTop = qaListRef.value.scrollHeight
      }
    })
  }
)

// 绑定屏幕共享 video 元素
watch(screenVideoRef, (el) => {
  screenCapture.setVideoElement(el)
})

// ==================== 快捷键相关 ====================

/** 将 KeyboardEvent 转为可读的快捷键字符串 */
function formatKeyCombo(e: KeyboardEvent): string {
  const parts: string[] = []
  if (e.ctrlKey) parts.push('Ctrl')
  if (e.altKey) parts.push('Alt')
  if (e.shiftKey) parts.push('Shift')
  // 排除单独的修饰键
  if (!['Control', 'Alt', 'Shift', 'Meta'].includes(e.key)) {
    parts.push(e.key.length === 1 ? e.key.toUpperCase() : e.key)
  }
  return parts.join(' + ')
}

function startRecordHotkey() {
  recordingHotkey.value = true
}

function cancelRecordHotkey() {
  recordingHotkey.value = false
}

function onHotkeyKeydown(e: KeyboardEvent) {
  if (!recordingHotkey.value) return
  // 忽略单独按修饰键
  if (['Control', 'Alt', 'Shift', 'Meta'].includes(e.key)) return

  const combo = formatKeyCombo(e)
  screenshotHotkey.value = combo
  localStorage.setItem('screenshot_hotkey', combo)
  recordingHotkey.value = false
}

function clearHotkey() {
  screenshotHotkey.value = ''
  localStorage.removeItem('screenshot_hotkey')
}

/** 全局键盘监听：匹配快捷键触发截图 */
function globalKeydownHandler(e: KeyboardEvent) {
  if (!screenshotHotkey.value || !screenCapture.isSharing.value || !session.value) return
  if (analyzingScreenshot.value) return

  const combo = formatKeyCombo(e)
  if (combo === screenshotHotkey.value) {
    e.preventDefault()
    e.stopPropagation()
    captureAndAnalyze()
  }
}

// ==================== 定时自动截图 ====================

function onAutoCaptureChange(val: boolean) {
  if (val) {
    startAutoCapture()
  } else {
    stopAutoCapture()
  }
}

function startAutoCapture() {
  stopAutoCapture()
  autoCaptureCountdown.value = autoCaptureInterval.value

  countdownTimer = window.setInterval(() => {
    autoCaptureCountdown.value--
    if (autoCaptureCountdown.value <= 0) {
      autoCaptureCountdown.value = autoCaptureInterval.value
    }
  }, 1000)

  autoCaptureTimer = window.setInterval(() => {
    if (screenCapture.isSharing.value && session.value && !analyzingScreenshot.value) {
      captureAndAnalyze()
    }
  }, autoCaptureInterval.value * 1000)
}

function stopAutoCapture() {
  if (autoCaptureTimer) {
    clearInterval(autoCaptureTimer)
    autoCaptureTimer = null
  }
  if (countdownTimer) {
    clearInterval(countdownTimer)
    countdownTimer = null
  }
  autoCaptureCountdown.value = 0
}

function restartAutoCapture() {
  if (autoCapture.value) {
    startAutoCapture()
  }
}

function stopScreenShare() {
  autoCapture.value = false
  stopAutoCapture()
  screenCapture.stopCapture()
}

// ==================== 生命周期 ====================

onMounted(async () => {
  document.addEventListener('keydown', globalKeydownHandler)
  await Promise.all([resumeStore.fetchResumes(), companyStore.fetchCompanies()])
  const defaultResume = resumeStore.getDefaultResume()
  if (defaultResume) {
    config.resumeId = defaultResume.id
  }
})

onUnmounted(() => {
  document.removeEventListener('keydown', globalKeydownHandler)
  if (durationTimer) clearInterval(durationTimer)
  if (typewriterTimer) clearInterval(typewriterTimer)
  stopAutoCapture()
  sse.stopStream()
  recorder.cleanup()
  screenCapture.cleanup()
})

async function startInterview() {
  starting.value = true
  try {
    const res = await interviewService.createSession({
      resumeId: config.resumeId,
      companyId: config.companyId,
      jobTitle: config.jobTitle || undefined,
      aiModel: config.aiModel,
      asrProvider: config.asrProvider,
    })
    session.value = res.data.data
    interviewDuration.value = 0
    qaList.value = []
    durationTimer = window.setInterval(() => {
      interviewDuration.value++
    }, 1000)
    ElMessage.success('面试开始，祝你好运！')
  } catch {
    // 错误已处理
  } finally {
    starting.value = false
  }
}

function onAutoModeChange(val: boolean) {
  if (!val) {
    // 关闭自动模式时，如果正在录音则停止
    if (recorder.isRecording.value) {
      recorder.stopRecording().catch(() => {})
    }
  }
}

async function toggleRecording() {
  if (recorder.isRecording.value) {
    // 手动停止录音 → 识别
    try {
      const blob = await recorder.stopRecording()
      await transcribeAndProcess(blob)
    } catch {
      ElMessage.error('语音识别失败')
    }
  } else {
    // 开始录音
    try {
      if (autoMode.value) {
        // 自动模式：传入回调，静音时自动触发
        await recorder.startRecording(async (blob: Blob) => {
          await transcribeAndProcess(blob)
        })
      } else {
        await recorder.startRecording()
      }
    } catch {
      // 错误已在 composable 中处理
    }
  }
}

/** 打字机效果：逐字显示文本 */
function typewriterEffect(text: string): Promise<void> {
  return new Promise((resolve) => {
    // 清除可能存在的上一次打字动画
    if (typewriterTimer) {
      clearInterval(typewriterTimer)
      typewriterTimer = null
    }

    currentQuestion.value = ''
    isTyping.value = true
    let index = 0
    // 根据文本长度动态调整速度：短文本慢一点，长文本快一点
    const interval = Math.max(15, Math.min(50, 1000 / text.length))

    typewriterTimer = window.setInterval(() => {
      if (index < text.length) {
        // 每次追加 1-3 个字符，让长文本显示更快
        const step = text.length > 50 ? 3 : text.length > 20 ? 2 : 1
        currentQuestion.value += text.slice(index, index + step)
        index += step
      } else {
        clearInterval(typewriterTimer!)
        typewriterTimer = null
        currentQuestion.value = text // 确保完整
        isTyping.value = false
        resolve()
      }
    }, interval)
  })
}

async function transcribeAndProcess(blob: Blob) {
  transcribing.value = true
  try {
    const file = new File([blob], 'audio.webm', { type: blob.type })
    const res = await interviewService.transcribe(file, 'zh', config.asrProvider)
    const text = res.data.data.text
    if (text && text.trim()) {
      transcribing.value = false
      // 打字机效果显示识别结果
      await typewriterEffect(text.trim())
      // 自动模式下，识别到内容后自动获取 AI 回答
      if (autoMode.value) {
        await getAIAnswer()
        // AI 回答完成后，自动继续录音
        if (autoMode.value && session.value) {
          try {
            await recorder.startRecording(async (b: Blob) => {
              await transcribeAndProcess(b)
            })
          } catch {
            // 忽略
          }
        }
      }
    } else {
      ElMessage.warning('未识别到语音内容，请重试')
      // 自动模式下，没识别到也继续录音
      if (autoMode.value && session.value) {
        try {
          await recorder.startRecording(async (b: Blob) => {
            await transcribeAndProcess(b)
          })
        } catch {
          // 忽略
        }
      }
    }
  } catch {
    ElMessage.error('语音识别失败')
    // 自动模式下出错也继续
    if (autoMode.value && session.value) {
      try {
        await recorder.startRecording(async (b: Blob) => {
          await transcribeAndProcess(b)
        })
      } catch {
        // 忽略
      }
    }
  } finally {
    transcribing.value = false
  }
}

async function getAIAnswer() {
  if (!session.value || !currentQuestion.value.trim()) return

  const question = currentQuestion.value.trim()
  currentQuestion.value = ''

  // 创建 QA 条目
  const qaItem: QAItem = {
    question,
    answer: '',
    streaming: true,
    model: config.aiModel,
    responseTimeMs: 0,
    questionId: null,
    feedback: null,
  }
  qaList.value.push(qaItem)

  sse.reset()

  const baseUrl = import.meta.env.VITE_API_BASE_URL || '/api/v1'
  await sse.startStream(`${baseUrl}/interviews/ask/stream`, {
    sessionId: session.value.id,
    question,
    resumeId: config.resumeId,
    companyId: config.companyId,
    jobTitle: config.jobTitle || undefined,
    aiModel: config.aiModel,
  })

  // 流式结束，更新条目
  qaItem.answer = sse.content.value
  qaItem.streaming = false
  qaItem.questionId = sse.questionId.value
  qaItem.responseTimeMs = sse.responseTimeMs.value || 0

  if (sse.error.value) {
    ElMessage.error(sse.error.value)
  }
}

async function captureAndAnalyze() {
  if (!screenCapture.isSharing.value) {
    ElMessage.warning('请先开始屏幕共享')
    return
  }

  analyzingScreenshot.value = true
  try {
    const blob = await screenCapture.takeScreenshot()
    if (!blob) {
      ElMessage.error('截图失败')
      return
    }

    const res = await interviewService.analyzeScreenshot(blob)
    const text = res.data.data.text
    if (text && text.trim()) {
      // 打字机效果显示识别结果
      await typewriterEffect(text.trim())
    } else {
      ElMessage.warning('未能从截图中识别到文字内容')
    }
  } catch {
    ElMessage.error('截图分析失败')
  } finally {
    analyzingScreenshot.value = false
  }
}

async function submitFeedback(item: QAItem, feedback: number) {
  if (!item.questionId) return
  try {
    await interviewService.submitFeedback(item.questionId, feedback)
    item.feedback = feedback
  } catch {
    // 忽略
  }
}

async function endInterview() {
  try {
    await ElMessageBox.confirm('确定要结束本次面试吗？', '结束面试', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
    })
  } catch {
    return
  }

  if (session.value) {
    try {
      await interviewService.completeSession(session.value.id, interviewDuration.value)
    } catch {
      // 忽略
    }
  }

  if (durationTimer) {
    clearInterval(durationTimer)
    durationTimer = null
  }
  autoMode.value = false
  autoCapture.value = false
  stopAutoCapture()
  recorder.cleanup()
  screenCapture.cleanup()
  session.value = null
  qaList.value = []
  interviewDuration.value = 0
  ElMessage.success('面试已结束')
}
</script>
