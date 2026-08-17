import 'vue-router'

declare module 'vue-router' {
  interface RouteMeta {
    /** 是否需要登录 */
    requiresAuth?: boolean
    /** 归属端：学生 / 教师 */
    role?: 'student' | 'teacher'
    /** 页面标题 */
    title?: string
  }
}
