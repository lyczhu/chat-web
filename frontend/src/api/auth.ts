import { http } from '@/utils/http'
import type { LoginRequest, RegisterRequest, AuthResponse } from '@/types/auth'

export const authApi = {
  login: (data: LoginRequest): Promise<AuthResponse> => {
    return http.post('/auth/login', data)
  },

  register: (data: RegisterRequest): Promise<AuthResponse> => {
    return http.post('/auth/register', data)
  },

  sendCaptcha: (target: string, type: string): Promise<void> => {
    return http.post('/auth/captcha', null, {
      params: { target, type }
    })
  },

  sendResetPasswordCode: (email: string): Promise<void> => {
    return http.post('/auth/send-reset-code', { email })
  },

  verifyResetPasswordCode: (email: string, code: string): Promise<{ token: string }> => {
    return http.post('/auth/verify-reset-code', { email, code })
  },

  resetPassword: (email: string, code: string, newPassword: string): Promise<void> => {
    return http.post('/auth/reset-password', { email, code, newPassword })
  },

  getCurrentUser: (): Promise<AuthResponse['user']> => {
    return http.get('/auth/me')
  },

  logout: (): Promise<void> => {
    return http.post('/auth/logout')
  }
}
