import { http } from '@/utils/http'
import type { ChatMessage } from '@/types/message'

export const messageApi = {
  getMessageHistory: (
    contactUserId: number,
    page: number,
    size: number
  ): Promise<ChatMessage[]> => {
    return http.get('/chat/messages', {
      params: { contactUserId, page, size }
    })
  },

  getRecentMessages: (limit: number): Promise<ChatMessage[]> => {
    return http.get('/chat/messages/recent', {
      params: { limit }
    })
  },

  getUnreadMessageCount: (contactUserId: number): Promise<number> => {
    return http.get('/chat/messages/unread-count', {
      params: { contactUserId }
    })
  },

  markMessagesAsRead: (contactUserId: number): Promise<void> => {
    return http.post('/chat/messages/mark-read', null, {
      params: { contactUserId }
    })
  }
}
