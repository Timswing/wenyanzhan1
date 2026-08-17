import { createRouter, createWebHistory, type RouteRecordRaw } from 'vue-router'
import { getRole, isLoggedIn } from '@/utils/auth'

const routes: RouteRecordRaw[] = [
  // 根路径：按当前身份动态重定向
  {
    path: '/',
    redirect: () => {
      const role = getRole()
      if (role === 'teacher') return '/teacher/classes'
      if (role === 'student') return '/student/dashboard'
      return '/student/login'
    },
  },

  // 学生端（UserShell 提供统一外壳 + 悬浮退出按钮）
  {
    path: '/student',
    component: () => import('@/components/UserShell.vue'),
    children: [
      {
        path: 'login',
        component: () => import('@/views/student/LoginView.vue'),
        meta: { requiresAuth: false, role: 'student', title: '学生登录' },
      },
      {
        path: 'dashboard',
        component: () => import('@/views/student/DashboardView.vue'),
        meta: { requiresAuth: true, role: 'student', title: '学习仪表盘' },
      },
      {
        path: 'words',
        component: () => import('@/views/student/WordsView.vue'),
        meta: { requiresAuth: true, role: 'student', title: '词汇学习' },
      },
      {
        path: 'quiz/:unitId',
        component: () => import('@/views/student/QuizView.vue'),
        meta: { requiresAuth: true, role: 'student', title: '单元闯关' },
      },
      {
        path: 'articles',
        component: () => import('@/views/student/ArticlesView.vue'),
        meta: { requiresAuth: true, role: 'student', title: '篇章列表' },
      },
      {
        path: 'recitation/:id',
        component: () => import('@/views/student/RecitationView.vue'),
        meta: { requiresAuth: true, role: 'student', title: '篇章填空练习' },
      },
      {
        path: 'practice',
        component: () => import('@/views/student/PracticeView.vue'),
        meta: { requiresAuth: true, role: 'student', title: '独立刷题' },
      },
      {
        path: 'wrong',
        component: () => import('@/views/student/WrongView.vue'),
        meta: { requiresAuth: true, role: 'student', title: '错题本' },
      },
      {
        path: 'review',
        component: () => import('@/views/student/ReviewView.vue'),
        meta: { requiresAuth: true, role: 'student', title: '复习任务' },
      },
      {
        path: 'profile',
        component: () => import('@/views/student/ProfileView.vue'),
        meta: { requiresAuth: true, role: 'student', title: '个人中心' },
      },
      {
        path: 'recitation-report',
        component: () => import('@/views/student/RecitationReport.vue'),
        meta: { requiresAuth: true, role: 'student', title: '背诵报告' },
      },
      {
        path: 'practice-report',
        component: () => import('@/views/student/PracticeReport.vue'),
        meta: { requiresAuth: true, role: 'student', title: '训练报告' },
      },
    ],
  },

  // 教师端（UserShell 提供统一外壳 + 悬浮退出按钮；教师从 /student/login 登录）
  {
    path: '/teacher',
    component: () => import('@/components/UserShell.vue'),
    children: [
      {
        path: 'classes',
        component: () => import('@/views/teacher/ClassesView.vue'),
        meta: { requiresAuth: true, role: 'teacher', title: '班级管理' },
      },
      {
        path: 'dashboard/:id',
        component: () => import('@/views/teacher/DashboardView.vue'),
        meta: { requiresAuth: true, role: 'teacher', title: '班级看板' },
      },
      {
        path: 'analysis/:id',
        component: () => import('@/views/teacher/AnalysisView.vue'),
        meta: { requiresAuth: true, role: 'teacher', title: '薄弱分析' },
      },
      {
        path: 'student/:id',
        component: () => import('@/views/teacher/StudentView.vue'),
        meta: { requiresAuth: true, role: 'teacher', title: '学生详情' },
      },
      {
        path: 'export',
        component: () => import('@/views/teacher/ExportView.vue'),
        meta: { requiresAuth: true, role: 'teacher', title: '数据导出' },
      },
      {
          path: 'content',
          component: () => import('@/views/teacher/ContentPublishView.vue'),
          meta: { requiresAuth: true, role: 'teacher', title: '内容发布管理' },
        },
        {
          path: 'profile',
          component: () => import('@/views/teacher/ProfileView.vue'),
          meta: { requiresAuth: true, role: 'teacher', title: '我的' },
        },
      ],
    },

  // 管理端
  {
    path: '/admin',
    children: [
      {
        path: 'teachers',
        component: () => import('@/views/admin/TeacherManage.vue'),
        meta: { requiresAuth: false, title: '教师账号管理' },
      },
      {
        path: 'contents',
        component: () => import('@/views/admin/ContentManage.vue'),
        meta: { requiresAuth: false, title: '全局内容管理' },
      },
      {
        path: 'config',
        component: () => import('@/views/admin/SystemConfig.vue'),
        meta: { requiresAuth: false, title: '系统参数配置' },
      },
      {
        path: 'audit',
        component: () => import('@/views/admin/AuditLog.vue'),
        meta: { requiresAuth: false, title: '审计日志' },
      },
    ],
  },

  // 兜底 404 → 根重定向
  { path: '/:pathMatch(.*)*', redirect: '/' },
]

export const router = createRouter({
  history: createWebHistory(),
  routes,
})

// 全局路由守卫
router.beforeEach((to) => {
  const { requiresAuth, role: routeRole } = to.meta
  const logged = isLoggedIn()
  const role = getRole()

  // 1. 未登录访问鉴权页 → 跳统一登录页（教师也从学生登录页登录）
  if (requiresAuth && !logged) {
    return { path: '/student/login', replace: true }
  }

  // 2. 已登录
  if (logged && role) {
    // 2a. 跨端访问（学生↔教师）→ 拦截，回自己端首页
    if (routeRole && routeRole !== role) {
      return { path: role === 'teacher' ? '/teacher/classes' : '/student/dashboard', replace: true }
    }
    // 2b. 已登录访问登录页 → 跳首页（replace，不叠加历史记录）
    if (to.path === '/student/login') {
      return { path: role === 'teacher' ? '/teacher/classes' : '/student/dashboard', replace: true }
    }
  }

  return true
})

export default router
