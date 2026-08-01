export interface UserProfile {
  nickname: string
  email: string
  gender: 'MALE' | 'FEMALE' | 'UNKNOWN'
  birthday?: string
  bio?: string
  avatar?: string
}

export interface PasswordChangeRequest {
  oldPassword: string
  newPassword: string
}
