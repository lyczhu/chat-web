import { http } from '@/utils/http'
import type { Contact, UserInfo } from '@/types/contact'

export const contactApi = {
  getContacts: (): Promise<Contact[]> => {
    return http.get('/chat/contacts')
  },

  searchUsers: (keyword: string): Promise<UserInfo[]> => {
    return http.get('/chat/contacts/search', {
      params: { keyword }
    })
  },

  addContact: (contactUserId: number, alias?: string): Promise<Contact> => {
    return http.post('/chat/contacts', null, {
      params: { contactUserId, alias }
    })
  },

  getPendingContactRequests: (): Promise<Contact[]> => {
    return http.get('/chat/contacts/pending')
  },

  getPendingRequestCount: (): Promise<number> => {
    return http.get('/chat/contacts/pending/count')
  },

  confirmContact: (contactUserId: number): Promise<Contact> => {
    return http.post(`/chat/contacts/${contactUserId}/confirm`)
  },

  rejectContact: (contactUserId: number): Promise<void> => {
    return http.post(`/chat/contacts/${contactUserId}/reject`)
  },

  deleteContact: (contactUserId: number): Promise<void> => {
    return http.delete(`/chat/contacts/${contactUserId}`)
  }
}
