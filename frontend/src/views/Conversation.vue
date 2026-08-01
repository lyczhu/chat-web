<template>
  <div class="conversation">
    <!-- 联系人信息头部 -->
    <div class="conversation-header">
      <div class="contact-info">
        <button
          class="back-btn"
          aria-label="返回联系人列表"
          @click="goBack"
        >
          <el-icon :size="18">
            <ArrowLeft />
          </el-icon>
        </button>
        <div class="avatar-wrap">
          <el-avatar 
            :size="40" 
            :src="currentContact?.contactAvatar || '/avatars/default-avatar.png'" 
          />
          <span
            class="presence-dot"
            :class="{ online: isContactOnline }"
          />
        </div>
        <div class="contact-details">
          <div class="contact-name">
            {{ contactDisplayName }}
          </div>
          <div
            class="contact-status"
            :class="{ online: isContactOnline }"
          >
            {{ isContactOnline ? '在线' : '离线' }}
          </div>
        </div>
      </div>
      <div class="header-actions">
        <el-dropdown @command="handleContactCommand">
          <el-button
            class="more-btn"
            text
            circle
          >
            <el-icon><More /></el-icon>
          </el-button>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="view-profile">
                <el-icon><User /></el-icon>查看资料
              </el-dropdown-item>
              <el-dropdown-item
                divided
                command="delete-contact"
              >
                <el-icon><Delete /></el-icon>删除联系人
              </el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </div>
    </div>

    <!-- 消息列表区域 -->
    <div class="messages-container">
      <div
        v-if="hasMoreMessages && !loading"
        class="load-more"
      >
        <el-button
          type="text"
          :loading="loadingMore"
          @click="loadMoreMessages"
        >
          加载更多消息
        </el-button>
      </div>

      <div
        ref="messagesRef"
        class="messages"
      >
        <div
          v-for="message in displayedMessages"
          :key="message.id"
          class="message-item"
          :class="{
            'sent': message.senderId === currentUserId,
            'received': message.senderId !== currentUserId,
            'unread': message.status === 'delivered' && message.receiverId === currentUserId
          }"
        >
          <!-- 发送者头像（接收到的消息） -->
          <div
            v-if="message.senderId !== currentUserId"
            class="message-avatar"
          >
            <el-avatar
              :size="32"
              :src="message.senderAvatar || '/avatars/default-avatar.png'"
            />
          </div>

          <!-- 消息内容 -->
          <div class="message-content">
            <div class="message-info">
              <span
                v-if="message.senderId !== currentUserId"
                class="sender-name"
              >
                {{ message.senderNickname || message.senderUsername }}
              </span>
              <span class="message-time">{{ formatMessageTime(message.createdAt) }}</span>
            </div>
            <div class="message-bubble">
              <div class="message-text">
                {{ message.content }}
              </div>
              <div class="message-status">
                <el-icon
                  v-if="message.senderId === currentUserId" 
                  :class="getStatusIconClass(message.status)"
                  size="12"
                >
                  <component :is="getStatusIcon(message.status)" />
                </el-icon>
              </div>
            </div>
          </div>

          <!-- 发送者头像（发送的消息） -->
          <div
            v-if="message.senderId === currentUserId"
            class="message-avatar"
          >
            <el-avatar
              :size="32"
              :src="authStore.user?.avatarUrl || '/avatars/default-avatar.png'"
            />
          </div>
        </div>
      </div>

      <!-- 正在输入提示 -->
      <transition name="typing-fade">
        <div
          v-if="isContactTyping"
          class="typing-indicator"
        >
          <div class="typing-dots">
            <div class="dot" /><div class="dot" /><div class="dot" />
          </div>
          <span class="typing-text">{{ contactDisplayName }} 正在输入</span>
        </div>
      </transition>

      <!-- 底部输入区域 -->
      <div class="message-input-area">
        <!-- Emoji选择器 -->
        <transition name="picker-slide">
          <div
            v-if="showEmojiPicker"
            class="emoji-picker"
          >
            <div class="emoji-grid">
              <span
                v-for="emoji in COMMON_EMOJIS"
                :key="emoji"
                class="emoji-item"
                @click="insertEmoji(emoji)"
              >
                {{ emoji }}
              </span>
            </div>
          </div>
        </transition>

        <div class="input-row">
          <button
            class="tool-btn"
            :class="{ active: showEmojiPicker }"
            aria-label="表情"
            @click="toggleEmojiPicker"
          >
            <span class="emoji-icon">😊</span>
          </button>
          <div class="input-wrapper">
            <el-input
              ref="messageInputRef"
              v-model="messageInput"
              type="textarea"
              :rows="2"
              :maxlength="MESSAGE_INPUT_MAX_LENGTH"
              placeholder="输入消息，Enter 发送"
              resize="none"
              @keydown.enter.exact.prevent="handleSendMessage"
              @input="handleTyping"
              @focus="scrollToBottom"
            />
          </div>
          <el-button
            type="primary"
            class="send-btn lx-btn-gradient"
            :disabled="!canSendMessage"
            :loading="sending"
            @click="handleSendMessage"
          >
            <el-icon v-if="!sending">
              <Promotion />
            </el-icon>
            发送
          </el-button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, onUnmounted, watch, nextTick } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import { useContactStore } from '@/stores/contact'
import { useMessageStore } from '@/stores/message'
import { useChatStore } from '@/stores/chat'
import { webSocketService } from '@/utils/websocket'
import { ElMessage, ElMessageBox } from 'element-plus'
import dayjs from 'dayjs'
import relativeTime from 'dayjs/plugin/relativeTime'
import 'dayjs/locale/zh-cn'
import type { ChatMessage, Receipt, TypingStatus } from '@/types/message'
import { More, User, Delete, Check, Timer, CircleCheck, ArrowLeft, Promotion } from '@element-plus/icons-vue'
import { logger } from '@/utils/logger'
import {
  COMMON_EMOJIS,
  MESSAGE_INPUT_MAX_LENGTH,
  TYPING_STATUS_TIMEOUT_MS,
  LOAD_MORE_SCROLL_RESET_DELAY_MS
} from '@/constants'

dayjs.extend(relativeTime)
dayjs.locale('zh-cn')

const route = useRoute()
const router = useRouter()
const authStore = useAuthStore()
const contactStore = useContactStore()
const messageStore = useMessageStore()
const chatStore = useChatStore()

const contactId = computed(() => Number.parseInt(route.params.contactId as string))
const currentUserId = computed(() => authStore.user?.id)
const currentContact = computed(() => contactStore.contacts.find(c => c.contactUserId === contactId.value))
const contactDisplayName = computed(() => currentContact.value?.alias || currentContact.value?.contactNickname || currentContact.value?.contactUsername || '未知用户')
const isContactOnline = computed(() => chatStore.isUserOnline(contactId.value))
const displayedMessages = computed(() => messageStore.messages)
const hasMoreMessages = computed(() => messageStore.hasMoreMessages)

const messagesRef = ref<HTMLDivElement>()
const messageInput = ref('')
const messageInputRef = ref()
const sending = ref(false)
const loading = ref(false)
const loadingMore = ref(false)
// 标记正在加载历史消息，避免 messages.length watcher 把视图滚回底部
const isLoadingMore = ref(false)
const isContactTyping = ref(false)
const showEmojiPicker = ref(false)

const canSendMessage = computed(() => messageInput.value.trim().length > 0 && !sending.value)

const goBack = () => {
  router.push('/chat')
}

const loadMessages = async () => {
  if (loading.value) return
  loading.value = true
  try {
    await messageStore.fetchMessages(0)
    scrollToBottom()
  } finally {
    loading.value = false
  }
}

const loadMoreMessages = async () => {
  if (loadingMore.value || !hasMoreMessages.value) return
  loadingMore.value = true
  isLoadingMore.value = true
  try {
    const previousHeight = messagesRef.value?.scrollHeight || 0
    await messageStore.loadMoreMessages()
    await nextTick()
    if (messagesRef.value) {
      const newHeight = messagesRef.value.scrollHeight
      messagesRef.value.scrollTop = newHeight - previousHeight
    }
  } finally {
    loadingMore.value = false
    // 延迟重置，让 messages.length watcher 跳过本次滚动
    setTimeout(() => { isLoadingMore.value = false }, LOAD_MORE_SCROLL_RESET_DELAY_MS)
  }
}

const handleSendMessage = async () => {
  if (!canSendMessage.value) return
  sending.value = true
  try {
    const content = messageInput.value.trim()
    // 临时消息 id 用负数，便于真实消息到来时按 senderId+receiverId+content+时间窗匹配替换
    const tempId = -Date.now()
    
    const tempMessage: ChatMessage = {
      id: tempId,
      senderId: currentUserId.value!,
      senderUsername: authStore.user?.username || '',
      senderNickname: authStore.user?.nickname || '',
      senderAvatar: authStore.user?.avatarUrl || '',
      receiverId: contactId.value,
      receiverUsername: currentContact.value?.contactUsername || '',
      receiverNickname: currentContact.value?.contactNickname || '',
      receiverAvatar: currentContact.value?.contactAvatar || '',
      content: content,
      messageType: 'text',
      status: 'sent',
      createdAt: new Date().toISOString()
    }
    
    messageStore.addMessage(tempMessage)
    contactStore.updateContactLastMessage(contactId.value, content)
    
    scrollToBottom()
    
    messageInput.value = ''
    
    webSocketService.sendChatMessage(contactId.value, content)
  } catch (error) {
    logger.error('发送消息失败:', error)
    ElMessage.error('发送失败')
  } finally {
    sending.value = false
  }
}

let typingTimeout: ReturnType<typeof setTimeout>
const handleTyping = () => {
  if (messageInput.value.trim()) {
    webSocketService.sendTypingStatus(contactId.value)
    clearTimeout(typingTimeout)
    typingTimeout = setTimeout(() => {}, TYPING_STATUS_TIMEOUT_MS)
  }
}

const handleContactCommand = async (command: string) => {
  switch (command) {
    case 'view-profile':
      router.push(`/chat/user/${contactId.value}`)
      break
    case 'delete-contact':
      try {
        await ElMessageBox.confirm(`确定要删除联系人 ${contactDisplayName.value} 吗？`, '删除联系人', {
          confirmButtonText: '确定', cancelButtonText: '取消', type: 'warning'
        })
        const result = await contactStore.deleteContact(contactId.value)
        if (result.success) ElMessage.success('联系人已删除')
        else ElMessage.error(result.message || '删除失败')
      } catch {}
      break
  }
}

const scrollToBottom = () => {
  nextTick(() => {
    if (messagesRef.value) {
      messagesRef.value.scrollTop = messagesRef.value.scrollHeight
    }
  })
}

const formatMessageTime = (timeString: string) => dayjs(timeString).format('HH:mm')
const getStatusIcon = (status: string) => {
  switch (status) {
    case 'sent': return Timer
    case 'delivered': return Check
    case 'read': return CircleCheck
    default: return Timer
  }
}
const getStatusIconClass = (status: string) => {
  switch (status) {
    case 'delivered': return 'status-delivered'
    case 'read': return 'status-read'
    default: return 'status-sent'
  }
}
const toggleEmojiPicker = () => showEmojiPicker.value = !showEmojiPicker.value
const insertEmoji = (emoji: string) => {
  messageInput.value += emoji
  messageInputRef.value?.focus()
}

const onChatMessage = (message: ChatMessage) => {
  // messageStore.addMessage 已在 websocket.ts 订阅中调用，此处只处理 UI 副作用
  if (message.senderId === contactId.value || message.receiverId === contactId.value) {
    scrollToBottom()
  }
}
const onTypingStatus = (data: TypingStatus) => {
  if (data.senderId === contactId.value) {
    isContactTyping.value = true
    clearTimeout(typingTimeout)
    typingTimeout = setTimeout(() => isContactTyping.value = false, TYPING_STATUS_TIMEOUT_MS)
  }
}
const onReceipt = (receipt: Receipt) => {
  if (receipt.messageId) messageStore.updateMessageStatus(Number.parseInt(receipt.messageId), receipt.status)
}

const setupWebSocketListeners = () => {
  webSocketService.on('chat', onChatMessage)
  webSocketService.on('typing', onTypingStatus)
  webSocketService.on('receipt', onReceipt)
}

const teardownWebSocketListeners = () => {
  webSocketService.off('chat', onChatMessage)
  webSocketService.off('typing', onTypingStatus)
  webSocketService.off('receipt', onReceipt)
}

onMounted(async () => {
  const contact = contactStore.contacts.find(c => c.contactUserId === contactId.value)
  if (contact) {
    contactStore.setCurrentContact(contact)
  } else {
    await contactStore.fetchContacts()
    const fetchedContact = contactStore.contacts.find(c => c.contactUserId === contactId.value)
    if (fetchedContact) {
      contactStore.setCurrentContact(fetchedContact)
    }
  }
  
  await loadMessages()
  setupWebSocketListeners()
  if (!webSocketService.connected) webSocketService.connect()
  scrollToBottom()
  contactStore.markContactAsRead(contactId.value)
})

onUnmounted(() => {
  clearTimeout(typingTimeout)
  teardownWebSocketListeners()
})

watch(contactId, async (newId, oldId) => {
  if (newId !== oldId) {
    // 路由变化时同步 currentContact，否则未读数增量判断会错
    const contact = contactStore.contacts.find(c => c.contactUserId === newId)
    if (contact) {
      contactStore.setCurrentContact(contact)
    }
    await loadMessages()
    contactStore.markContactAsRead(newId)
  }
})

watch(() => messageStore.messages.length, () => {
  // 加载历史消息时不要滚回底部，保持用户阅读位置
  if (!isLoadingMore.value) {
    scrollToBottom()
  }
})
</script>

<style scoped lang="scss">
.conversation {
  height: 100%;
  display: flex;
  flex-direction: column;
  background: var(--lx-surface);
  animation: lx-fade-in 0.25s ease-out;
}

// ---- 会话头部 ----
.conversation-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 10px var(--lx-space-lg);
  border-bottom: 1px solid var(--lx-border-light);
  background: var(--lx-surface);
  flex-shrink: 0;
}

.contact-info {
  display: flex;
  align-items: center;
  gap: var(--lx-space-sm);
}

.back-btn {
  display: none;
  align-items: center;
  justify-content: center;
  width: 36px;
  height: 36px;
  border: none;
  background: transparent;
  border-radius: var(--lx-radius-md);
  cursor: pointer;
  color: var(--lx-text-primary);
  transition: background var(--lx-transition-fast);

  &:hover {
    background: var(--lx-surface-hover);
  }
}

.avatar-wrap {
  position: relative;
  flex-shrink: 0;
}

.presence-dot {
  position: absolute;
  bottom: 0;
  right: 0;
  width: 11px;
  height: 11px;
  border-radius: 50%;
  background: #d1d5db;
  border: 2px solid var(--lx-surface);
  transition: background var(--lx-transition-base);

  &.online {
    background: var(--lx-success);
  }
}

.contact-details {
  min-width: 0;
}

.contact-name {
  font-size: var(--lx-font-size-lg);
  font-weight: 700;
  color: var(--lx-text-primary);
  line-height: 1.3;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.contact-status {
  font-size: var(--lx-font-size-xs);
  color: var(--lx-text-muted);
  transition: color var(--lx-transition-base);

  &.online {
    color: var(--lx-success);
    font-weight: 500;
  }
}

.more-btn {
  color: var(--lx-text-secondary);
}

// ---- 消息区域 ----
.messages-container {
  flex: 1;
  display: flex;
  flex-direction: column;
  overflow: hidden;
  position: relative;
  background:
    radial-gradient(circle, rgba(99, 102, 241, 0.05) 1px, transparent 1px) 0 0 / 22px 22px,
    linear-gradient(180deg, #f6f7fc 0%, #f2f3fa 100%);
}

.load-more {
  padding: var(--lx-space-sm);
  text-align: center;
  flex-shrink: 0;
}

.messages {
  flex: 1;
  overflow-y: auto;
  padding: var(--lx-space-md) var(--lx-space-lg);
  display: flex;
  flex-direction: column;
  gap: var(--lx-space-md);
}

.message-item {
  display: flex;
  gap: var(--lx-space-sm);
  animation: msg-in 0.3s ease-out;

  &.sent {
    flex-direction: row-reverse;
  }
}

@keyframes msg-in {
  from {
    opacity: 0;
    transform: translateY(8px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

.message-avatar {
  flex-shrink: 0;
  align-self: flex-end;
  margin-bottom: 4px;
}

.message-content {
  max-width: 65%;
  min-width: 80px;
}

.message-info {
  display: flex;
  align-items: center;
  gap: var(--lx-space-xs);
  margin-bottom: var(--lx-space-2xs);
}

.message-item.sent .message-info {
  justify-content: flex-end;
}

.sender-name {
  font-size: var(--lx-font-size-xs);
  color: var(--lx-text-secondary);
  font-weight: 500;
}

.message-time {
  font-size: 11px;
  color: var(--lx-text-muted);
}

.message-bubble {
  position: relative;
  padding: 10px 14px;
  border-radius: var(--lx-radius-lg);
  word-wrap: break-word;
  display: flex;
  align-items: flex-end;
  gap: 6px;
  transition: box-shadow var(--lx-transition-fast);
}

.message-item.sent .message-bubble {
  background: var(--lx-gradient);
  border-top-right-radius: var(--lx-radius-sm);
  color: #ffffff;
  box-shadow: 0 2px 8px rgba(99, 102, 241, 0.25);
}

.message-item.received .message-bubble {
  background: var(--lx-surface);
  border: 1px solid var(--lx-border-light);
  border-top-left-radius: var(--lx-radius-sm);
  color: var(--lx-text-primary);
  box-shadow: var(--lx-shadow-sm);
}

.message-item.unread .message-bubble {
  border-color: var(--lx-primary-lighter);
  background: var(--lx-primary-faint);
}

.message-text {
  line-height: 1.55;
  font-size: var(--lx-font-size-base);
  overflow-wrap: break-word;
  white-space: pre-wrap;
}

.message-status {
  flex-shrink: 0;
  display: flex;
  align-items: center;
}

.status-sent {
  color: rgba(255, 255, 255, 0.6);
}

.status-delivered {
  color: rgba(255, 255, 255, 0.85);
}

.status-read {
  color: #a5f3fc;
}

// ---- 正在输入 ----
.typing-indicator {
  display: flex;
  align-items: center;
  gap: var(--lx-space-xs);
  padding: 0 var(--lx-space-lg) var(--lx-space-xs);
  flex-shrink: 0;
}

.typing-text {
  font-size: var(--lx-font-size-xs);
  color: var(--lx-text-muted);
}

.typing-dots {
  display: flex;
  gap: 3px;
}

.dot {
  width: 5px;
  height: 5px;
  border-radius: 50%;
  background: var(--lx-primary-light);
  animation: typingDot 1.4s ease-in-out infinite;
}

.dot:nth-child(2) { animation-delay: 0.2s; }
.dot:nth-child(3) { animation-delay: 0.4s; }

@keyframes typingDot {
  0%, 60%, 100% {
    opacity: 0.3;
    transform: scale(0.8);
  }
  30% {
    opacity: 1;
    transform: scale(1);
  }
}

.typing-fade-enter-active,
.typing-fade-leave-active {
  transition: opacity 0.2s ease;
}

.typing-fade-enter-from,
.typing-fade-leave-to {
  opacity: 0;
}

// ---- 输入区域 ----
.message-input-area {
  border-top: 1px solid var(--lx-border-light);
  padding: var(--lx-space-sm) var(--lx-space-lg) var(--lx-space-md);
  background: var(--lx-surface);
  position: relative;
  flex-shrink: 0;
}

.input-row {
  display: flex;
  align-items: flex-end;
  gap: var(--lx-space-sm);
}

.tool-btn {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 40px;
  height: 40px;
  border: none;
  background: transparent;
  border-radius: var(--lx-radius-md);
  cursor: pointer;
  flex-shrink: 0;
  transition: background var(--lx-transition-fast), transform var(--lx-transition-fast);

  &:hover {
    background: var(--lx-primary-faint);
    transform: scale(1.08);
  }

  &.active {
    background: var(--lx-primary-faint);
  }
}

.emoji-icon {
  font-size: 22px;
  line-height: 1;
}

.input-wrapper {
  flex: 1;
  min-width: 0;

  :deep(.el-textarea__inner) {
    border-radius: var(--lx-radius-md);
    border: 1px solid var(--lx-border);
    box-shadow: none;
    padding: 10px 14px;
    line-height: 1.5;
    transition: border-color var(--lx-transition-fast), box-shadow var(--lx-transition-fast);

    &:focus {
      border-color: var(--lx-primary);
      box-shadow: 0 0 0 3px rgba(99, 102, 241, 0.08);
    }
  }
}

.send-btn {
  height: 40px;
  padding: 0 var(--lx-space-lg);
  border-radius: var(--lx-radius-md);
  flex-shrink: 0;
  font-size: var(--lx-font-size-base);

  &:disabled {
    opacity: 0.5;
    transform: none;
    box-shadow: none;
  }
}

// ---- Emoji 选择器 ----
.emoji-picker {
  position: absolute;
  bottom: 100%;
  left: 0;
  right: 0;
  background: var(--lx-surface);
  border: 1px solid var(--lx-border-light);
  border-bottom: none;
  border-radius: var(--lx-radius-lg) var(--lx-radius-lg) 0 0;
  padding: var(--lx-space-sm);
  max-height: 200px;
  overflow-y: auto;
  box-shadow: 0 -4px 16px rgba(30, 27, 75, 0.08);
}

.picker-slide-enter-active,
.picker-slide-leave-active {
  transition: transform 0.25s ease, opacity 0.25s ease;
}

.picker-slide-enter-from,
.picker-slide-leave-to {
  transform: translateY(12px);
  opacity: 0;
}

.emoji-grid {
  display: grid;
  grid-template-columns: repeat(10, 1fr);
  gap: var(--lx-space-2xs);
}

.emoji-item {
  font-size: 20px;
  cursor: pointer;
  padding: var(--lx-space-2xs);
  border-radius: var(--lx-radius-sm);
  text-align: center;
  transition: background var(--lx-transition-fast), transform var(--lx-transition-fast);

  &:hover {
    background: var(--lx-primary-faint);
    transform: scale(1.2);
  }
}

// ---- 移动端 ----
@media (max-width: 768px) {
  .back-btn {
    display: flex;
  }

  .conversation-header {
    padding: 10px var(--lx-space-sm);
  }

  .messages {
    padding: var(--lx-space-sm) var(--lx-space-md);
  }

  .message-content {
    max-width: 78%;
  }

  .message-input-area {
    padding: var(--lx-space-xs) var(--lx-space-sm) var(--lx-space-sm);
    padding-bottom: calc(var(--lx-space-sm) + env(safe-area-inset-bottom));
  }

  .emoji-grid {
    grid-template-columns: repeat(8, 1fr);
  }

  .send-btn {
    padding: 0 var(--lx-space-md);
  }
}
</style>
