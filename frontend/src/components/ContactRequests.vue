<template>
  <el-popover
    v-model:visible="visible"
    placement="bottom"
    :width="360"
    trigger="click"
  >
    <template #reference>
      <el-badge
        :value="pendingCount"
        :hidden="pendingCount === 0"
        :max="99"
      >
        <el-button
          :icon="Bell"
          circle
        />
      </el-badge>
    </template>
    
    <div class="contact-requests">
      <div class="requests-header">
        <span class="title">联系人请求</span>
        <span
          v-if="pendingCount > 0"
          class="count"
        >{{ pendingCount }} 条待处理</span>
      </div>
      
      <div
        v-if="requests.length > 0"
        class="requests-list"
      >
        <div 
          v-for="request in requests" 
          :key="request.id" 
          class="request-item"
        >
          <el-avatar 
            :size="44" 
            :src="request.contactAvatar || '/avatars/default-avatar.png'" 
          />
          <div class="request-info">
            <div class="request-name">
              {{ request.contactNickname || request.contactUsername }}
            </div>
            <div class="request-time">
              {{ formatTime(request.createdAt) }}
            </div>
          </div>
          <div class="request-actions">
            <el-button 
              type="primary" 
              size="small" 
              :loading="request.loading"
              @click="handleConfirm(request.contactUserId)"
            >
              接受
            </el-button>
            <el-button 
              size="small" 
              :loading="request.loading"
              @click="handleReject(request.contactUserId)"
            >
              拒绝
            </el-button>
          </div>
        </div>
      </div>
      
      <div
        v-else
        class="empty-state"
      >
        <el-empty
          description="暂无联系人请求"
          :image-size="80"
        />
      </div>
    </div>
  </el-popover>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { contactApi } from '@/api/contact'
import { ElMessage } from 'element-plus'
import { Bell } from '@element-plus/icons-vue'
import { logger } from '@/utils/logger'
import dayjs from 'dayjs'
import 'dayjs/locale/zh-cn'

dayjs.locale('zh-cn')

interface ContactRequest {
  id: number
  contactUserId: number
  contactUsername: string
  contactNickname: string
  contactAvatar: string
  createdAt: string
  loading?: boolean
}

const visible = ref(false)
const requests = ref<ContactRequest[]>([])
const pendingCount = ref(0)

const formatTime = (time: string) => {
  return dayjs(time).format('MM-DD HH:mm')
}

const fetchPendingRequests = async () => {
  try {
    const [requestsData, countData] = await Promise.all([
      contactApi.getPendingContactRequests(),
      contactApi.getPendingRequestCount()
    ])

    requests.value = requestsData.map(r => ({ ...r, loading: false }))
    pendingCount.value = countData
  } catch (error: any) {
    logger.error('获取联系人请求失败:', error)
    ElMessage.error(error.message || '获取联系人请求失败')
  }
}

const handleConfirm = async (contactUserId: number) => {
  const request = requests.value.find(r => r.contactUserId === contactUserId)
  if (request) {
    request.loading = true
  }

  try {
    await contactApi.confirmContact(contactUserId)
    ElMessage.success('已添加联系人')
    requests.value = requests.value.filter(r => r.contactUserId !== contactUserId)
    pendingCount.value = Math.max(0, pendingCount.value - 1)
    emit('confirmed')
  } catch (error: any) {
    logger.error('处理联系人请求失败:', error)
    ElMessage.error(error.message || '操作失败')
  } finally {
    if (request) {
      request.loading = false
    }
  }
}

const handleReject = async (contactUserId: number) => {
  const request = requests.value.find(r => r.contactUserId === contactUserId)
  if (request) {
    request.loading = true
  }

  try {
    await contactApi.rejectContact(contactUserId)
    ElMessage.success('已拒绝请求')
    requests.value = requests.value.filter(r => r.contactUserId !== contactUserId)
    pendingCount.value = Math.max(0, pendingCount.value - 1)
  } catch (error: any) {
    ElMessage.error(error.message || '操作失败')
  } finally {
    if (request) {
      request.loading = false
    }
  }
}

const emit = defineEmits<{
  confirmed: []
}>()

onMounted(() => {
  fetchPendingRequests()
})

defineExpose({
  refresh: fetchPendingRequests
})
</script>

<style scoped lang="scss">
.contact-requests {
  max-height: 400px;
  overflow-y: auto;
}

.requests-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding-bottom: var(--lx-space-sm);
  border-bottom: 1px solid var(--lx-border-light);
  margin-bottom: var(--lx-space-sm);
}

.requests-header .title {
  font-size: var(--lx-font-size-lg);
  font-weight: 700;
  color: var(--lx-text-primary);
}

.requests-header .count {
  font-size: var(--lx-font-size-xs);
  color: var(--lx-text-muted);
}

.requests-list {
  display: flex;
  flex-direction: column;
  gap: var(--lx-space-sm);
}

.request-item {
  display: flex;
  align-items: center;
  gap: var(--lx-space-sm);
  padding: var(--lx-space-sm);
  background: var(--lx-surface-hover);
  border: 1px solid var(--lx-border-light);
  border-radius: var(--lx-radius-md);
  transition: all var(--lx-transition-fast);
}

.request-item:hover {
  border-color: var(--lx-primary-lighter);
  background: var(--lx-primary-faint);
}

.request-info {
  flex: 1;
  min-width: 0;
}

.request-name {
  font-size: var(--lx-font-size-base);
  font-weight: 600;
  color: var(--lx-text-primary);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.request-time {
  font-size: var(--lx-font-size-xs);
  color: var(--lx-text-muted);
  margin-top: 2px;
}

.request-actions {
  display: flex;
  gap: var(--lx-space-xs);
}

.empty-state {
  padding: var(--lx-space-lg) 0;
}
</style>
