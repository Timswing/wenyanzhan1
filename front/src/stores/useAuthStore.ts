import { defineStore } from 'pinia'
import { ref } from 'vue'
import { getToken, getRole, setAuth, clearAuth } from '@/utils/auth'

export interface UserInfo {
  id: number
  name: string
  avatar?: string
  email?: string
}

export const useAuthStore = defineStore('auth', () => {
  const token = ref<string>(getToken() || '')
  const role = ref<string>(getRole() || '')
  const userInfo = ref<UserInfo | null>(loadUserInfo())

  function login(payload: { token: string; role: string; userInfo: UserInfo }): void {
    token.value = payload.token
    role.value = payload.role
    setAuth(payload.token, payload.role as 'student' | 'teacher')
    userInfo.value = payload.userInfo
    localStorage.setItem('userInfo', JSON.stringify(payload.userInfo))
  }

  function logout(): void {
    token.value = ''
    role.value = ''
    userInfo.value = null
    clearAuth()
    localStorage.removeItem('userInfo')
  }

  function setAuthState(t: string, r: string): void {
    token.value = t
    role.value = r
    setAuth(t, r as 'student' | 'teacher')
  }

  return { token, role, userInfo, login, logout, setAuthState }
})

function loadUserInfo(): UserInfo | null {
  try {
    const raw = localStorage.getItem('userInfo')
    return raw ? (JSON.parse(raw) as UserInfo) : null
  } catch {
    return null
  }
}
