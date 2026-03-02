<template>
  <div>
    <!-- 统计卡片 -->
    <div class="dashboard-stats">
      <div class="stat-card">
        <div class="icon-wrapper" style="background: #ecf5ff; color: #409eff">
          <el-icon :size="24"><Microphone /></el-icon>
        </div>
        <div class="stat-info">
          <div class="label">面试次数</div>
          <div class="value">{{ stats.totalSessions }}</div>
        </div>
      </div>
      <div class="stat-card">
        <div class="icon-wrapper" style="background: #f0f9eb; color: #67c23a">
          <el-icon :size="24"><Document /></el-icon>
        </div>
        <div class="stat-info">
          <div class="label">简历数量</div>
          <div class="value">{{ stats.totalResumes }}</div>
        </div>
      </div>
      <div class="stat-card">
        <div class="icon-wrapper" style="background: #fdf6ec; color: #e6a23c">
          <el-icon :size="24"><OfficeBuilding /></el-icon>
        </div>
        <div class="stat-info">
          <div class="label">目标公司</div>
          <div class="value">{{ stats.totalCompanies }}</div>
        </div>
      </div>
      <div class="stat-card">
        <div class="icon-wrapper" style="background: #fef0f0; color: #f56c6c">
          <el-icon :size="24"><ChatDotRound /></el-icon>
        </div>
        <div class="stat-info">
          <div class="label">问答总数</div>
          <div class="value">{{ stats.totalQuestions }}</div>
        </div>
      </div>
    </div>

    <!-- 快捷操作 -->
    <div class="page-card">
      <div class="card-header">
        <h3>快捷操作</h3>
      </div>
      <div style="display: flex; gap: 16px; flex-wrap: wrap">
        <el-button type="primary" size="large" @click="$router.push('/interview')">
          <el-icon><Microphone /></el-icon>
          开始面试
        </el-button>
        <el-button size="large" @click="$router.push('/resumes')">
          <el-icon><Upload /></el-icon>
          上传简历
        </el-button>
        <el-button size="large" @click="$router.push('/companies')">
          <el-icon><Plus /></el-icon>
          添加公司
        </el-button>
        <el-button size="large" @click="$router.push('/history')">
          <el-icon><Clock /></el-icon>
          面试记录
        </el-button>
      </div>
    </div>

    <!-- 最近面试 -->
    <div class="page-card">
      <div class="card-header">
        <h3>最近面试</h3>
        <el-button text type="primary" @click="$router.push('/history')">查看全部</el-button>
      </div>
      <el-table :data="recentSessions" v-loading="loading" empty-text="暂无面试记录">
        <el-table-column prop="companyName" label="公司" min-width="120">
          <template #default="{ row }">
            {{ row.companyName || '未指定' }}
          </template>
        </el-table-column>
        <el-table-column prop="jobTitle" label="岗位" min-width="120">
          <template #default="{ row }">
            {{ row.jobTitle || '-' }}
          </template>
        </el-table-column>
        <el-table-column prop="questionCount" label="问答数" width="80" align="center" />
        <el-table-column prop="sessionStatus" label="状态" width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="row.sessionStatus === 'completed' ? 'success' : 'warning'" size="small">
              {{ row.sessionStatus === 'completed' ? '已完成' : '进行中' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createdAt" label="时间" width="170">
          <template #default="{ row }">
            {{ formatTime(row.createdAt) }}
          </template>
        </el-table-column>
      </el-table>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { interviewService } from '@/services/interviewService'
import { resumeService } from '@/services/resumeService'
import { companyService } from '@/services/companyService'
import type { InterviewSession } from '@/types'

const loading = ref(false)
const recentSessions = ref<InterviewSession[]>([])

const stats = reactive({
  totalSessions: 0,
  totalResumes: 0,
  totalCompanies: 0,
  totalQuestions: 0,
})

function formatTime(dateStr: string) {
  if (!dateStr) return '-'
  const d = new Date(dateStr)
  return d.toLocaleString('zh-CN', {
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
  })
}

onMounted(async () => {
  loading.value = true
  try {
    const [sessionsRes, resumesRes, companiesRes] = await Promise.all([
      interviewService.getSessionList(1, 5),
      resumeService.getList(),
      companyService.getList(),
    ])

    const sessionsData = sessionsRes.data.data
    recentSessions.value = sessionsData.records
    stats.totalSessions = sessionsData.total
    stats.totalResumes = resumesRes.data.data.length
    stats.totalCompanies = companiesRes.data.data.length
    stats.totalQuestions = sessionsData.records.reduce(
      (sum: number, s: InterviewSession) => sum + (s.questionCount || 0),
      0
    )
  } catch {
    // 忽略
  } finally {
    loading.value = false
  }
})
</script>
