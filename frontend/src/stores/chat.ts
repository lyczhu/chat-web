import { defineStore } from 'pinia'
import { ref } from 'vue'
import type { Ref } from 'vue'

export const useChatStore = defineStore('chat', () => {
  // 使用数组而非 Set，避免 Set 的方法调用不触发响应式更新
  const onlineUsers: Ref<number[]> = ref([])

  const setUserOnline = (userId: number) => {
    if (!onlineUsers.value.includes(userId)) {
      onlineUsers.value = [...onlineUsers.value, userId]
    }
  }

  const setUserOffline = (userId: number) => {
    onlineUsers.value = onlineUsers.value.filter(id => id !== userId)
  }

  const isUserOnline = (userId: number) => {
    return onlineUsers.value.includes(userId)
  }

  const clearState = () => {
    onlineUsers.value = []
  }

  return {
    onlineUsers,
    setUserOnline,
    setUserOffline,
    isUserOnline,
    clearState
  }
})
