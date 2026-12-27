import { defineStore } from 'pinia'
import { computed, ref } from 'vue'
import type { LoginVO, UserVO } from '@/api/auth'
import { adminLogin, adminLogin2fa, getMe, logoutApi, recoverTwoFactor } from '@/api/auth'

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
  const isReadOnly = computed(() => {
    const roles = user.value?.roles || []
    return roles.includes('READONLY') && !roles.includes('ADMIN') && !roles.includes('SUPER_ADMIN')
  })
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

  function applyLogin(data: LoginVO) {
    const roles = data.user?.roles || []
    if (!roles.includes('ADMIN') && !roles.includes('SUPER_ADMIN') && !roles.includes('READONLY')) {
      throw new Error('该账号没有后台访问权限')
    }
    setSession(data)
  }

  async function login(username: string, password: string) {
    loading.value = true
    try {
      const data = await adminLogin({ username, password })
      if (data.require2fa) {
        return data
      }
      applyLogin(data)
      return data
    } finally {
      loading.value = false
    }
  }

  async function verify2fa(challengeToken: string, code: string) {
    loading.value = true
    try {
      const data = await adminLogin2fa({ challengeToken, code })
      applyLogin(data)
      return data
    } finally {
      loading.value = false
    }
  }

  async function recover2fa(challengeToken: string, code: string) {
    loading.value = true
    try {
      const data = await recoverTwoFactor({ challengeToken, code })
      applyLogin(data)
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
    isReadOnly,
    displayName,
    setSession,
    clearSession,
    login,
    verify2fa,
    recover2fa,
    fetchMe,
    logout,
  }
})
