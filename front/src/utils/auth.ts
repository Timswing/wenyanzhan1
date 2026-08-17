import type { Role } from '@/types'

const TOKEN_KEY = 'token'
const ROLE_KEY = 'role'
const NAME_KEY = 'student_name'

/** 读取 token */
export function getToken(): string | null {
  return localStorage.getItem(TOKEN_KEY)
}

/** 读取身份 */
export function getRole(): Role | null {
  const r = localStorage.getItem(ROLE_KEY)
  return r === 'student' || r === 'teacher' ? r : null
}

/** 读取姓名（学生/教师登录名，用于仪表盘问候） */
export function getUserName(): string | null {
  return localStorage.getItem(NAME_KEY)
}

/** 是否已登录 */
export function isLoggedIn(): boolean {
  return !!getToken()
}

/** 设置登录态（登录成功后调用，student_name 可为空） */
export function setAuth(token: string, role: Role, student_name?: string): void {
  localStorage.setItem(TOKEN_KEY, token)
  localStorage.setItem(ROLE_KEY, role)
  if (student_name != null) {
    localStorage.setItem(NAME_KEY, student_name)
  }
}

/** 清除登录态（退出登录时调用） */
export function clearAuth(): void {
  localStorage.removeItem(TOKEN_KEY)
  localStorage.removeItem(ROLE_KEY)
  localStorage.removeItem(NAME_KEY)
}
