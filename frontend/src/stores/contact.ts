import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import type { Ref } from 'vue'
import { contactApi } from '@/api/contact'
import { messageApi } from '@/api/message'
import { useMessageStore } from '@/stores/message'
import { logger } from '@/utils/logger'
import type { Contact, UserInfo } from '@/types/contact'

export const useContactStore = defineStore('contact', () => {
  const contacts: Ref<Contact[]> = ref([])
  const currentContact: Ref<Contact | null> = ref(null)
  const searchResults: Ref<UserInfo[]> = ref([])
  const isLoading: Ref<boolean> = ref(false)

  const unreadCount = computed(() => {
    return contacts.value.reduce((total, contact) => total + (contact.unreadCount || 0), 0)
  })

  const sortedContacts = computed(() => {
    return [...contacts.value].sort((a, b) => {
      const timeA = a.lastMessageTime ? new Date(a.lastMessageTime).getTime() : 0
      const timeB = b.lastMessageTime ? new Date(b.lastMessageTime).getTime() : 0
      return timeB - timeA
    })
  })

  const fetchContacts = async () => {
    try {
      isLoading.value = true
      const data = await contactApi.getContacts()
      contacts.value = data
      return { success: true }
    } catch (error: any) {
      return { success: false, message: error.message || '获取联系人失败' }
    } finally {
      isLoading.value = false
    }
  }

  const searchUsers = async (keyword: string) => {
    try {
      if (!keyword.trim()) {
        searchResults.value = []
        return { success: true }
      }

      const data = await contactApi.searchUsers(keyword)
      searchResults.value = data
      return { success: true }
    } catch (error: any) {
      return { success: false, message: error.message || '搜索用户失败' }
    }
  }

  const addContact = async (contactUserId: number, alias?: string) => {
    try {
      await contactApi.addContact(contactUserId, alias)
      await fetchContacts()
      return { success: true }
    } catch (error: any) {
      return { success: false, message: error.message || '添加联系人失败' }
    }
  }

  const deleteContact = async (contactUserId: number) => {
    try {
      await contactApi.deleteContact(contactUserId)
      contacts.value = contacts.value.filter(c => c.contactUserId !== contactUserId)

      if (currentContact.value?.contactUserId === contactUserId) {
        currentContact.value = null
        const messageStore = useMessageStore()
        messageStore.resetMessages()
      }

      return { success: true }
    } catch (error: any) {
      return { success: false, message: error.message || '删除联系人失败' }
    }
  }

  const setCurrentContact = (contact: Contact | null) => {
    currentContact.value = contact

    const messageStore = useMessageStore()
    messageStore.resetMessages()

    if (contact) {
      markContactAsRead(contact.contactUserId)
    }
  }

  const markContactAsRead = async (contactUserId: number) => {
    const contact = contacts.value.find(c => c.contactUserId === contactUserId)
    if (contact) {
      contact.unreadCount = 0
    }

    try {
      await messageApi.markMessagesAsRead(contactUserId)
    } catch (error) {
      logger.error('标记消息已读失败:', error)
    }
  }

  const updateContactLastMessage = (contactUserId: number, content: string) => {
    const contact = contacts.value.find(c => c.contactUserId === contactUserId)
    if (contact) {
      contact.lastMessageTime = new Date().toISOString()
      contact.lastMessageContent = content
    }
  }

  const incrementUnreadCount = (contactUserId: number) => {
    const contact = contacts.value.find(c => c.contactUserId === contactUserId)
    if (contact && contactUserId !== currentContact.value?.contactUserId) {
      contact.unreadCount = (contact.unreadCount || 0) + 1
    }
  }

  const clearSearchResults = () => {
    searchResults.value = []
  }

  const clearState = () => {
    contacts.value = []
    currentContact.value = null
    searchResults.value = []
    isLoading.value = false
  }

  return {
    contacts,
    currentContact,
    searchResults,
    isLoading,
    unreadCount,
    sortedContacts,
    fetchContacts,
    searchUsers,
    addContact,
    deleteContact,
    setCurrentContact,
    markContactAsRead,
    updateContactLastMessage,
    incrementUnreadCount,
    clearSearchResults,
    clearState
  }
})
