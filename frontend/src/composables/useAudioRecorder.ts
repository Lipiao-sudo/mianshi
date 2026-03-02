import { ref } from 'vue'

export interface AudioRecorderOptions {
  /** 静音检测阈值（0-255），低于此值视为静音，默认 25 */
  silenceThreshold?: number
  /** 静音持续多久后自动停止（毫秒），默认 2500 */
  silenceDuration?: number
  /** 开始说话的阈值，需要高于此值才算开始说话，默认 35 */
  speechThreshold?: number
  /** 最短说话持续时间（毫秒），低于此时长视为噪音丢弃，默认 1000 */
  minSpeechDuration?: number
}

export function useAudioRecorder(options: AudioRecorderOptions = {}) {
  const {
    silenceThreshold = 25,
    silenceDuration = 2500,
    speechThreshold = 35,
    minSpeechDuration = 1000,
  } = options

  const isRecording = ref(false)
  const audioBlob = ref<Blob | null>(null)
  const duration = ref(0)
  const error = ref<string | null>(null)
  const audioLevel = ref(0) // 当前音量等级 0-255
  const hasSpeechStarted = ref(false) // 是否检测到说话

  let mediaRecorder: MediaRecorder | null = null
  let audioChunks: Blob[] = []
  let startTime = 0
  let timerInterval: number | null = null

  // VAD 相关
  let audioContext: AudioContext | null = null
  let analyser: AnalyserNode | null = null
  let vadInterval: number | null = null
  let silenceStart: number | null = null
  let speechStartTime: number | null = null // 说话开始的时间
  let speechConfirmCounter = 0 // 连续高于阈值的采样次数
  let onAutoStopCallback: ((blob: Blob) => void) | null = null
  const SPEECH_CONFIRM_NEEDED = 5 // 需要连续 5 次（500ms）高于阈值才确认开始说话

  async function startRecording(onAutoStop?: (blob: Blob) => void) {
    error.value = null
    audioChunks = []
    duration.value = 0
    hasSpeechStarted.value = false
    silenceStart = null
    speechStartTime = null
    speechConfirmCounter = 0
    onAutoStopCallback = onAutoStop || null

    try {
      const stream = await navigator.mediaDevices.getUserMedia({ audio: true })

      // 设置音频分析（用于 VAD）
      audioContext = new AudioContext()
      const source = audioContext.createMediaStreamSource(stream)
      analyser = audioContext.createAnalyser()
      analyser.fftSize = 512
      analyser.smoothingTimeConstant = 0.3
      source.connect(analyser)

      // 优先使用 webm
      const mimeType = MediaRecorder.isTypeSupported('audio/webm')
        ? 'audio/webm'
        : 'audio/mp4'

      mediaRecorder = new MediaRecorder(stream, { mimeType })

      mediaRecorder.ondataavailable = (e) => {
        if (e.data.size > 0) {
          audioChunks.push(e.data)
        }
      }

      mediaRecorder.start(100)
      isRecording.value = true
      startTime = Date.now()

      // 计时器
      timerInterval = window.setInterval(() => {
        duration.value = Math.floor((Date.now() - startTime) / 1000)
      }, 1000)

      // 启动 VAD 检测
      if (onAutoStop) {
        startVAD()
      }
    } catch (e: any) {
      if (e.name === 'NotAllowedError') {
        error.value = '请允许使用麦克风'
      } else if (e.name === 'NotFoundError') {
        error.value = '未检测到麦克风设备'
      } else {
        error.value = '录音启动失败'
      }
      throw e
    }
  }

  function startVAD() {
    if (!analyser) return

    const dataArray = new Uint8Array(analyser.frequencyBinCount)

    vadInterval = window.setInterval(() => {
      if (!analyser) return

      analyser.getByteFrequencyData(dataArray)

      // 计算平均音量
      let sum = 0
      for (let i = 0; i < dataArray.length; i++) {
        sum += dataArray[i]
      }
      const average = sum / dataArray.length
      audioLevel.value = Math.round(average)

      // 检测是否开始说话（需要连续多次高于阈值，防止瞬间噪音误触发）
      if (!hasSpeechStarted.value) {
        if (average > speechThreshold) {
          speechConfirmCounter++
          if (speechConfirmCounter >= SPEECH_CONFIRM_NEEDED) {
            hasSpeechStarted.value = true
            speechStartTime = Date.now()
            silenceStart = null
          }
        } else {
          // 没连续达标，重置计数
          speechConfirmCounter = 0
        }
      }

      // 只有确认开始说话后，才检测静音
      if (hasSpeechStarted.value) {
        if (average < silenceThreshold) {
          // 当前是静音
          if (silenceStart === null) {
            silenceStart = Date.now()
          } else if (Date.now() - silenceStart > silenceDuration) {
            // 静音持续超过阈值，检查说话是否足够长
            const speechDuration = speechStartTime ? Date.now() - speechStartTime : 0
            if (speechDuration >= minSpeechDuration) {
              // 说话时间足够，自动停止并发送识别
              autoStop()
            } else {
              // 说话时间太短（可能是噪音），重置状态继续等待
              hasSpeechStarted.value = false
              speechConfirmCounter = 0
              speechStartTime = null
              silenceStart = null
            }
          }
        } else {
          // 有声音，重置静音计时
          silenceStart = null
        }
      }
    }, 100)
  }

  function stopVAD() {
    if (vadInterval) {
      clearInterval(vadInterval)
      vadInterval = null
    }
    if (audioContext) {
      audioContext.close().catch(() => {})
      audioContext = null
    }
    analyser = null
    audioLevel.value = 0
    hasSpeechStarted.value = false
    silenceStart = null
    speechStartTime = null
    speechConfirmCounter = 0
  }

  async function autoStop() {
    if (!mediaRecorder || mediaRecorder.state === 'inactive') return

    const callback = onAutoStopCallback
    onAutoStopCallback = null

    stopVAD()

    return new Promise<void>((resolve) => {
      if (!mediaRecorder) {
        resolve()
        return
      }

      mediaRecorder.onstop = () => {
        const mimeType = mediaRecorder?.mimeType || 'audio/webm'
        const blob = new Blob(audioChunks, { type: mimeType })
        audioBlob.value = blob
        isRecording.value = false

        if (timerInterval) {
          clearInterval(timerInterval)
          timerInterval = null
        }

        mediaRecorder?.stream.getTracks().forEach((track) => track.stop())

        // 触发自动停止回调
        if (callback && blob.size > 0) {
          callback(blob)
        }
        resolve()
      }

      mediaRecorder.stop()
    })
  }

  async function stopRecording(): Promise<Blob> {
    onAutoStopCallback = null
    stopVAD()

    return new Promise((resolve, reject) => {
      if (!mediaRecorder || mediaRecorder.state === 'inactive') {
        reject(new Error('未在录音'))
        return
      }

      mediaRecorder.onstop = () => {
        const mimeType = mediaRecorder?.mimeType || 'audio/webm'
        const blob = new Blob(audioChunks, { type: mimeType })
        audioBlob.value = blob
        isRecording.value = false

        if (timerInterval) {
          clearInterval(timerInterval)
          timerInterval = null
        }

        mediaRecorder?.stream.getTracks().forEach((track) => track.stop())
        resolve(blob)
      }

      mediaRecorder.stop()
    })
  }

  function cleanup() {
    stopVAD()
    if (timerInterval) {
      clearInterval(timerInterval)
      timerInterval = null
    }
    if (mediaRecorder && mediaRecorder.state !== 'inactive') {
      mediaRecorder.stream.getTracks().forEach((track) => track.stop())
      mediaRecorder.stop()
    }
    isRecording.value = false
  }

  function formatDuration(seconds: number): string {
    const mins = Math.floor(seconds / 60)
    const secs = seconds % 60
    return `${mins.toString().padStart(2, '0')}:${secs.toString().padStart(2, '0')}`
  }

  return {
    isRecording,
    audioBlob,
    duration,
    error,
    audioLevel,
    hasSpeechStarted,
    startRecording,
    stopRecording,
    cleanup,
    formatDuration,
  }
}
