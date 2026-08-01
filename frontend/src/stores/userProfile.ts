import { defineStore } from 'pinia'
import { userProfileApi } from '@/api/userProfile'
import { useAuthStore } from '@/stores/auth'
import type { UserProfile } from '@/types/userProfile'

export const useUserProfileStore = defineStore('userProfile', () => {
  const updateProfile = async (profileData: Partial<UserProfile>) => {
    try {
      const data = await userProfileApi.updateProfile(profileData)
      // 通过 authStore.setUser 统一更新用户信息 + 持久化，避免跨 store 直接赋值
      const authStore = useAuthStore()
      authStore.setUser(data)
      return { success: true }
    } catch (error: any) {
      return { success: false, message: error.message || '更新资料失败' }
    }
  }

  return {
    updateProfile
  }
})
