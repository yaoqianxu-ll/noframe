import { defineStore } from 'pinia'
import { computed, ref } from 'vue'
import type { LoginVO, UserVO } from '@/api/auth'
import { getMe, loginByPassword, logoutApi } from '@/api/auth'

const TOKEN_KEY = 'noframe_admin_token'
const USER_KEY = 'noframe_admin_user'

function readUser(): UserVO | null {
  try {
    const raw = localStorage.getItem(USER_KEY)
    return raw ? (JSON.parse(raw) as UserVO) : null
  } catch {
    return null
  }
}

export const useAdminAuthStore = defineStore('admin-auth', () => {
  const token = ref(localStorage.getItem(TOKEN_KEY) || '')
  const user = ref<UserVO | null>(readUser())
  const loading = ref(false)

  const isLoggedIn = computed(() => !!token.value)
  const isSuperAdmin = computed(() => user.value?.roles?.includes('SUPER_ADMIN') ?? false)
  const displayName = computed(() => user.value?.nickname || user.value?.email || '管理员')

  function setSession(data: LoginVO) {
    token.value = data.token
    user.value = data.user
    localStorage.setItem(TOKEN_KEY, data.token)
    localStorage.setItem(USER_KEY, JSON.stringify(data.user))
  }

  function clearSession() {
    token.value = ''
    user.value = null
    localStorage.removeItem(TOKEN_KEY)
    localStorage.removeItem(USER_KEY)
  }

  async function login(email: string, password: string) {
    loading.value = true
    try {
      const data = await loginByPassword({ email, password })
      const roles = data.user.roles || []
      if (!roles.includes('ADMIN') && !roles.includes('SUPER_ADMIN')) {
        throw new Error('该账号没有后台访问权限')
      }
      setSession(data)
      return data
    } finally {
      loading.value = false
    }
  }

  async function fetchMe() {
    if (!token.value) return null
    try {
      const data = await getMe()
      user.value = data
      localStorage.setItem(USER_KEY, JSON.stringify(data))
      return data
    } catch {
      clearSession()
      return null
    }
  }

  async function logout() {
    try {
      if (token.value) await logoutApi()
    } catch {
      // 忽略异常
    } finally {
      clearSession()
    }
  }

  return {
    token,
    user,
    loading,
    isLoggedIn,
    isSuperAdmin,
    displayName,
    setSession,
    clearSession,
    login,
    fetchMe,
    logout,
  }
})
