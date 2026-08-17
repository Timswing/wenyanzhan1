import { defineStore } from 'pinia'
import { ref, computed } from 'vue'

export interface UserInfo {
  id: number
  name: string
  avatar?: string
  email?: string
}

export const useUserStore = defineStore('user', () => {
  const userInfo = ref<UserInfo | null>(loadUserInfo())

  const isLoggedIn = computed(() => !!userInfo.value?.id)

  function setUser(info: UserInfo): void {
    userInfo.value = info
    localStorage.setItem('userInfo', JSON.stringify(info))
  }

  function clearUser(): void {
    userInfo.value = null
    localStorage.removeItem('userInfo')
  }

  function updateUser(patch: Partial<UserInfo>): void {
    if (!userInfo.value) return
    userInfo.value = { ...userInfo.value, ...patch }
    localStorage.setItem('userInfo', JSON.stringify(userInfo.value))
  }

  return { userInfo, isLoggedIn, setUser, clearUser, updateUser }
})

function loadUserInfo(): UserInfo | null {
  try {
    const raw = localStorage.getItem('userInfo')
    return raw ? (JSON.parse(raw) as UserInfo) : null
  } catch {
    return null
  }
}
