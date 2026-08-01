import { http } from '@/utils/http'
import type { AuthResponse } from '@/types/auth'
import type { UserProfile, PasswordChangeRequest } from '@/types/userProfile'
import type { UserInfo } from '@/types/user'

export const getUserProfile = (userId: number): Promise<UserInfo> => {
  return http.get(`/user/${userId}`)
}

export const updateUserProfile = (data: Partial<UserProfile>): Promise<AuthResponse['user']> => {
  return http.put('/user/profile', data)
}

export const changePassword = (data: PasswordChangeRequest): Promise<void> => {
  return http.put('/user/password', data)
}

export const uploadAvatar = (file: File): Promise<{ avatarUrl: string }> => {
  const formData = new FormData()
  formData.append('file', file)
  return http.post('/user/avatar', formData, {
    headers: { 'Content-Type': 'multipart/form-data' }
  })
}

export const userProfileApi = {
  checkUsername: (username: string): Promise<boolean> => {
    return http.get('/user/check-username', {
      params: { username }
    })
  },

  checkPhone: (phone: string): Promise<boolean> => {
    return http.get('/user/check-phone', {
      params: { phone }
    })
  },

  checkEmail: (email: string): Promise<boolean> => {
    return http.get('/user/check-email', {
      params: { email }
    })
  },

  updateProfile: (data: Partial<UserProfile>): Promise<AuthResponse['user']> => {
    return http.put('/user/profile', data)
  }
}
