<template>
  <div>
    <div class="page-card">
      <div class="card-header">
        <h3>我的简历</h3>
        <el-upload
          :show-file-list="false"
          accept=".pdf"
          :before-upload="handleUpload"
        >
          <el-button type="primary" :loading="uploading">
            <el-icon><Upload /></el-icon>
            上传简历
          </el-button>
        </el-upload>
      </div>

      <el-table :data="resumeStore.resumes" v-loading="resumeStore.loading" empty-text="暂无简历，请上传 PDF">
        <el-table-column prop="fileName" label="文件名" min-width="200">
          <template #default="{ row }">
            <div style="display: flex; align-items: center; gap: 8px">
              <el-icon :size="18" color="#f56c6c"><Document /></el-icon>
              <span>{{ row.fileName }}</span>
              <el-tag v-if="row.isDefault" type="success" size="small">默认</el-tag>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="fileSize" label="大小" width="100" align="center">
          <template #default="{ row }">
            {{ formatSize(row.fileSize) }}
          </template>
        </el-table-column>
        <el-table-column prop="createdAt" label="上传时间" width="170">
          <template #default="{ row }">
            {{ formatTime(row.createdAt) }}
          </template>
        </el-table-column>
        <el-table-column label="操作" width="260" align="center">
          <template #default="{ row }">
            <el-button size="small" @click="previewResume(row.id)">查看内容</el-button>
            <el-button size="small" type="success" :disabled="row.isDefault" @click="handleSetDefault(row.id)">
              设为默认
            </el-button>
            <el-button size="small" type="danger" @click="handleDelete(row.id, row.fileName)">
              删除
            </el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <!-- 简历内容预览弹窗 -->
    <el-dialog v-model="previewVisible" title="简历内容预览" width="700px" top="5vh">
      <div v-loading="previewLoading">
        <pre style="white-space: pre-wrap; line-height: 1.8; font-size: 14px; max-height: 60vh; overflow-y: auto">{{ previewContent }}</pre>
      </div>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useResumeStore } from '@/stores/resumeStore'
import { resumeService } from '@/services/resumeService'
import { ElMessage, ElMessageBox } from 'element-plus'

const resumeStore = useResumeStore()
const uploading = ref(false)
const previewVisible = ref(false)
const previewLoading = ref(false)
const previewContent = ref('')

onMounted(() => {
  resumeStore.fetchResumes()
})

function formatSize(bytes: number) {
  if (!bytes) return '-'
  if (bytes < 1024) return bytes + ' B'
  if (bytes < 1024 * 1024) return (bytes / 1024).toFixed(1) + ' KB'
  return (bytes / (1024 * 1024)).toFixed(1) + ' MB'
}

function formatTime(dateStr: string) {
  if (!dateStr) return '-'
  return new Date(dateStr).toLocaleString('zh-CN', {
    year: 'numeric', month: '2-digit', day: '2-digit',
    hour: '2-digit', minute: '2-digit',
  })
}

async function handleUpload(file: File) {
  if (file.type !== 'application/pdf') {
    ElMessage.error('仅支持 PDF 格式')
    return false
  }
  if (file.size > 10 * 1024 * 1024) {
    ElMessage.error('文件大小不能超过 10MB')
    return false
  }

  uploading.value = true
  try {
    await resumeStore.uploadResume(file)
    ElMessage.success('上传成功')
  } catch {
    // 已处理
  } finally {
    uploading.value = false
  }
  return false // 阻止 el-upload 默认行为
}

async function previewResume(id: number) {
  previewVisible.value = true
  previewLoading.value = true
  try {
    const res = await resumeService.getDetail(id)
    previewContent.value = res.data.data.parsedContent || '（无解析内容）'
  } catch {
    previewContent.value = '加载失败'
  } finally {
    previewLoading.value = false
  }
}

async function handleSetDefault(id: number) {
  try {
    await resumeStore.setDefault(id)
    ElMessage.success('已设为默认简历')
  } catch {
    // 已处理
  }
}

async function handleDelete(id: number, fileName: string) {
  try {
    await ElMessageBox.confirm(`确定删除简历 "${fileName}" 吗？`, '删除确认', {
      confirmButtonText: '删除',
      cancelButtonText: '取消',
      type: 'warning',
    })
    await resumeStore.deleteResume(id)
    ElMessage.success('删除成功')
  } catch {
    // 取消
  }
}
</script>
