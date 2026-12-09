import { defineStore } from 'pinia'
import { computed, ref } from 'vue'
import type { LoginVO, UserVO } from '@/api/auth'
import {
  getMe,
  loginByCode,
  loginByPassword,
  logoutAllApi,
  logoutApi,
  register as registerApi,
} from '@/api/auth'

const TOKEN_KEY = 'noframe_token'
const USER_KEY = 'noframe_user'

function readUser(): UserVO | null {
  try {
    const raw = localStorage.getItem(USER_KEY)
    return raw ? (JSON.parse(raw) as UserVO) : null
  } catch {
    return null
  }
}

export const useAuthStore = defineStore('auth', () => {
  const token = ref(localStorage.getItem(TOKEN_KEY) || '')
  const user = ref<UserVO | null>(readUser())
  const loading = ref(false)

  const isLoggedIn = computed(() => !!token.value)
  const isAdmin = computed(() => user.value?.roles?.some((role) => role === 'ADMIN' || role === 'SUPER_ADMIN') ?? false)
  const displayName = computed(() => user.value?.nickname || user.value?.email || '访客')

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

  async function loginWithPassword(account: string, password: string) {
    loading.value = true
    try {
      const data = await loginByPassword({ account, password })
      setSession(data)
      return data
    } finally {
      loading.value = false
    }
  }

  async function loginWithCode(email: string, code: string) {
    loading.value = true
    try {
      const data = await loginByCode({ email, code })
      setSession(data)
      return data
    } finally {
      loading.value = false
    }
  }

  async function register(payload: { email: string; username: string; code: string; password: string; nickname?: string }) {
    loading.value = true
    try {
      const data = await registerApi(payload)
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
      // 忽略退出接口异常，本地状态仍需清理
    } finally {
      clearSession()
    }
  }

  async function logoutAll() {
    try {
      if (token.value) await logoutAllApi()
    } catch {
      // 忽略退出接口异常，本地状态仍需清理
    } finally {
      clearSession()
    }
  }

  return {
    token,
    user,
    loading,
    isLoggedIn,
    isAdmin,
    displayName,
    setSession,
    clearSession,
    loginWithPassword,
    loginWithCode,
    register,
    fetchMe,
    logout,
    logoutAll,
  }
})
