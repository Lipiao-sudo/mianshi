<template>
  <div style="max-width: 640px">
    <!-- 个人信息 -->
    <div class="page-card">
      <div class="card-header">
        <h3>个人信息</h3>
      </div>

      <el-form ref="profileFormRef" :model="profileForm" label-width="100px">
        <el-form-item label="用户名">
          <el-input :value="authStore.user?.username" disabled />
        </el-form-item>
        <el-form-item label="邮箱" prop="email">
          <el-input v-model="profileForm.email" />
        </el-form-item>
        <el-form-item label="姓名" prop="fullName">
          <el-input v-model="profileForm.fullName" placeholder="真实姓名（可选）" />
        </el-form-item>
        <el-form-item label="AI 模型" prop="preferredAiModel">
          <el-select v-model="profileForm.preferredAiModel" style="width: 100%">
            <el-option label="GPT-4o-mini (推荐)" value="gpt-4o-mini" />
            <el-option label="DeepSeek-V3 (中文强)" value="deepseek-chat" />
            <el-option label="Groq Llama 3 (免费)" value="llama-3.3-70b-versatile" />
          </el-select>
        </el-form-item>
        <el-form-item label="语音识别" prop="preferredAsrProvider">
          <el-select v-model="profileForm.preferredAsrProvider" style="width: 100%">
            <el-option label="OpenAI Whisper" value="openai" />
            <el-option label="Groq Whisper (免费)" value="groq" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :loading="savingProfile" @click="handleSaveProfile">
            保存修改
          </el-button>
        </el-form-item>
      </el-form>
    </div>

    <!-- API 密钥设置 -->
    <div class="page-card">
      <div class="card-header" style="display: flex; align-items: center; gap: 8px">
        <h3 style="margin: 0">API 密钥设置</h3>
        <el-popover placement="right" :width="420" trigger="hover">
          <template #reference>
            <el-icon style="cursor: pointer; color: var(--el-color-primary); font-size: 18px">
              <QuestionFilled />
            </el-icon>
          </template>
          <div class="api-help-content">
            <h4 style="margin: 0 0 12px 0">如何获取免费 API Key？</h4>

            <div class="help-section">
              <div class="help-title">Groq（推荐，完全免费）</div>
              <ol>
                <li>访问 <a href="https://console.groq.com" target="_blank">console.groq.com</a></li>
                <li>使用 Google 账号或邮箱注册</li>
                <li>进入 <b>API Keys</b> 页面，点击 <b>Create API Key</b></li>
                <li>复制生成的 Key（以 <code>gsk_</code> 开头）</li>
              </ol>
              <div class="help-note">免费额度：每分钟 30 次请求，每天约 14,400 次，支持 Llama 3、Whisper 语音识别等模型</div>
            </div>

            <div class="help-section">
              <div class="help-title">DeepSeek</div>
              <ol>
                <li>访问 <a href="https://platform.deepseek.com" target="_blank">platform.deepseek.com</a></li>
                <li>注册账号并登录</li>
                <li>进入 <b>API Keys</b> 页面创建密钥</li>
              </ol>
              <div class="help-note">新用户赠送约 500 万 tokens 免费额度，之后按量计费（价格非常便宜）</div>
            </div>

            <div class="help-section">
              <div class="help-title">OpenAI</div>
              <ol>
                <li>访问 <a href="https://platform.openai.com/api-keys" target="_blank">platform.openai.com/api-keys</a></li>
                <li>注册/登录后创建 API Key</li>
              </ol>
              <div class="help-note">需绑定信用卡付费使用；也可使用兼容 OpenAI 格式的第三方中转服务</div>
            </div>

            <div style="margin-top: 12px; padding: 8px 12px; background: var(--el-fill-color-light); border-radius: 6px; font-size: 12px; color: var(--el-text-color-secondary)">
              提示：如果你不填写 API Key，系统将使用默认配置。填写后将优先使用你自己的密钥。密钥安全存储在服务端，前端仅显示脱敏信息。
            </div>
          </div>
        </el-popover>
      </div>

      <el-form :model="apiKeyForm" label-width="130px">
        <el-divider content-position="left">
          <el-text type="info" size="small">Groq（免费，支持 AI 对话 + 语音识别）</el-text>
        </el-divider>
        <el-form-item label="Groq API Key">
          <el-input
            v-model="apiKeyForm.groqApiKey"
            placeholder="gsk_xxxxxxxxxxxx"
            show-password
            clearable
          />
        </el-form-item>
        <el-form-item label="Groq Base URL">
          <el-input
            v-model="apiKeyForm.groqBaseUrl"
            placeholder="留空使用默认：https://api.groq.com/openai/v1"
            clearable
          />
        </el-form-item>

        <el-divider content-position="left">
          <el-text type="info" size="small">DeepSeek（中文能力强）</el-text>
        </el-divider>
        <el-form-item label="DeepSeek API Key">
          <el-input
            v-model="apiKeyForm.deepseekApiKey"
            placeholder="sk-xxxxxxxxxxxx"
            show-password
            clearable
          />
        </el-form-item>
        <el-form-item label="DeepSeek Base URL">
          <el-input
            v-model="apiKeyForm.deepseekBaseUrl"
            placeholder="留空使用默认：https://api.deepseek.com/v1"
            clearable
          />
        </el-form-item>

        <el-divider content-position="left">
          <el-text type="info" size="small">OpenAI（需付费）</el-text>
        </el-divider>
        <el-form-item label="OpenAI API Key">
          <el-input
            v-model="apiKeyForm.openaiApiKey"
            placeholder="sk-xxxxxxxxxxxx"
            show-password
            clearable
          />
        </el-form-item>
        <el-form-item label="OpenAI Base URL">
          <el-input
            v-model="apiKeyForm.openaiBaseUrl"
            placeholder="留空使用默认：https://api.openai.com/v1"
            clearable
          />
        </el-form-item>

        <el-form-item>
          <el-button type="primary" :loading="savingApiKeys" @click="handleSaveApiKeys">
            保存密钥
          </el-button>
          <el-button @click="handleClearApiKeys">清除所有密钥</el-button>
        </el-form-item>
      </el-form>
    </div>

    <!-- 修改密码 -->
    <div class="page-card">
      <div class="card-header">
        <h3>修改密码</h3>
      </div>

      <el-form ref="passwordFormRef" :model="passwordForm" :rules="passwordRules" label-width="100px">
        <el-form-item label="原密码" prop="oldPassword">
          <el-input v-model="passwordForm.oldPassword" type="password" show-password />
        </el-form-item>
        <el-form-item label="新密码" prop="newPassword">
          <el-input v-model="passwordForm.newPassword" type="password" show-password />
        </el-form-item>
        <el-form-item label="确认新密码" prop="confirmPassword">
          <el-input v-model="passwordForm.confirmPassword" type="password" show-password />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :loading="savingPassword" @click="handleChangePassword">
            修改密码
          </el-button>
        </el-form-item>
      </el-form>
    </div>

    <!-- 账号信息 -->
    <div class="page-card">
      <div class="card-header">
        <h3>账号信息</h3>
      </div>
      <el-descriptions :column="1" border>
        <el-descriptions-item label="用户 ID">{{ authStore.user?.id }}</el-descriptions-item>
        <el-descriptions-item label="注册时间">{{ formatTime(authStore.user?.createdAt) }}</el-descriptions-item>
      </el-descriptions>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { useAuthStore } from '@/stores/authStore'
import { authService } from '@/services/authService'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { QuestionFilled } from '@element-plus/icons-vue'

const authStore = useAuthStore()

const profileFormRef = ref<FormInstance>()
const passwordFormRef = ref<FormInstance>()
const savingProfile = ref(false)
const savingPassword = ref(false)
const savingApiKeys = ref(false)

const profileForm = reactive({
  email: '',
  fullName: '',
  preferredAiModel: 'gpt-4o-mini',
  preferredAsrProvider: 'openai',
})

const apiKeyForm = reactive({
  openaiApiKey: '',
  openaiBaseUrl: '',
  deepseekApiKey: '',
  deepseekBaseUrl: '',
  groqApiKey: '',
  groqBaseUrl: '',
})

const passwordForm = reactive({
  oldPassword: '',
  newPassword: '',
  confirmPassword: '',
})

const passwordRules: FormRules = {
  oldPassword: [{ required: true, message: '请输入原密码', trigger: 'blur' }],
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { min: 6, max: 64, message: '密码长度在 6 到 64 个字符', trigger: 'blur' },
  ],
  confirmPassword: [
    { required: true, message: '请确认新密码', trigger: 'blur' },
    {
      validator: (_rule: any, value: string, callback: any) => {
        if (value !== passwordForm.newPassword) {
          callback(new Error('两次输入的密码不一致'))
        } else {
          callback()
        }
      },
      trigger: 'blur',
    },
  ],
}

function formatTime(dateStr?: string | null) {
  if (!dateStr) return '-'
  return new Date(dateStr).toLocaleString('zh-CN')
}

onMounted(() => {
  if (authStore.user) {
    profileForm.email = authStore.user.email || ''
    profileForm.fullName = authStore.user.fullName || ''
    profileForm.preferredAiModel = authStore.user.preferredAiModel || 'gpt-4o-mini'
    profileForm.preferredAsrProvider = authStore.user.preferredAsrProvider || 'openai'

    apiKeyForm.openaiApiKey = authStore.user.openaiApiKey || ''
    apiKeyForm.openaiBaseUrl = authStore.user.openaiBaseUrl || ''
    apiKeyForm.deepseekApiKey = authStore.user.deepseekApiKey || ''
    apiKeyForm.deepseekBaseUrl = authStore.user.deepseekBaseUrl || ''
    apiKeyForm.groqApiKey = authStore.user.groqApiKey || ''
    apiKeyForm.groqBaseUrl = authStore.user.groqBaseUrl || ''
  }
})

async function handleSaveProfile() {
  savingProfile.value = true
  try {
    await authStore.updateProfile({
      email: profileForm.email,
      fullName: profileForm.fullName,
      preferredAiModel: profileForm.preferredAiModel,
      preferredAsrProvider: profileForm.preferredAsrProvider,
    })
    ElMessage.success('保存成功')
  } catch {
    // 已处理
  } finally {
    savingProfile.value = false
  }
}

async function handleSaveApiKeys() {
  savingApiKeys.value = true
  try {
    await authStore.updateProfile({
      openaiApiKey: apiKeyForm.openaiApiKey || '',
      openaiBaseUrl: apiKeyForm.openaiBaseUrl || '',
      deepseekApiKey: apiKeyForm.deepseekApiKey || '',
      deepseekBaseUrl: apiKeyForm.deepseekBaseUrl || '',
      groqApiKey: apiKeyForm.groqApiKey || '',
      groqBaseUrl: apiKeyForm.groqBaseUrl || '',
    })
    if (authStore.user) {
      apiKeyForm.openaiApiKey = authStore.user.openaiApiKey || ''
      apiKeyForm.openaiBaseUrl = authStore.user.openaiBaseUrl || ''
      apiKeyForm.deepseekApiKey = authStore.user.deepseekApiKey || ''
      apiKeyForm.deepseekBaseUrl = authStore.user.deepseekBaseUrl || ''
      apiKeyForm.groqApiKey = authStore.user.groqApiKey || ''
      apiKeyForm.groqBaseUrl = authStore.user.groqBaseUrl || ''
    }
    ElMessage.success('密钥保存成功')
  } catch {
    // 已处理
  } finally {
    savingApiKeys.value = false
  }
}

async function handleClearApiKeys() {
  savingApiKeys.value = true
  try {
    await authStore.updateProfile({
      openaiApiKey: '',
      openaiBaseUrl: '',
      deepseekApiKey: '',
      deepseekBaseUrl: '',
      groqApiKey: '',
      groqBaseUrl: '',
    })
    apiKeyForm.openaiApiKey = ''
    apiKeyForm.openaiBaseUrl = ''
    apiKeyForm.deepseekApiKey = ''
    apiKeyForm.deepseekBaseUrl = ''
    apiKeyForm.groqApiKey = ''
    apiKeyForm.groqBaseUrl = ''
    ElMessage.success('所有密钥已清除，将使用系统默认配置')
  } catch {
    // 已处理
  } finally {
    savingApiKeys.value = false
  }
}

async function handleChangePassword() {
  const valid = await passwordFormRef.value?.validate().catch(() => false)
  if (!valid) return

  savingPassword.value = true
  try {
    await authService.changePassword(passwordForm.oldPassword, passwordForm.newPassword)
    ElMessage.success('密码修改成功')
    passwordForm.oldPassword = ''
    passwordForm.newPassword = ''
    passwordForm.confirmPassword = ''
  } catch {
    // 已处理
  } finally {
    savingPassword.value = false
  }
}
</script>

<style scoped>
.api-help-content .help-section {
  margin-bottom: 14px;
}

.api-help-content .help-title {
  font-weight: 600;
  font-size: 13px;
  margin-bottom: 4px;
  color: var(--el-text-color-primary);
}

.api-help-content ol {
  margin: 4px 0;
  padding-left: 20px;
  font-size: 13px;
  line-height: 1.8;
}

.api-help-content a {
  color: var(--el-color-primary);
  text-decoration: none;
}

.api-help-content a:hover {
  text-decoration: underline;
}

.api-help-content .help-note {
  font-size: 12px;
  color: var(--el-text-color-secondary);
  background: var(--el-fill-color-lighter);
  padding: 6px 10px;
  border-radius: 4px;
  margin-top: 4px;
}
</style>
