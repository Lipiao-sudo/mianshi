<template>
  <div>
    <div class="page-card">
      <div class="card-header">
        <h3>公司信息管理</h3>
        <el-button type="primary" @click="openDialog()">
          <el-icon><Plus /></el-icon>
          添加公司
        </el-button>
      </div>

      <el-table :data="companyStore.companies" v-loading="companyStore.loading" empty-text="暂无公司信息">
        <el-table-column prop="companyName" label="公司名称" min-width="160" />
        <el-table-column prop="industry" label="行业" width="120">
          <template #default="{ row }">
            <el-tag v-if="row.industry" size="small">{{ row.industry }}</el-tag>
            <span v-else style="color: var(--text-secondary)">-</span>
          </template>
        </el-table-column>
        <el-table-column prop="createdAt" label="创建时间" width="170">
          <template #default="{ row }">
            {{ formatTime(row.createdAt) }}
          </template>
        </el-table-column>
        <el-table-column label="操作" width="200" align="center">
          <template #default="{ row }">
            <el-button size="small" @click="openDialog(row)">编辑</el-button>
            <el-button size="small" type="primary" @click="viewDetail(row.id)">查看</el-button>
            <el-button size="small" type="danger" @click="handleDelete(row.id, row.companyName)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <!-- 新增/编辑弹窗 -->
    <el-dialog
      v-model="dialogVisible"
      :title="editingId ? '编辑公司信息' : '添加公司信息'"
      width="600px"
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="80px">
        <el-form-item label="公司名称" prop="companyName">
          <el-input v-model="form.companyName" placeholder="如：字节跳动" />
        </el-form-item>
        <el-form-item label="行业" prop="industry">
          <el-input v-model="form.industry" placeholder="如：互联网" />
        </el-form-item>
        <el-form-item label="官网" prop="website">
          <el-input v-model="form.website" placeholder="如：https://www.bytedance.com" />
        </el-form-item>
        <el-form-item label="公司简介" prop="companyInfo">
          <el-input
            v-model="form.companyInfo"
            type="textarea"
            :rows="6"
            placeholder="请输入公司简介、业务范围、企业文化等信息，AI 会据此生成更有针对性的回答"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="handleSave">保存</el-button>
      </template>
    </el-dialog>

    <!-- 详情弹窗 -->
    <el-dialog v-model="detailVisible" title="公司详情" width="600px">
      <div v-loading="detailLoading">
        <el-descriptions :column="1" border>
          <el-descriptions-item label="公司名称">{{ detailData?.companyName }}</el-descriptions-item>
          <el-descriptions-item label="行业">{{ detailData?.industry || '-' }}</el-descriptions-item>
          <el-descriptions-item label="官网">
            <a v-if="detailData?.website" :href="detailData.website" target="_blank">{{ detailData.website }}</a>
            <span v-else>-</span>
          </el-descriptions-item>
          <el-descriptions-item label="简介">
            <pre style="white-space: pre-wrap; margin: 0; line-height: 1.6">{{ detailData?.companyInfo || '暂无' }}</pre>
          </el-descriptions-item>
        </el-descriptions>
      </div>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { useCompanyStore } from '@/stores/companyStore'
import { companyService } from '@/services/companyService'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
import type { Company } from '@/types'

const companyStore = useCompanyStore()

const dialogVisible = ref(false)
const editingId = ref<number | null>(null)
const saving = ref(false)
const formRef = ref<FormInstance>()

const detailVisible = ref(false)
const detailLoading = ref(false)
const detailData = ref<Company | null>(null)

const form = reactive({
  companyName: '',
  companyInfo: '',
  industry: '',
  website: '',
})

const rules: FormRules = {
  companyName: [{ required: true, message: '请输入公司名称', trigger: 'blur' }],
}

onMounted(() => {
  companyStore.fetchCompanies()
})

function formatTime(dateStr: string) {
  if (!dateStr) return '-'
  return new Date(dateStr).toLocaleString('zh-CN', {
    year: 'numeric', month: '2-digit', day: '2-digit',
    hour: '2-digit', minute: '2-digit',
  })
}

function openDialog(company?: Company) {
  if (company) {
    editingId.value = company.id
    form.companyName = company.companyName
    form.companyInfo = company.companyInfo || ''
    form.industry = company.industry || ''
    form.website = company.website || ''
  } else {
    editingId.value = null
    form.companyName = ''
    form.companyInfo = ''
    form.industry = ''
    form.website = ''
  }
  dialogVisible.value = true
}

async function handleSave() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) return

  saving.value = true
  try {
    if (editingId.value) {
      await companyStore.updateCompany(editingId.value, { ...form })
      ElMessage.success('更新成功')
    } else {
      await companyStore.createCompany({ ...form })
      ElMessage.success('添加成功')
    }
    dialogVisible.value = false
  } catch {
    // 已处理
  } finally {
    saving.value = false
  }
}

async function viewDetail(id: number) {
  detailVisible.value = true
  detailLoading.value = true
  try {
    const res = await companyService.getDetail(id)
    detailData.value = res.data.data
  } catch {
    detailData.value = null
  } finally {
    detailLoading.value = false
  }
}

async function handleDelete(id: number, name: string) {
  try {
    await ElMessageBox.confirm(`确定删除公司 "${name}" 吗？`, '删除确认', {
      confirmButtonText: '删除',
      cancelButtonText: '取消',
      type: 'warning',
    })
    await companyStore.deleteCompany(id)
    ElMessage.success('删除成功')
  } catch {
    // 取消
  }
}
</script>
