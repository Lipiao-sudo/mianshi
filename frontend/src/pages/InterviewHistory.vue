<template>
  <div>
    <div class="page-card">
      <div class="card-header">
        <h3>面试记录</h3>
      </div>

      <el-table :data="sessions" v-loading="loading" empty-text="暂无面试记录">
        <el-table-column label="编号" width="170">
          <template #default="{ row }">
            <el-tag size="small" type="primary">{{ getSessionNumber(row) }}</el-tag>
          </template>
        </el-table-column>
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
        <el-table-column prop="questionCount" label="问答数" width="80" align="center">
          <template #default="{ row }">
            {{ row.questionCount || 0 }}
          </template>
        </el-table-column>
        <el-table-column prop="sessionStatus" label="状态" width="80" align="center">
          <template #default="{ row }">
            <el-tag :type="statusType(row.sessionStatus)" size="small">
              {{ statusText(row.sessionStatus) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createdAt" label="时间" width="170">
          <template #default="{ row }">
            {{ formatTime(row.createdAt) }}
          </template>
        </el-table-column>
        <el-table-column label="操作" width="140" align="center">
          <template #default="{ row }">
            <el-button size="small" type="primary" @click="viewDetail(row.id)">详情</el-button>
            <el-button size="small" type="danger" @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div style="display: flex; justify-content: center; margin-top: 20px">
        <el-pagination
          v-model:current-page="page"
          :page-size="pageSize"
          :total="total"
          layout="prev, pager, next, total"
          @current-change="fetchSessions"
        />
      </div>
    </div>

    <!-- 面试详情弹窗 -->
    <el-dialog v-model="detailVisible" title="面试详情" width="800px" top="3vh">
      <div v-loading="detailLoading">
        <el-descriptions :column="2" border style="margin-bottom: 20px">
          <el-descriptions-item label="编号">
            <el-tag size="small" type="primary">{{ detailSessionNumber }}</el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="公司">{{ detail?.companyName || '未指定' }}</el-descriptions-item>
          <el-descriptions-item label="岗位">{{ detail?.jobTitle || '-' }}</el-descriptions-item>
          <el-descriptions-item label="状态">{{ statusText(detail?.sessionStatus || '') }}</el-descriptions-item>
          <el-descriptions-item label="时长">{{ formatDuration(detail?.durationSeconds || 0) }}</el-descriptions-item>
          <el-descriptions-item label="AI 模型">{{ detail?.aiModel }}</el-descriptions-item>
          <el-descriptions-item label="时间">{{ formatTime(detail?.createdAt || '') }}</el-descriptions-item>
        </el-descriptions>

        <h4 style="margin-bottom: 12px">问答记录 ({{ detail?.questions?.length || 0 }})</h4>

        <div v-if="!detail?.questions?.length" style="text-align: center; padding: 24px; color: var(--text-secondary)">
          暂无问答记录
        </div>

        <div v-for="(q, index) in detail?.questions || []" :key="q.id" class="qa-item" style="animation: none">
          <div class="question">
            <span class="badge">Q{{ index + 1 }}</span>
            <span class="text">{{ q.questionText }}</span>
            <el-button
              style="margin-left: auto"
              :type="savedQuestionIds.has(q.id) ? 'warning' : 'default'"
              size="small"
              circle
              :title="savedQuestionIds.has(q.id) ? '已收藏' : '收藏到知识库'"
              @click="handleSaveToKnowledge(q)"
            >
              <el-icon><Star /></el-icon>
            </el-button>
          </div>
          <div class="answer">{{ q.aiAnswerText || '（无回答）' }}</div>
          <div class="meta">
            <span>{{ q.aiModelUsed }}</span>
            <span>{{ q.responseTimeMs }}ms</span>
            <span v-if="q.userFeedback === 1" style="color: var(--success-color)">已标记有用</span>
            <span v-else-if="q.userFeedback === 0" style="color: var(--danger-color)">已标记无用</span>
          </div>
        </div>
      </div>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { interviewService } from '@/services/interviewService'
import { knowledgeService } from '@/services/knowledgeService'
import { ElMessage, ElMessageBox } from 'element-plus'
import type { InterviewSession } from '@/types'

const loading = ref(false)
const sessions = ref<InterviewSession[]>([])
const page = ref(1)
const pageSize = 10
const total = ref(0)

const detailVisible = ref(false)
const detailLoading = ref(false)
const detail = ref<InterviewSession | null>(null)
const detailSessionId = ref<number | null>(null)

// 已收藏到知识库的 questionId 集合
const savedQuestionIds = ref(new Set<number>())

/** 根据 session 的 createdAt 生成面试编号（前端计算） */
function getSessionNumber(session: InterviewSession): string {
  if (!session.createdAt) return '-'
  const date = new Date(session.createdAt)
  const datePart = [
    date.getFullYear(),
    String(date.getMonth() + 1).padStart(2, '0'),
    String(date.getDate()).padStart(2, '0'),
  ].join('')

  // 计算当天同日期面试在列表中的序号
  const sameDay = sessions.value.filter((s) => {
    if (!s.createdAt) return false
    const d = new Date(s.createdAt)
    return d.getFullYear() === date.getFullYear() &&
           d.getMonth() === date.getMonth() &&
           d.getDate() === date.getDate()
  }).sort((a, b) => new Date(a.createdAt!).getTime() - new Date(b.createdAt!).getTime())

  const index = sameDay.findIndex((s) => s.id === session.id) + 1
  return `MS-${datePart}-${String(index).padStart(3, '0')}`
}

const detailSessionNumber = computed(() => {
  if (!detail.value) return '-'
  // 从 sessions 列表中查找或直接计算
  const session = sessions.value.find((s) => s.id === detailSessionId.value)
  if (session) return getSessionNumber(session)
  // fallback
  if (!detail.value.createdAt) return '-'
  const date = new Date(detail.value.createdAt)
  const datePart = [
    date.getFullYear(),
    String(date.getMonth() + 1).padStart(2, '0'),
    String(date.getDate()).padStart(2, '0'),
  ].join('')
  return `MS-${datePart}-001`
})

function formatTime(dateStr: string) {
  if (!dateStr) return '-'
  return new Date(dateStr).toLocaleString('zh-CN', {
    year: 'numeric', month: '2-digit', day: '2-digit',
    hour: '2-digit', minute: '2-digit',
  })
}

function formatDuration(seconds: number) {
  if (!seconds) return '0:00'
  const mins = Math.floor(seconds / 60)
  const secs = seconds % 60
  return `${mins}:${secs.toString().padStart(2, '0')}`
}

function statusType(status: string) {
  if (status === 'completed') return 'success'
  if (status === 'paused') return 'info'
  return 'warning'
}

function statusText(status: string) {
  const map: Record<string, string> = {
    ongoing: '进行中',
    completed: '已完成',
    paused: '已暂停',
  }
  return map[status] || status
}

async function fetchSessions() {
  loading.value = true
  try {
    const res = await interviewService.getSessionList(page.value, pageSize)
    sessions.value = res.data.data.records
    total.value = res.data.data.total
  } catch {
    // 已处理
  } finally {
    loading.value = false
  }
}

async function viewDetail(id: number) {
  detailVisible.value = true
  detailLoading.value = true
  detailSessionId.value = id
  savedQuestionIds.value = new Set()
  try {
    const res = await interviewService.getSessionDetail(id)
    detail.value = res.data.data
  } catch {
    detail.value = null
  } finally {
    detailLoading.value = false
  }
}

async function handleDelete(session: InterviewSession) {
  try {
    await ElMessageBox.confirm(
      `确定要删除这条面试记录吗？相关的问答记录也将一并删除。`,
      '删除确认',
      { confirmButtonText: '确定', cancelButtonText: '取消', type: 'warning' }
    )
  } catch {
    return
  }

  try {
    await interviewService.deleteSession(session.id)
    ElMessage.success('面试记录已删除')
    fetchSessions()
  } catch {
    // 已处理
  }
}

async function handleSaveToKnowledge(question: any) {
  if (savedQuestionIds.value.has(question.id)) {
    ElMessage.info('该问题已收藏')
    return
  }

  try {
    await knowledgeService.add(question.id)
    savedQuestionIds.value.add(question.id)
    ElMessage.success('已收藏到知识库')
  } catch {
    // 已处理
  }
}

onMounted(() => {
  fetchSessions()
})
</script>
