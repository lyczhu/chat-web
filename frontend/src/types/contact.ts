import type { UserInfo } from '@/types/user'

// 与后端 com.lawyus.chatweb.entity.ContactStatus 枚举名对齐
export type ContactStatus = 'DELETED' | 'ACTIVE' | 'PENDING'

export interface Contact {
  id: number
  contactUserId: number
  contactUsername: string
  contactNickname: string
  contactAvatar: string
  alias?: string
  status: ContactStatus
  unreadCount: number
  lastMessageTime?: string
  lastMessageContent?: string
  createdAt: string
  updatedAt: string
}

// 复用统一用户信息类型
export type { UserInfo }

export interface AddContactRequest {
  contactUserId: number
  alias?: string
}
