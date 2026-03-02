import { ref } from 'vue'

export function useScreenCapture() {
  const isSharing = ref(false)
  const stream = ref<MediaStream | null>(null)
  const error = ref<string | null>(null)
  const videoElement = ref<HTMLVideoElement | null>(null)

  /**
   * 开始屏幕共享，弹出系统选择器让用户选择整个屏幕或特定窗口
   */
  async function startCapture() {
    error.value = null

    try {
      const mediaStream = await navigator.mediaDevices.getDisplayMedia({
        video: {
          cursor: 'always',
        },
        audio: false,
      })

      stream.value = mediaStream
      isSharing.value = true

      // 绑定到 video 元素
      if (videoElement.value) {
        videoElement.value.srcObject = mediaStream
      }

      // 监听用户主动停止共享（点击浏览器的"停止共享"按钮）
      mediaStream.getVideoTracks()[0].addEventListener('ended', () => {
        stopCapture()
      })
    } catch (e: any) {
      if (e.name === 'NotAllowedError') {
        error.value = '用户取消了屏幕共享'
      } else {
        error.value = '屏幕共享启动失败'
      }
      isSharing.value = false
    }
  }

  /**
   * 停止屏幕共享
   */
  function stopCapture() {
    if (stream.value) {
      stream.value.getTracks().forEach((track) => track.stop())
      stream.value = null
    }
    if (videoElement.value) {
      videoElement.value.srcObject = null
    }
    isSharing.value = false
  }

  /**
   * 截取当前屏幕画面，返回 Blob
   */
  async function takeScreenshot(): Promise<Blob | null> {
    if (!videoElement.value || !isSharing.value) {
      error.value = '请先开始屏幕共享'
      return null
    }

    const video = videoElement.value
    const canvas = document.createElement('canvas')
    canvas.width = video.videoWidth
    canvas.height = video.videoHeight

    const ctx = canvas.getContext('2d')
    if (!ctx) return null

    ctx.drawImage(video, 0, 0)

    return new Promise((resolve) => {
      canvas.toBlob(
        (blob) => {
          resolve(blob)
        },
        'image/png',
        0.9
      )
    })
  }

  /**
   * 绑定 video 元素引用
   */
  function setVideoElement(el: HTMLVideoElement | null) {
    videoElement.value = el
    if (el && stream.value) {
      el.srcObject = stream.value
    }
  }

  function cleanup() {
    stopCapture()
  }

  return {
    isSharing,
    stream,
    error,
    startCapture,
    stopCapture,
    takeScreenshot,
    setVideoElement,
    cleanup,
  }
}
