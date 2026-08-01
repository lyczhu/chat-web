import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import type { Ref } from 'vue'
import { authApi } from '@/api/auth'
import type { LoginRequest, RegisterRequest, AuthResponse } from '@/types/auth'
import type { UserInfo } from '@/types/user'
import { logger } from '@/utils/logger'
import { STORAGE_KEYS } from '@/constants'

export const useAuthStore = defineStore('auth', () => {
  const token: Ref<string | null> = ref(localStorage.getItem(STORAGE_KEYS.TOKEN))
  const user: Ref<AuthResponse['user'] | null> = ref(null)

  const isAuthenticated = computed(() => !!token.value)
  const currentUser = computed(() => user.value)

  const loadUserFromStorage = () => {
    const storedUser = localStorage.getItem(STORAGE_KEYS.USER)
    if (storedUser) {
      try {
        user.value = JSON.parse(storedUser)
      } catch (error) {
        // localStorage 数据损坏时清理，避免白屏
        logger.error('解析存储的用户信息失败:', error)
        localStorage.removeItem(STORAGE_KEYS.USER)
      }
    }
  }

  loadUserFromStorage()

  // 统一的用户信息更新入口，由其他 store 调用，避免跨 store 直接赋值
  const setUser = (userInfo: UserInfo) => {
    user.value = userInfo
    localStorage.setItem(STORAGE_KEYS.USER, JSON.stringify(userInfo))
  }

  const login = async (loginData: LoginRequest) => {
    try {
      const data = await authApi.login(loginData)

      token.value = data.token
      user.value = data.user

      localStorage.setItem(STORAGE_KEYS.TOKEN, data.token)
      localStorage.setItem(STORAGE_KEYS.USER, JSON.stringify(data.user))

      return { success: true }
    } catch (error: any) {
      const message = error?.response?.data?.message || error.message || '登录失败'
      return { success: false, message }
    }
  }

  const register = async (registerData: RegisterRequest) => {
    try {
      const data = await authApi.register(registerData)

      token.value = data.token
      user.value = data.user

      localStorage.setItem(STORAGE_KEYS.TOKEN, data.token)
      localStorage.setItem(STORAGE_KEYS.USER, JSON.stringify(data.user))

      return { success: true }
    } catch (error: any) {
      return { success: false, message: error.message || '注册失败' }
    }
  }

  // 同步清理前端状态，供 401 拦截器调用（不调后端，避免死循环）
  const clearLocalAuth = () => {
    token.value = null
    user.value = null
    localStorage.removeItem(STORAGE_KEYS.TOKEN)
    localStorage.removeItem(STORAGE_KEYS.USER)
  }

  const logout = async () => {
    // 调用后端登出接口，使服务端 token 失效；即使失败也继续清理前端状态
    try {
      await authApi.logout()
    } catch (_error) {
      // 忽略后端登出失败，继续清理本地凭证
    }
    clearLocalAuth()
  }

  const fetchCurrentUser = async () => {
    try {
      const data = await authApi.getCurrentUser()
      setUser(data)
      return { success: true }
    } catch (error: any) {
      return { success: false, message: error.message || '获取用户信息失败' }
    }
  }

  const sendCaptcha = async (target: string, type: string) => {
    try {
      await authApi.sendCaptcha(target, type)
      return { success: true }
    } catch (error: any) {
      return { success: false, message: error.message || '发送验证码失败' }
    }
  }

  const resetPassword = async (account: string, captcha: string, newPassword: string) => {
    try {
      await authApi.resetPassword(account, captcha, newPassword)
      return { success: true }
    } catch (error: any) {
      return { success: false, message: error.message || '重置密码失败' }
    }
  }

  return {
    token,
    user,
    isAuthenticated,
    currentUser,
    login,
    register,
    logout,
    clearLocalAuth,
    setUser,
    fetchCurrentUser,
    sendCaptcha,
    resetPassword,
    loadUserFromStorage
  }
})
