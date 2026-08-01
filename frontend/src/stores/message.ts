import { defineStore } from 'pinia'
import { ref } from 'vue'
import type { Ref } from 'vue'
import { messageApi } from '@/api/message'
import { useContactStore } from '@/stores/contact'
import type { ChatMessage, MessageStatus } from '@/types/message'
import { MESSAGE_PAGE_SIZE, TEMP_MESSAGE_MATCH_WINDOW_MS } from '@/constants'

export const useMessageStore = defineStore('message', () => {
  const messages: Ref<ChatMessage[]> = ref([])
  const isLoading: Ref<boolean> = ref(false)
  const hasMoreMessages: Ref<boolean> = ref(true)
  const currentPage: Ref<number> = ref(0)

  const fetchMessages = async (page = 0) => {
    const contactStore = useContactStore()
    if (!contactStore.currentContact || isLoading.value) {
      return { success: false, message: '无当前联系人或正在加载' }
    }

    try {
      isLoading.value = true
      const data = await messageApi.getMessageHistory(
        contactStore.currentContact.contactUserId,
        page,
        MESSAGE_PAGE_SIZE
      )

      const sortedMessages = [...data].sort((a, b) =>
        new Date(a.createdAt).getTime() - new Date(b.createdAt).getTime()
      )

      if (page === 0) {
        messages.value = sortedMessages
      } else {
        messages.value = [...sortedMessages, ...messages.value]
      }

      hasMoreMessages.value = data.length === MESSAGE_PAGE_SIZE
      currentPage.value = page

      return { success: true }
    } catch (error: any) {
      return { success: false, message: error.message || '获取消息失败' }
    } finally {
      isLoading.value = false
    }
  }

  const loadMoreMessages = async () => {
    if (hasMoreMessages.value && !isLoading.value) {
      return await fetchMessages(currentPage.value + 1)
    }
    return { success: false, message: '没有更多消息' }
  }

  const addMessage = (message: ChatMessage) => {
    const contactStore = useContactStore()
    const currentContact = contactStore.currentContact

    // 真实消息（id > 0）到来时，尝试匹配并替换临时消息（id < 0）
    if (message.id > 0) {
      const tempIndex = messages.value.findIndex(m =>
        m.id < 0 &&
        m.senderId === message.senderId &&
        m.receiverId === message.receiverId &&
        m.content === message.content &&
        Math.abs(new Date(m.createdAt).getTime() - new Date(message.createdAt).getTime()) < TEMP_MESSAGE_MATCH_WINDOW_MS
      )
      if (tempIndex !== -1) {
        messages.value[tempIndex] = message
        return
      }
    }

    // id 去重
    const existingIndex = messages.value.findIndex(m => m.id === message.id)
    if (existingIndex !== -1) {
      messages.value[existingIndex] = message
      return
    }

    // 只有属于当前会话的消息才加入 messages 数组
    const isCurrentConversation = currentContact !== null &&
      (message.senderId === currentContact.contactUserId ||
        message.receiverId === currentContact.contactUserId)

    if (isCurrentConversation) {
      const messageTime = new Date(message.createdAt).getTime()
      let insertIndex = messages.value.length

      for (let i = messages.value.length - 1; i >= 0; i--) {
        if (new Date(messages.value[i].createdAt).getTime() <= messageTime) {
          insertIndex = i + 1
          break
        }
        insertIndex = i
      }

      messages.value.splice(insertIndex, 0, message)
    }

    // 始终更新联系人最后消息 + 未读数
    const contact = contactStore.contacts.find(c =>
      c.contactUserId === message.senderId || c.contactUserId === message.receiverId
    )

    if (contact) {
      contactStore.updateContactLastMessage(
        message.senderId === contact.contactUserId ? message.senderId : message.receiverId,
        message.content
      )

      if (message.senderId !== currentContact?.contactUserId) {
        contactStore.incrementUnreadCount(contact.contactUserId)
      }
    }
  }

  const replaceTempMessage = (tempId: number, realMessage: ChatMessage) => {
    const index = messages.value.findIndex(m => m.id === tempId)
    if (index !== -1) {
      messages.value[index] = realMessage
    }
  }

  const updateMessageStatus = (messageId: number, status: MessageStatus) => {
    const message = messages.value.find(m => m.id === messageId)
    if (message) {
      message.status = status
    }
  }

  const resetMessages = () => {
    messages.value = []
    currentPage.value = 0
    hasMoreMessages.value = true
  }

  const clearState = () => {
    messages.value = []
    isLoading.value = false
    hasMoreMessages.value = true
    currentPage.value = 0
  }

  return {
    messages,
    isLoading,
    hasMoreMessages,
    currentPage,
    fetchMessages,
    loadMoreMessages,
    addMessage,
    replaceTempMessage,
    updateMessageStatus,
    resetMessages,
    clearState
  }
})
