<template>
  <!-- 无需布局的页面（登录/注册） -->
  <router-view v-if="isAuthPage" />

  <!-- 带侧边栏布局的页面 -->
  <div v-else class="app-layout">
    <aside class="app-sidebar">
      <div class="logo">AI 面试助手</div>
      <el-menu
        :default-active="currentRoute"
        router
        background-color="transparent"
        text-color="rgba(255,255,255,0.7)"
        active-text-color="#409eff"
      >
        <el-menu-item index="/">
          <el-icon><HomeFilled /></el-icon>
          <span>工作台</span>
        </el-menu-item>
        <el-menu-item index="/interview">
          <el-icon><Microphone /></el-icon>
          <span>面试模式</span>
        </el-menu-item>
        <el-menu-item index="/resumes">
          <el-icon><Document /></el-icon>
          <span>简历管理</span>
        </el-menu-item>
        <el-menu-item index="/companies">
          <el-icon><OfficeBuilding /></el-icon>
          <span>公司管理</span>
        </el-menu-item>
        <el-menu-item index="/history">
          <el-icon><Clock /></el-icon>
          <span>面试记录</span>
        </el-menu-item>
        <el-menu-item index="/knowledge">
          <el-icon><Collection /></el-icon>
          <span>知识库</span>
        </el-menu-item>
        <el-menu-item index="/profile">
          <el-icon><User /></el-icon>
          <span>个人设置</span>
        </el-menu-item>
      </el-menu>
      <div class="sidebar-bottom" @click="handleLogout">退出登录</div>
    </aside>
    <main class="app-main">
      <header class="app-header">
        <span class="page-title">{{ currentPageTitle }}</span>
        <div style="display:flex;align-items:center;gap:12px">
          <span style="font-size:14px;color:#606266">{{ currentUser?.username }}</span>
          <el-avatar :size="32">{{ currentUser?.username?.charAt(0)?.toUpperCase() }}</el-avatar>
        </div>
      </header>
      <div class="app-content">
        <router-view />
      </div>
    </main>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/authStore'

const route = useRoute()
const router = useRouter()
const authStore = useAuthStore()

const isAuthPage = computed(() => {
  return route.name === 'Login' || route.name === 'Register'
})

const currentRoute = computed(() => route.path)
const currentPageTitle = computed(() => (route.meta.title as string) || '')
const currentUser = computed(() => authStore.user)

function handleLogout() {
  authStore.logout()
  router.push('/login')
}
</script>
