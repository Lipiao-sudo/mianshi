<template>
  <div class="auth-page">
    <!-- 左侧品牌区 -->
    <div class="auth-brand">
      <div class="brand-content">
        <div class="brand-logo">
          <div class="logo-icon">
            <svg viewBox="0 0 48 48" fill="none" xmlns="http://www.w3.org/2000/svg">
              <rect width="48" height="48" rx="12" fill="rgba(255,255,255,0.15)" />
              <path d="M24 10C16.27 10 10 16.27 10 24s6.27 14 14 14 14-6.27 14-14S31.73 10 24 10zm0 4a4 4 0 110 8 4 4 0 010-8zm0 20c-3.87 0-7.29-1.98-9.29-4.99C14.74 26.01 20 24.5 24 24.5s9.26 1.51 9.29 4.51A11.96 11.96 0 0124 34z" fill="rgba(255,255,255,0.9)"/>
            </svg>
          </div>
          <h1 class="brand-name">AI 面试助手</h1>
        </div>
        <p class="brand-slogan">智能面试辅助，助你轻松拿 Offer</p>

        <div class="brand-features">
          <div class="feature-item" v-for="(feature, index) in features" :key="index"
               :style="{ animationDelay: `${index * 0.15}s` }">
            <div class="feature-icon">{{ feature.icon }}</div>
            <div class="feature-text">
              <h4>{{ feature.title }}</h4>
              <p>{{ feature.desc }}</p>
            </div>
          </div>
        </div>
      </div>

      <!-- 装饰元素 -->
      <div class="brand-decor">
        <div class="decor-circle decor-circle-1"></div>
        <div class="decor-circle decor-circle-2"></div>
        <div class="decor-circle decor-circle-3"></div>
      </div>
    </div>

    <!-- 右侧表单区 -->
    <div class="auth-form-section">
      <div class="auth-form-wrapper">
        <div class="form-header">
          <h2>创建账号</h2>
          <p>注册后即可体验 AI 面试辅助功能</p>
        </div>

        <el-form ref="formRef" :model="form" :rules="rules" @submit.prevent="handleRegister" class="auth-form">
          <el-form-item prop="username">
            <el-input
              v-model="form.username"
              placeholder="用户名（3-50个字符）"
              size="large"
              :prefix-icon="User"
            />
          </el-form-item>
          <el-form-item prop="email">
            <el-input
              v-model="form.email"
              placeholder="邮箱地址"
              size="large"
              :prefix-icon="Message"
            />
          </el-form-item>
          <el-form-item prop="password">
            <el-input
              v-model="form.password"
              type="password"
              placeholder="密码（至少6个字符）"
              size="large"
              :prefix-icon="Lock"
              show-password
            />
          </el-form-item>
          <el-form-item prop="confirmPassword">
            <el-input
              v-model="form.confirmPassword"
              type="password"
              placeholder="确认密码"
              size="large"
              :prefix-icon="Lock"
              show-password
              @keyup.enter="handleRegister"
            />
          </el-form-item>

          <el-button
            class="submit-btn"
            type="primary"
            size="large"
            :loading="loading"
            @click="handleRegister"
          >
            <span v-if="!loading">注 册</span>
            <span v-else>注册中...</span>
          </el-button>
        </el-form>

        <div class="form-footer">
          <span>已有账号？</span>
          <router-link to="/login" class="link">去登录</router-link>
        </div>

        <div class="form-divider">
          <span>支持多种 AI 模型</span>
        </div>

        <div class="model-tags">
          <span class="model-tag">GPT-4o-mini</span>
          <span class="model-tag">DeepSeek-V3</span>
          <span class="model-tag">Llama 3</span>
          <span class="model-tag">Whisper</span>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/authStore'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { User, Lock, Message } from '@element-plus/icons-vue'

const router = useRouter()
const authStore = useAuthStore()

const formRef = ref<FormInstance>()
const loading = ref(false)

const form = reactive({
  username: '',
  email: '',
  password: '',
  confirmPassword: '',
})

const rules: FormRules = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { min: 3, max: 50, message: '长度在 3 到 50 个字符', trigger: 'blur' },
  ],
  email: [
    { required: true, message: '请输入邮箱', trigger: 'blur' },
    { type: 'email', message: '请输入正确的邮箱格式', trigger: 'blur' },
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, max: 64, message: '密码长度在 6 到 64 个字符', trigger: 'blur' },
  ],
  confirmPassword: [
    { required: true, message: '请确认密码', trigger: 'blur' },
    {
      validator: (_rule: any, value: string, callback: any) => {
        if (value !== form.password) {
          callback(new Error('两次输入的密码不一致'))
        } else {
          callback()
        }
      },
      trigger: 'blur',
    },
  ],
}

const features = [
  { icon: '🎙️', title: '实时语音识别', desc: '自动捕获面试官问题，VAD 智能断句' },
  { icon: '🤖', title: 'AI 智能回答', desc: 'SSE 流式输出，秒级生成个性化建议' },
  { icon: '📄', title: '简历深度解析', desc: 'PDF 自动提取，回答紧贴你的经历' },
  { icon: '📸', title: '截图识别', desc: '屏幕共享截图，视觉模型 OCR 提取题目' },
]

async function handleRegister() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) return

  loading.value = true
  try {
    await authStore.register({
      username: form.username,
      email: form.email,
      password: form.password,
    })
    ElMessage.success('注册成功，请登录')
    router.push('/login')
  } catch {
    // 错误已在 http 拦截器中处理
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
/* ===== 页面整体 ===== */
.auth-page {
  display: flex;
  min-height: 100vh;
  background: #f8f9fc;
}

/* ===== 左侧品牌区 ===== */
.auth-brand {
  position: relative;
  flex: 1;
  background: linear-gradient(135deg, #4f46e5 0%, #7c3aed 50%, #a855f7 100%);
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 60px;
  overflow: hidden;
  min-height: 100vh;
}

.brand-content {
  position: relative;
  z-index: 2;
  max-width: 480px;
  color: #fff;
}

.brand-logo {
  display: flex;
  align-items: center;
  gap: 16px;
  margin-bottom: 16px;
}

.logo-icon {
  width: 52px;
  height: 52px;
  flex-shrink: 0;
}

.logo-icon svg {
  width: 100%;
  height: 100%;
}

.brand-name {
  font-size: 32px;
  font-weight: 800;
  letter-spacing: 1px;
  text-shadow: 0 2px 10px rgba(0, 0, 0, 0.15);
}

.brand-slogan {
  font-size: 16px;
  opacity: 0.85;
  margin-bottom: 48px;
  line-height: 1.6;
}

/* ===== 特性列表 ===== */
.brand-features {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.feature-item {
  display: flex;
  align-items: flex-start;
  gap: 16px;
  padding: 18px 20px;
  background: rgba(255, 255, 255, 0.1);
  border-radius: 14px;
  backdrop-filter: blur(10px);
  border: 1px solid rgba(255, 255, 255, 0.12);
  transition: all 0.3s ease;
  animation: slideInLeft 0.6s ease both;
}

.feature-item:hover {
  background: rgba(255, 255, 255, 0.18);
  transform: translateX(6px);
}

.feature-icon {
  font-size: 28px;
  flex-shrink: 0;
  width: 44px;
  height: 44px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: rgba(255, 255, 255, 0.15);
  border-radius: 10px;
}

.feature-text h4 {
  font-size: 15px;
  font-weight: 600;
  margin-bottom: 4px;
}

.feature-text p {
  font-size: 13px;
  opacity: 0.75;
  line-height: 1.5;
}

/* ===== 装饰圆 ===== */
.brand-decor {
  position: absolute;
  inset: 0;
  overflow: hidden;
  pointer-events: none;
}

.decor-circle {
  position: absolute;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.06);
}

.decor-circle-1 {
  width: 400px;
  height: 400px;
  top: -100px;
  right: -100px;
  animation: floatSlow 20s ease-in-out infinite;
}

.decor-circle-2 {
  width: 300px;
  height: 300px;
  bottom: -60px;
  left: -60px;
  animation: floatSlow 15s ease-in-out infinite reverse;
}

.decor-circle-3 {
  width: 200px;
  height: 200px;
  top: 50%;
  left: 60%;
  animation: floatSlow 18s ease-in-out infinite 3s;
}

/* ===== 右侧表单区 ===== */
.auth-form-section {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 60px;
  background: #fff;
  min-width: 480px;
  max-width: 560px;
}

.auth-form-wrapper {
  width: 100%;
  max-width: 380px;
  animation: fadeInUp 0.5s ease;
}

/* ===== 表单头部 ===== */
.form-header {
  margin-bottom: 32px;
}

.form-header h2 {
  font-size: 28px;
  font-weight: 700;
  color: #1a1a2e;
  margin-bottom: 8px;
}

.form-header p {
  font-size: 15px;
  color: #8892a4;
}

/* ===== 表单 ===== */
.auth-form :deep(.el-form-item) {
  margin-bottom: 22px;
}

.auth-form :deep(.el-input__wrapper) {
  border-radius: 10px;
  padding: 4px 16px;
  box-shadow: 0 0 0 1px #e2e8f0;
  transition: all 0.25s ease;
}

.auth-form :deep(.el-input__wrapper:hover) {
  box-shadow: 0 0 0 1px #a78bfa;
}

.auth-form :deep(.el-input__wrapper.is-focus) {
  box-shadow: 0 0 0 2px #7c3aed;
}

.auth-form :deep(.el-input__inner) {
  height: 24px;
  font-size: 15px;
}

.auth-form :deep(.el-input__prefix .el-icon) {
  font-size: 18px;
  color: #a0aec0;
}

/* ===== 提交按钮 ===== */
.submit-btn {
  width: 100%;
  height: 48px;
  font-size: 16px;
  font-weight: 600;
  border-radius: 10px;
  background: linear-gradient(135deg, #4f46e5, #7c3aed);
  border: none;
  letter-spacing: 4px;
  transition: all 0.3s ease;
  margin-top: 4px;
}

.submit-btn:hover {
  transform: translateY(-1px);
  box-shadow: 0 8px 25px rgba(124, 58, 237, 0.35);
  background: linear-gradient(135deg, #5b52f0, #8b47f5);
}

.submit-btn:active {
  transform: translateY(0);
}

/* ===== 底部链接 ===== */
.form-footer {
  text-align: center;
  margin-top: 24px;
  font-size: 14px;
  color: #8892a4;
}

.form-footer .link {
  color: #7c3aed;
  font-weight: 600;
  margin-left: 4px;
  transition: color 0.2s;
}

.form-footer .link:hover {
  color: #5b21b6;
}

/* ===== 分隔线 ===== */
.form-divider {
  display: flex;
  align-items: center;
  margin: 24px 0 16px;
  color: #c4cdd5;
  font-size: 12px;
}

.form-divider::before,
.form-divider::after {
  content: '';
  flex: 1;
  height: 1px;
  background: #e8edf2;
}

.form-divider span {
  padding: 0 16px;
  white-space: nowrap;
}

/* ===== 模型标签 ===== */
.model-tags {
  display: flex;
  justify-content: center;
  flex-wrap: wrap;
  gap: 10px;
}

.model-tag {
  padding: 6px 14px;
  border-radius: 20px;
  font-size: 12px;
  font-weight: 500;
  background: #f5f3ff;
  color: #7c3aed;
  border: 1px solid #ede9fe;
  transition: all 0.2s;
}

.model-tag:hover {
  background: #ede9fe;
  transform: translateY(-1px);
}

/* ===== 动画 ===== */
@keyframes slideInLeft {
  from {
    opacity: 0;
    transform: translateX(-30px);
  }
  to {
    opacity: 1;
    transform: translateX(0);
  }
}

@keyframes fadeInUp {
  from {
    opacity: 0;
    transform: translateY(20px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

@keyframes floatSlow {
  0%, 100% {
    transform: translate(0, 0) scale(1);
  }
  33% {
    transform: translate(30px, -30px) scale(1.05);
  }
  66% {
    transform: translate(-20px, 20px) scale(0.95);
  }
}

/* ===== 响应式 ===== */
@media (max-width: 960px) {
  .auth-page {
    flex-direction: column;
  }

  .auth-brand {
    min-height: auto;
    padding: 40px 24px;
  }

  .brand-features {
    display: none;
  }

  .auth-form-section {
    min-width: auto;
    max-width: none;
    padding: 40px 24px;
  }
}
</style>
