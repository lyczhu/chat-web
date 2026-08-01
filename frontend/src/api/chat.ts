import { http } from '@/utils/http'

export const chatApi = {
  getUserOnlineStatus: (userId: number): Promise<boolean> => {
    return http.get(`/chat/users/${userId}/online-status`)
  }
}
