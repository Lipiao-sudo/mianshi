<template>
  <div>
    <div class="page-card">
      <div class="card-header" style="display: flex; justify-content: space-between; align-items: center">
        <h3>知识库</h3>
        <el-input
          v-model="searchKeyword"
          placeholder="搜索问题..."
          style="width: 260px"
          clearable
          :prefix-icon="Search"
        />
      </div>

      <div v-loading="loading">
        <div v-if="filteredItems.length === 0" style="text-align: center; padding: 60px 0; color: var(--text-secondary)">
          <el-icon :size="48" style="margin-bottom: 12px"><Collection /></el-icon>
          <div>{{ searchKeyword ? '没有匹配的结果' : '知识库暂无内容，请在面试记录中收藏问题' }}</div>
        </div>

        <div v-for="item in filteredItems" :key="item.id" class="knowledge-item">
          <div class="knowledge-header">
            <el-tag size="small" type="primary">
              {{ item.sessionNumber }} #Q{{ item.questionIndex }}
            </el-tag>
            <el-button size="small" type="danger" text @click="handleRemove(item)">
              <el-icon><Delete /></el-icon>
              删除
            </el-button>
          </div>
          <div class="knowledge-question">{{ item.questionText }}</div>
          <div v-if="item.answerText" class="knowledge-answer">
            <div
              class="answer-content"
              :class="{ collapsed: !item._expanded }"
            >
              {{ item.answerText }}
            </div>
            <el-button
              v-if="item.answerText && item.answerText.length > 200"
              size="small"
              text
              type="primary"
              @click="item._expanded = !item._expanded"
            >
              {{ item._expanded ? '收起' : '展开全文' }}
            </el-button>
          </div>
          <div v-else class="knowledge-answer" style="color: var(--text-secondary)">（无回答）</div>
        </div>
      </div>

      <div style="display: flex; justify-content: center; margin-top: 20px">
        <el-pagination
          v-model:current-page="page"
          :page-size="pageSize"
          :total="total"
          layout="prev, pager, next, total"
          @current-change="fetchList"
        />
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { Search } from '@element-plus/icons-vue'
import { knowledgeService } from '@/services/knowledgeService'
import { ElMessage, ElMessageBox } from 'element-plus'

interface KnowledgeItem {
  id: number
  questionId: number | null
  sessionId: number | null
  questionText: string
  answerText: string | null
  sessionNumber: string
  questionIndex: number
  notes: string | null
  createdAt: string
  _expanded?: boolean
}

const loading = ref(false)
const items = ref<KnowledgeItem[]>([])
const page = ref(1)
const pageSize = 20
const total = ref(0)
const searchKeyword = ref('')

const filteredItems = computed(() => {
  if (!searchKeyword.value.trim()) return items.value
  const keyword = searchKeyword.value.toLowerCase()
  return items.value.filter(
    (item) =>
      item.questionText.toLowerCase().includes(keyword) ||
      (item.answerText && item.answerText.toLowerCase().includes(keyword)) ||
      item.sessionNumber.toLowerCase().includes(keyword)
  )
})

async function fetchList() {
  loading.value = true
  try {
    const res = await knowledgeService.getList(page.value, pageSize)
    items.value = res.data.data.records.map((r: KnowledgeItem) => ({ ...r, _expanded: false }))
    total.value = res.data.data.total
  } catch {
    // 已处理
  } finally {
    loading.value = false
  }
}

async function handleRemove(item: KnowledgeItem) {
  try {
    await ElMessageBox.confirm('确定要从知识库中删除这条记录吗？', '删除确认', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning',
    })
  } catch {
    return
  }

  try {
    await knowledgeService.remove(item.id)
    ElMessage.success('已从知识库删除')
    fetchList()
  } catch {
    // 已处理
  }
}

onMounted(() => {
  fetchList()
})
</script>

<style scoped>
.knowledge-item {
  padding: 16px;
  border: 1px solid var(--border-color);
  border-radius: 8px;
  margin-bottom: 12px;
  transition: box-shadow 0.2s;
}

.knowledge-item:hover {
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);
}

.knowledge-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8px;
}

.knowledge-question {
  font-size: 15px;
  font-weight: 600;
  color: var(--text-primary);
  margin-bottom: 8px;
  line-height: 1.5;
}

.knowledge-answer {
  font-size: 14px;
  color: var(--text-secondary);
  line-height: 1.6;
}

.answer-content {
  white-space: pre-wrap;
}

.answer-content.collapsed {
  max-height: 120px;
  overflow: hidden;
  position: relative;
}

.answer-content.collapsed::after {
  content: '';
  position: absolute;
  bottom: 0;
  left: 0;
  right: 0;
  height: 40px;
  background: linear-gradient(transparent, white);
}
</style>
