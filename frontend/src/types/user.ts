/**
 * 统一的用户信息类型定义
 * 同时用于 auth（登录返回的当前用户）与 contact（搜索用户结果）
 */

export interface UserInfo {
  id: number
  username: string
  nickname: string
  phone?: string
  email?: string
  avatarUrl: string
  gender?: 'MALE' | 'FEMALE' | 'UNKNOWN'
  birthday?: string
  bio?: string
  avatar?: string
}
