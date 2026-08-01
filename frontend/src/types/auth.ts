import type { UserInfo } from '@/types/user'

export type { UserInfo }

export interface LoginRequest {
  account: string
  password: string
  rememberMe?: boolean
}

export interface RegisterRequest {
  username: string
  password: string
  phone?: string
  email?: string
  captcha?: string
  nickname?: string
}

export interface AuthResponse {
  token: string
  expiresIn: number
  user: UserInfo
}

export interface CaptchaRequest {
  target: string
  type: string
}

export interface ResetPasswordRequest {
  account: string
  captcha: string
  newPassword: string
}

export interface SendResetCodeRequest {
  email: string
}

export interface VerifyResetCodeRequest {
  email: string
  code: string
}

export interface ResetPasswordWithCodeRequest {
  email: string
  code: string
  newPassword: string
}

export interface VerifyResetCodeResponse {
  token: string
}
