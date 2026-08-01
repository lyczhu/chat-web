<template>
  <div class="user-profile-container">
    <el-card
      v-loading="loading"
      class="user-profile-card"
    >
      <template #header>
        <div class="card-header">
          <div class="header-left">
            <el-button
              link
              @click="goBack"
            >
              <el-icon><ArrowLeft /></el-icon>
              返回
            </el-button>
            <span>联系人资料</span>
          </div>
          <div
            v-if="!isSelf && isContact"
            class="header-actions"
          >
            <el-button
              type="primary"
              class="lx-btn-gradient"
              @click="startChat"
            >
              发消息
            </el-button>
          </div>
        </div>
      </template>

      <div
        v-if="userInfo"
        class="profile-content"
      >
        <div class="profile-avatar-section">
          <div class="avatar-wrapper">
            <el-avatar
              :size="100"
              :src="userInfo.avatarUrl || userInfo.avatar || '/avatars/default-avatar.png'"
              class="profile-avatar"
            >
              {{ userInfo.nickname?.charAt(0) || userInfo.username?.charAt(0) || 'U' }}
            </el-avatar>
            <div
              v-if="isOnline"
              class="online-status-dot"
            />
          </div>
          <h2 class="user-nickname">
            {{ contactAlias || userInfo.nickname || userInfo.username }}
          </h2>
          <p
            v-if="contactAlias && contactAlias !== userInfo.nickname"
            class="user-username"
          >
            昵称：{{ userInfo.nickname }}
          </p>
          <div
            v-if="!isSelf"
            class="online-status"
          >
            <el-tag
              :type="isOnline ? 'success' : 'info'"
              size="small"
              effect="light"
            >
              {{ isOnline ? '在线' : '离线' }}
            </el-tag>
          </div>
        </div>

        <el-divider />

        <div class="profile-info-section">
          <div class="info-item">
            <span class="info-label">用户名</span>
            <span class="info-value">{{ userInfo.username }}</span>
          </div>

          <div
            v-if="userInfo.gender"
            class="info-item"
          >
            <span class="info-label">性别</span>
            <span class="info-value">{{ genderText }}</span>
          </div>

          <div
            v-if="userInfo.birthday"
            class="info-item"
          >
            <span class="info-label">生日</span>
            <span class="info-value">{{ userInfo.birthday }}</span>
          </div>

          <div
            v-if="userInfo.email"
            class="info-item"
          >
            <span class="info-label">邮箱</span>
            <span class="info-value">{{ userInfo.email }}</span>
          </div>

          <div
            v-if="userInfo.phone"
            class="info-item"
          >
            <span class="info-label">手机号</span>
            <span class="info-value">{{ userInfo.phone }}</span>
          </div>

          <div
            v-if="userInfo.bio"
            class="info-item bio-item"
          >
            <span class="info-label">个人简介</span>
            <span class="info-value bio-text">{{ userInfo.bio }}</span>
          </div>
        </div>

        <div
          v-if="!isSelf && !isContact"
          class="action-section"
        >
          <el-button
            type="primary"
            class="lx-btn-gradient add-contact-btn"
            :loading="addingContact"
            @click="handleAddContact"
          >
            <el-icon><Plus /></el-icon>
            添加为联系人
          </el-button>
        </div>
      </div>

      <el-empty
        v-if="!loading && !userInfo"
        description="用户不存在或已被删除"
      />
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { ArrowLeft, Plus } from '@element-plus/icons-vue'
import { getUserProfile } from '@/api/userProfile'
import { contactApi } from '@/api/contact'
import { useAuthStore } from '@/stores/auth'
import { useContactStore } from '@/stores/contact'
import { useChatStore } from '@/stores/chat'
import { logger } from '@/utils/logger'
import type { UserInfo } from '@/types/user'

const route = useRoute()
const router = useRouter()
const authStore = useAuthStore()
const contactStore = useContactStore()
const chatStore = useChatStore()

const loading = ref(false)
const addingContact = ref(false)
const userInfo = ref<UserInfo | null>(null)

const userId = computed(() => Number(route.params.userId))
const isSelf = computed(() => authStore.user?.id === userId.value)
const isContact = computed(() => {
  return contactStore.contacts.some(c => c.contactUserId === userId.value)
})
const contactAlias = computed(() => {
  const contact = contactStore.contacts.find(c => c.contactUserId === userId.value)
  return contact?.alias
})
const isOnline = computed(() => chatStore.isUserOnline(userId.value))

const genderText = computed(() => {
  const genderMap: Record<string, string> = {
    MALE: '男',
    FEMALE: '女',
    UNKNOWN: '保密'
  }
  return genderMap[userInfo.value?.gender || ''] || '未知'
})

const loadUserProfile = async () => {
  if (!userId.value) {
    ElMessage.error('用户ID无效')
    router.back()
    return
  }

  try {
    loading.value = true
    userInfo.value = await getUserProfile(userId.value)
  } catch (error) {
    logger.error('加载用户资料失败:', error)
  } finally {
    loading.value = false
  }
}

const goBack = () => {
  router.back()
}

const startChat = () => {
  router.push(`/chat/conversation/${userId.value}`)
}

const handleAddContact = async () => {
  try {
    addingContact.value = true
    await contactApi.addContact(userId.value)
    await contactStore.fetchContacts()
    ElMessage.success('联系人请求已发送')
  } catch (error) {
    logger.error('添加联系人失败:', error)
  } finally {
    addingContact.value = false
  }
}

onMounted(() => {
  loadUserProfile()
})
</script>

<style scoped lang="scss">
.user-profile-container {
  max-width: 600px;
  margin: 0 auto;
  padding: var(--lx-space-xl) var(--lx-space-lg);
  height: 100%;
  overflow-y: auto;
  animation: lx-fade-up 0.35s ease-out;
}

.user-profile-card {
  border-radius: var(--lx-radius-lg);
  border: 1px solid var(--lx-border-light);
  box-shadow: var(--lx-shadow-card);

  :deep(.el-card__header) {
    border-bottom: 1px solid var(--lx-border-light);
    padding: var(--lx-space-md) var(--lx-space-xl);
  }

  :deep(.el-card__body) {
    padding: var(--lx-space-xl);
  }
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.header-left {
  display: flex;
  align-items: center;
  gap: var(--lx-space-md);
  font-size: var(--lx-font-size-lg);
  font-weight: 700;
  color: var(--lx-text-primary);

  .el-button {
    font-size: var(--lx-font-size-base);
    font-weight: normal;
    padding: var(--lx-space-2xs) var(--lx-space-sm);
  }
}

.header-actions {
  display: flex;
  gap: var(--lx-space-sm);
}

.profile-content {
  display: flex;
  flex-direction: column;
}

.profile-avatar-section {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: var(--lx-space-lg) 0;
}

.avatar-wrapper {
  position: relative;
  margin-bottom: var(--lx-space-md);
}

.profile-avatar {
  background: var(--lx-gradient);
  color: white;
  font-weight: bold;
  font-size: 40px;
  box-shadow: 0 4px 14px rgba(99, 102, 241, 0.3);
}

.online-status-dot {
  position: absolute;
  bottom: 5px;
  right: 5px;
  width: 18px;
  height: 18px;
  border-radius: 50%;
  background: var(--lx-success);
  border: 3px solid var(--lx-surface);
  animation: online-pulse 2.5s ease-in-out infinite;
}

@keyframes online-pulse {
  0%, 100% {
    box-shadow: 0 0 0 0 rgba(16, 185, 129, 0.35);
  }
  50% {
    box-shadow: 0 0 0 6px rgba(16, 185, 129, 0);
  }
}

.user-nickname {
  margin: 0;
  font-size: var(--lx-font-size-xl);
  font-weight: 700;
  color: var(--lx-text-primary);
}

.user-username {
  margin: var(--lx-space-xs) 0 0;
  font-size: var(--lx-font-size-sm);
  color: var(--lx-text-muted);
}

.online-status {
  margin-top: var(--lx-space-sm);
}

.profile-info-section {
  display: flex;
  flex-direction: column;
  gap: var(--lx-space-lg);
  padding: var(--lx-space-md) 0;
}

.info-item {
  display: flex;
  align-items: flex-start;
  gap: var(--lx-space-lg);
}

.info-label {
  flex-shrink: 0;
  width: 80px;
  font-size: var(--lx-font-size-base);
  color: var(--lx-text-muted);
  text-align: right;
}

.info-value {
  flex: 1;
  font-size: var(--lx-font-size-base);
  color: var(--lx-text-primary);
  word-break: break-all;
}

.bio-item {
  align-items: flex-start;
}

.bio-text {
  line-height: 1.6;
  white-space: pre-wrap;
}

.action-section {
  margin-top: var(--lx-space-xl);
  display: flex;
  justify-content: center;
}

.add-contact-btn {
  padding: var(--lx-space-sm) var(--lx-space-xl);
  font-size: var(--lx-font-size-base);
}

:deep(.el-divider) {
  margin: var(--lx-space-lg) 0;
}

@media (max-width: 768px) {
  .user-profile-container {
    padding: var(--lx-space-md) var(--lx-space-sm);
  }

  .user-profile-card :deep(.el-card__body) {
    padding: var(--lx-space-lg);
  }

  .info-item {
    flex-direction: column;
    gap: var(--lx-space-xs);
  }

  .info-label {
    width: auto;
    text-align: left;
    font-size: var(--lx-font-size-sm);
  }
}
</style>
