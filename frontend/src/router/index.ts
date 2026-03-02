import { createRouter, createWebHistory } from 'vue-router'
import type { RouteRecordRaw } from 'vue-router'

const routes: RouteRecordRaw[] = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/pages/Login.vue'),
    meta: { requiresAuth: false, title: '登录' },
  },
  {
    path: '/register',
    name: 'Register',
    component: () => import('@/pages/Register.vue'),
    meta: { requiresAuth: false, title: '注册' },
  },
  {
    path: '/',
    name: 'Dashboard',
    component: () => import('@/pages/Dashboard.vue'),
    meta: { requiresAuth: true, title: '工作台' },
  },
  {
    path: '/interview',
    name: 'InterviewMode',
    component: () => import('@/pages/InterviewMode.vue'),
    meta: { requiresAuth: true, title: '面试模式' },
  },
  {
    path: '/resumes',
    name: 'ResumeManagement',
    component: () => import('@/pages/ResumeManagement.vue'),
    meta: { requiresAuth: true, title: '简历管理' },
  },
  {
    path: '/companies',
    name: 'CompanyManagement',
    component: () => import('@/pages/CompanyManagement.vue'),
    meta: { requiresAuth: true, title: '公司管理' },
  },
  {
    path: '/history',
    name: 'InterviewHistory',
    component: () => import('@/pages/InterviewHistory.vue'),
    meta: { requiresAuth: true, title: '面试记录' },
  },
  {
    path: '/knowledge',
    name: 'KnowledgeBase',
    component: () => import('@/pages/KnowledgeBase.vue'),
    meta: { requiresAuth: true, title: '知识库' },
  },
  {
    path: '/profile',
    name: 'UserProfile',
    component: () => import('@/pages/UserProfile.vue'),
    meta: { requiresAuth: true, title: '个人设置' },
  },
]

const router = createRouter({
  history: createWebHistory(),
  routes,
})

// 路由守卫
router.beforeEach((to, _from, next) => {
  const token = localStorage.getItem('token')
  document.title = `${to.meta.title || ''} - AI面试助手`

  if (to.meta.requiresAuth !== false && !token) {
    next({ name: 'Login', query: { redirect: to.fullPath } })
  } else if ((to.name === 'Login' || to.name === 'Register') && token) {
    next({ name: 'Dashboard' })
  } else {
    next()
  }
})

export default router
