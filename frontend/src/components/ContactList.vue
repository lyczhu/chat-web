<template>
  <div class="contact-list">
    <!-- 联系人列表头部 -->
    <div class="contact-header">
      <h3>联系人</h3>
      <div class="header-actions">
        <el-button
          type="primary"
          size="small"
          circle
          @click="handleAddContact"
        >
          <el-icon>
            <Plus />
          </el-icon>
        </el-button>
        <el-button
          size="small"
          circle
          :loading="loading"
          @click="refreshContacts"
        >
          <el-icon>
            <Refresh />
          </el-icon>
        </el-button>
      </div>
    </div>

    <!-- 搜索框 -->
    <div
      v-if="showSearch"
      class="search-box"
    >
      <el-input
        v-model="localSearchKeyword"
        placeholder="搜索联系人..."
        clearable
        size="small"
        @input="handleSearchInput"
        @clear="clearSearch"
      >
        <template #prefix>
          <el-icon>
            <Search />
          </el-icon>
        </template>
      </el-input>
    </div>

    <!-- 联系人列表 -->
    <div
      v-if="filteredContacts.length > 0"
      class="contact-items"
    >
      <div
        v-for="contact in filteredContacts"
        :key="contact.id"
        class="contact-item"
        :class="{ 'active': isActive(contact), 'unread': contact.unreadCount > 0 }"
        @click="handleSelectContact(contact)"
      >
        <!-- 联系人头像 -->
        <div class="contact-avatar">
          <el-avatar
            :size="40"
            :src="contact.contactAvatar || '/avatars/default-avatar.png'"
          />
          <div
            class="online-indicator"
            :class="{ 'online': isUserOnline(contact.contactUserId) }"
          />
        </div>

        <!-- 联系人信息 -->
        <div class="contact-info">
          <div class="contact-name">
            <span class="nickname">{{ contact.alias || contact.contactNickname || contact.contactUsername }}</span>
            <span
              v-if="contact.lastMessageTime"
              class="time"
            >
              {{ formatTime(contact.lastMessageTime) }}
            </span>
          </div>
          <div class="contact-preview">
            <span
              class="last-message"
              :title="contact.lastMessageContent"
            >
              {{ truncateMessage(contact.lastMessageContent) }}
            </span>
            <el-badge
              v-if="contact.unreadCount > 0"
              :value="contact.unreadCount > 99 ? '99+' : contact.unreadCount"
              class="unread-badge"
              type="danger"
            />
          </div>
        </div>

        <!-- 联系人操作菜单 -->
        <el-dropdown
          trigger="click"
          class="contact-menu"
          @command="handleContactCommand($event, contact)"
        >
          <span class="menu-trigger">
            <el-icon>
              <More />
            </el-icon>
          </span>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="view-profile">
                <el-icon>
                  <User />
                </el-icon>
                查看资料
              </el-dropdown-item>
              <el-dropdown-item
                v-if="contact.unreadCount > 0"
                command="mark-read"
              >
                <el-icon>
                  <Check />
                </el-icon>
                标记已读
              </el-dropdown-item>
              <el-dropdown-item
                divided
                command="delete"
              >
                <el-icon>
                  <Delete />
                </el-icon>
                删除联系人
              </el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </div>
    </div>

    <!-- 空状态 -->
    <div
      v-else
      class="empty-state"
    >
      <el-empty
        :description="emptyDescription"
        :image-size="100"
      >
        <template v-if="!searchKeyword">
          <p>还没有联系人，开始添加好友吧</p>
          <el-button
            type="primary"
            @click="handleAddContact"
          >
            <el-icon>
              <Plus />
            </el-icon>
            添加联系人
          </el-button>
        </template>
        <template v-else>
          <p>没有找到相关联系人</p>
          <el-button
            type="text"
            @click="clearSearch"
          >
            清空搜索
          </el-button>
        </template>
      </el-empty>
    </div>

    <!-- 加载状态 -->
    <div
      v-if="loading && !contactStore.contacts.length"
      class="loading-state"
    >
      <el-skeleton
        :rows="5"
        animated
      />
    </div>

    <!-- 未读消息总数 -->
    <div
      v-if="unreadTotal > 0"
      class="unread-total"
    >
      <el-badge
        :value="unreadTotal > 99 ? '99+' : unreadTotal"
        type="danger"
        class="total-badge"
      >
        <span>未读消息</span>
      </el-badge>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, watch } from 'vue'
import { useRouter } from 'vue-router'
import { useContactStore } from '@/stores/contact'
import { useChatStore } from '@/stores/chat'
import { ElMessage, ElMessageBox } from 'element-plus'
import dayjs from 'dayjs'
import relativeTime from 'dayjs/plugin/relativeTime'
import 'dayjs/locale/zh-cn'
import {
  Plus,
  Refresh,
  Search,
  More,
  User,
  Check,
  Delete
} from '@element-plus/icons-vue'
import { MESSAGE_PREVIEW_MAX_LENGTH } from '@/constants'

dayjs.extend(relativeTime)
dayjs.locale('zh-cn')

const props = defineProps<{
  searchKeyword?: string
}>()

const emit = defineEmits<{
  'select-contact': [contact: any]
  'add-contact': []
}>()

const contactStore = useContactStore()
const router = useRouter()
const chatStore = useChatStore()

// 本地搜索关键词
const localSearchKeyword = ref('')
const loading = ref(false)

// 计算属性
const filteredContacts = computed(() => {
  const keyword = props.searchKeyword || localSearchKeyword.value
  if (!keyword) {
    return contactStore.sortedContacts
  }

  return contactStore.sortedContacts.filter(contact => {
    const name = (contact.alias || contact.contactNickname || contact.contactUsername).toLowerCase()
    return name.includes(keyword.toLowerCase())
  })
})

const unreadTotal = computed(() => contactStore.unreadCount)
const emptyDescription = computed(() => {
  if (props.searchKeyword || localSearchKeyword.value) {
    return '没有找到相关联系人'
  }
  return '暂无联系人'
})

const showSearch = computed(() => contactStore.contacts.length > 0)

// 检查联系人是否在线
const isUserOnline = (userId: number) => {
  return chatStore.isUserOnline(userId)
}

// 检查是否为当前选中联系人
const isActive = (contact: any) => {
  const currentContact = contactStore.currentContact
  return currentContact && currentContact.contactUserId === contact.contactUserId
}

// 格式化时间
const formatTime = (timeString: string) => {
  const time = dayjs(timeString)
  const now = dayjs()

  if (time.isSame(now, 'day')) {
    return time.format('HH:mm')
  } else if (time.isSame(now.subtract(1, 'day'), 'day')) {
    return '昨天'
  } else if (time.isSame(now, 'week')) {
    return time.format('ddd')
  } else {
    return time.format('MM-DD')
  }
}

// 截断消息内容
const truncateMessage = (message?: string) => {
  if (!message) return '[无消息]'
  if (message.length <= MESSAGE_PREVIEW_MAX_LENGTH) return message
  return message.substring(0, MESSAGE_PREVIEW_MAX_LENGTH) + '...'
}

// 处理搜索输入
const handleSearchInput = () => {
  if (!localSearchKeyword.value.trim()) {
    clearSearch()
  }
}

// 清空搜索
const clearSearch = () => {
  localSearchKeyword.value = ''
  contactStore.clearSearchResults()
}

// 刷新联系人列表
const refreshContacts = async () => {
  loading.value = true
  try {
    await contactStore.fetchContacts()
  } finally {
    loading.value = false
  }
}

// 处理添加联系人
const handleAddContact = () => {
  emit('add-contact')
}

// 处理选择联系人
const handleSelectContact = (contact: any) => {
  emit('select-contact', contact)
}

// 处理联系人操作命令
const handleContactCommand = async (command: string, contact: any) => {
  switch (command) {
    case 'view-profile':
      handleViewProfile(contact)
      break
    case 'mark-read':
      await handleMarkAsRead(contact)
      break
    case 'delete':
      await handleDeleteContact(contact)
      break
  }
}

// 查看联系人资料
const handleViewProfile = (contact: any) => {
  router.push(`/chat/user/${contact.contactUserId}`)
}

// 标记为已读
const handleMarkAsRead = async (contact: any) => {
  try {
    await contactStore.markContactAsRead(contact.contactUserId)
    ElMessage.success('已标记为已读')
  } catch (error: any) {
    const errorMessage = error?.response?.data?.message || error?.message || '操作失败'
    ElMessage.error(errorMessage)
  }
}

// 删除联系人
const handleDeleteContact = async (contact: any) => {
  try {
    await ElMessageBox.confirm(
      `确定要删除联系人 ${contact.alias || contact.contactNickname} 吗？`,
      '删除联系人',
      {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }
    )
  } catch {
    // 用户取消删除，无需处理
    return
   }

  try {
    const result = await contactStore.deleteContact(contact.contactUserId)
    if (result.success) {
      ElMessage.success('联系人已删除')
    } else {
      ElMessage.error(result.message || '删除失败')
    }
  } catch (error: any) {
    const errorMessage = error?.response?.data?.message || error?.message || '删除失败'
    ElMessage.error(errorMessage)
  }
}

// 组件挂载：在线状态由 websocket.ts -> chatStore 统一维护，无需在此重复监听
refreshContacts()

// 监听外部搜索关键词变化
watch(() => props.searchKeyword, (newVal) => {
  if (newVal !== localSearchKeyword.value) {
    localSearchKeyword.value = newVal || ''
  }
})

// 暴露方法给父组件
defineExpose({
  refreshContacts
})
</script>

<style scoped lang="scss">
.contact-list {
  height: 100%;
  display: flex;
  flex-direction: column;
  background: var(--lx-surface);
}

.contact-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: var(--lx-space-md);
  border-bottom: 1px solid var(--lx-border-light);
}

.contact-header h3 {
  margin: 0;
  font-size: 18px;
  font-weight: 700;
  color: var(--lx-text-primary);
}

.header-actions {
  display: flex;
  gap: var(--lx-space-xs);
}

.search-box {
  padding: var(--lx-space-sm) var(--lx-space-md);
  border-bottom: 1px solid var(--lx-border-light);
}

.contact-items {
  flex: 1;
  overflow-y: auto;
  padding: var(--lx-space-xs) 0;
}

.contact-item {
  display: flex;
  align-items: center;
  padding: var(--lx-space-sm) var(--lx-space-md);
  cursor: pointer;
  transition: background var(--lx-transition-fast), border-color var(--lx-transition-fast);
  border-left: 3px solid transparent;
  position: relative;
}

.contact-item:hover {
  background: var(--lx-surface-hover);
}

.contact-item.active {
  background: var(--lx-surface-active);
  border-left-color: var(--lx-primary);
}

.contact-item.unread {
  background: var(--lx-primary-faint);
}

.contact-item.unread:hover {
  background: var(--lx-surface-active);
}

.contact-avatar {
  position: relative;
  margin-right: var(--lx-space-sm);
  flex-shrink: 0;
}

.online-indicator {
  position: absolute;
  bottom: 0;
  right: 0;
  width: 11px;
  height: 11px;
  border-radius: 50%;
  background: #d1d5db;
  border: 2px solid var(--lx-surface);
  transition: background var(--lx-transition-base);
}

.online-indicator.online {
  background: var(--lx-success);
  animation: online-pulse 2.5s ease-in-out infinite;
}

@keyframes online-pulse {
  0%, 100% {
    box-shadow: 0 0 0 0 rgba(16, 185, 129, 0.35);
  }
  50% {
    box-shadow: 0 0 0 4px rgba(16, 185, 129, 0);
  }
}

.contact-info {
  flex: 1;
  min-width: 0;
}

.contact-name {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: var(--lx-space-2xs);
}

.nickname {
  font-weight: 600;
  color: var(--lx-text-primary);
  font-size: var(--lx-font-size-base);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.time {
  font-size: var(--lx-font-size-xs);
  color: var(--lx-text-muted);
  flex-shrink: 0;
}

.contact-preview {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.last-message {
  font-size: var(--lx-font-size-xs);
  color: var(--lx-text-secondary);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  flex: 1;
}

.unread-badge {
  margin-left: var(--lx-space-xs);
}

.contact-menu {
  opacity: 0;
  transition: opacity var(--lx-transition-fast);
}

.contact-item:hover .contact-menu {
  opacity: 1;
}

.menu-trigger {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 28px;
  height: 28px;
  border-radius: var(--lx-radius-sm);
  cursor: pointer;
  color: var(--lx-text-muted);
  transition: all var(--lx-transition-fast);
}

.menu-trigger:hover {
  background: var(--lx-primary-faint);
  color: var(--lx-primary);
}

.empty-state {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 40px var(--lx-space-lg);
  text-align: center;
}

.empty-state p {
  margin: var(--lx-space-xs) 0;
  color: var(--lx-text-secondary);
  font-size: var(--lx-font-size-base);
}

.loading-state {
  padding: var(--lx-space-lg);
}

.unread-total {
  padding: var(--lx-space-sm) var(--lx-space-md);
  border-top: 1px solid var(--lx-border-light);
  background: var(--lx-surface-hover);
}

.total-badge {
  width: 100%;
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: var(--lx-space-xs) var(--lx-space-sm);
  background: var(--lx-surface);
  border-radius: var(--lx-radius-md);
  border: 1px solid var(--lx-border-light);
  cursor: pointer;
  transition: all var(--lx-transition-fast);
}

.total-badge:hover {
  border-color: var(--lx-primary-lighter);
  box-shadow: var(--lx-shadow-sm);
}

.total-badge span {
  font-weight: 500;
  color: var(--lx-text-primary);
  font-size: var(--lx-font-size-base);
}

// 移动端触摸优化
@media (max-width: 768px) {
  .contact-item {
    padding: var(--lx-space-md);
  }

  .contact-menu {
    opacity: 1;
  }
}
</style>