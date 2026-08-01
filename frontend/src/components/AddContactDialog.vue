<template>
  <el-dialog
    v-model="visible"
    title="添加联系人"
    width="min(500px, calc(100vw - 32px))"
    :close-on-click-modal="false"
    @close="handleClose"
  >
    <!-- 搜索框 -->
    <div class="search-section">
      <el-input
        v-model="searchKeyword"
        placeholder="输入用户名、手机号或邮箱"
        clearable
        @input="handleSearch"
        @clear="clearSearch"
        @keyup.enter="handleSearch"
      >
        <template #prefix>
          <el-icon><Search /></el-icon>
        </template>
        <template #append>
          <el-button
            :loading="searching"
            @click="handleSearch"
          >
            搜索
          </el-button>
        </template>
      </el-input>
    </div>

    <!-- 搜索结果 -->
    <div
      v-if="showResults"
      class="search-results"
    >
      <div v-if="searchResults.length > 0">
        <div class="result-title">
          搜索结果
          <span class="result-count">({{ searchResults.length }}个)</span>
        </div>
        <div class="user-list">
          <div
            v-for="user in searchResults"
            :key="user.id"
            class="user-item"
          >
            <div class="user-info">
              <el-avatar
                :size="40"
                :src="user.avatarUrl || '/avatars/default-avatar.png'"
              />
              <div class="user-details">
                <div class="user-name">
                  <span class="nickname">{{ user.nickname || user.username }}</span>
                  <span class="username">@{{ user.username }}</span>
                </div>
                <div class="user-extra">
                  <el-tag
                    v-if="user.phone"
                    size="small"
                    type="info"
                  >
                    <el-icon><Iphone /></el-icon>
                    {{ user.phone }}
                  </el-tag>
                  <el-tag
                    v-if="user.email"
                    size="small"
                    type="info"
                  >
                    <el-icon><Message /></el-icon>
                    {{ user.email }}
                  </el-tag>
                </div>
              </div>
            </div>
            <div class="user-actions">
              <el-button
                type="primary"
                size="small"
                :loading="addingUser === user.id"
                :disabled="isCurrentUser(user) || isAlreadyContact(user)"
                @click="handleAddUser(user)"
              >
                {{ getAddButtonText(user) }}
              </el-button>
            </div>
          </div>
        </div>
      </div>
      <div v-else-if="searchKeyword.trim()">
        <el-empty
          description="未找到相关用户"
          :image-size="80"
        />
      </div>
    </div>

    <!-- 添加表单 -->
    <div
      v-if="showAddForm"
      class="add-form"
    >
      <el-form
        ref="addFormRef"
        :model="addForm"
        :rules="addRules"
        label-width="80px"
        @submit.prevent="handleSubmit"
      >
        <el-form-item
          label="联系人"
          prop="contactUserId"
        >
          <div class="selected-user">
            <el-avatar
              :size="40"
              :src="selectedUser.avatarUrl || '/avatars/default-avatar.png'"
            />
            <div class="selected-user-info">
              <div class="selected-user-name">
                {{ selectedUser.nickname || selectedUser.username }}
              </div>
              <div class="selected-user-id">
                @{{ selectedUser.username }}
              </div>
            </div>
          </div>
        </el-form-item>

        <el-form-item
          label="备注名"
          prop="alias"
        >
          <el-input
            v-model="addForm.alias"
            placeholder="请输入备注名（可选）"
            :maxlength="20"
            show-word-limit
          />
        </el-form-item>

        <el-form-item>
          <div class="form-actions">
            <el-button @click="cancelAdd">
              取消
            </el-button>
            <el-button
              type="primary"
              native-type="submit"
              :loading="submitting"
            >
              发送请求
            </el-button>
          </div>
        </el-form-item>
      </el-form>
    </div>

    <!-- 加载状态 -->
    <div
      v-if="searching"
      class="loading-state"
    >
      <el-skeleton
        :rows="3"
        animated
      />
    </div>

    <!-- 底部提示 -->
    <div class="dialog-footer">
      <div class="tips">
        <el-alert
          type="info"
          :closable="false"
          show-icon
        >
          <template #title>
            <div class="tip-content">
              <p>• 添加联系人需要对方确认后才能开始聊天</p>
              <p>• 可以通过用户名、手机号或邮箱搜索用户</p>
              <p>• 不能添加自己为联系人</p>
            </div>
          </template>
        </el-alert>
      </div>
    </div>
  </el-dialog>
</template>

<script setup lang="ts">
import { ref, reactive, computed, watch } from 'vue'
import { useAuthStore } from '@/stores/auth'
import { useContactStore } from '@/stores/contact'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import type { UserInfo } from '@/types/contact'
import {
  Search,
  Iphone,
  Message
} from '@element-plus/icons-vue'
import { DIALOG_RESET_DELAY_MS } from '@/constants'

const props = defineProps<{
  modelValue: boolean
}>()

const emit = defineEmits<{
  'update:modelValue': [value: boolean]
  'success': []
}>()

const authStore = useAuthStore()
const contactStore = useContactStore()

// 对话框状态
const visible = computed({
  get: () => props.modelValue,
  set: (value) => emit('update:modelValue', value)
})

// 搜索相关
const searchKeyword = ref('')
const searchResults = ref<UserInfo[]>([])
const searching = ref(false)
const showResults = ref(false)

// 添加表单相关
const addFormRef = ref<FormInstance>()
const showAddForm = ref(false)
const selectedUser = ref<UserInfo>({} as UserInfo)
const addingUser = ref<number | null>(null)
const submitting = ref(false)

// 添加表单数据
const addForm = reactive({
  contactUserId: 0,
  alias: ''
})

// 表单验证规则
const addRules: FormRules = {
  alias: [
    { max: 20, message: '备注名不能超过20个字符', trigger: 'blur' }
  ]
}

// 处理搜索
const handleSearch = async () => {
  if (!searchKeyword.value.trim()) {
    ElMessage.warning('请输入搜索关键词')
    return
  }

  searching.value = true
  showResults.value = true
  showAddForm.value = false

  try {
    const result = await contactStore.searchUsers(searchKeyword.value)
    if (result.success) {
      searchResults.value = contactStore.searchResults
    } else {
      ElMessage.error(result.message || '搜索失败')
    }
  } catch (error: any) {
    const errorMessage = error?.response?.data?.message || error?.message || '搜索失败'
    ElMessage.error(errorMessage)
  } finally {
    searching.value = false
  }
}

// 清空搜索
const clearSearch = () => {
  searchKeyword.value = ''
  searchResults.value = []
  showResults.value = false
  showAddForm.value = false
}

// 检查是否为自己
const isCurrentUser = (user: UserInfo) => {
  return user.id === authStore.user?.id
}

// 检查是否已是联系人
const isAlreadyContact = (user: UserInfo) => {
  return contactStore.contacts.some(contact => contact.contactUserId === user.id)
}

// 获取添加按钮文本
const getAddButtonText = (user: UserInfo) => {
  if (isCurrentUser(user)) {
    return '自己'
  } else if (isAlreadyContact(user)) {
    return '已是联系人'
  } else {
    return '添加'
  }
}

// 处理添加用户
const handleAddUser = (user: UserInfo) => {
  if (isCurrentUser(user)) {
    ElMessage.warning('不能添加自己为联系人')
    return
  }

  if (isAlreadyContact(user)) {
    ElMessage.warning('该用户已是联系人')
    return
  }

  selectedUser.value = user
  showAddForm.value = true
  showResults.value = false
  addForm.contactUserId = user.id
  addForm.alias = user.nickname || user.username
}

// 取消添加
const cancelAdd = () => {
  showAddForm.value = false
  showResults.value = true
  addForm.alias = ''
}

// 提交添加请求
const handleSubmit = async () => {
  if (!addFormRef.value) return

  try {
    await addFormRef.value.validate()
    
    submitting.value = true
    addingUser.value = addForm.contactUserId

    const result = await contactStore.addContact(
      addForm.contactUserId,
      addForm.alias.trim() || undefined
    )

    if (result.success) {
      ElMessage.success('联系人请求已发送，等待对方确认')
      emit('success')
      handleClose()
    } else {
      ElMessage.error(result.message || '添加失败')
    }
  } catch (error: any) {
    console.error('添加联系人失败:', error)
    ElMessage.error(error.message || '添加失败，请稍后重试')
  } finally {
    submitting.value = false
    addingUser.value = null
  }
}

// 处理对话框关闭
const handleClose = () => {
  visible.value = false
  
  // 重置状态
  setTimeout(() => {
    searchKeyword.value = ''
    searchResults.value = []
    showResults.value = false
    showAddForm.value = false
    addForm.contactUserId = 0
    addForm.alias = ''
    addingUser.value = null
    submitting.value = false
  }, DIALOG_RESET_DELAY_MS)
}

// 监听对话框显示状态
watch(visible, (newVal) => {
  if (newVal) {
    // 对话框打开时清空状态
    clearSearch()
  }
})
</script>

<style scoped lang="scss">
:deep(.el-dialog) {
  border-radius: var(--lx-radius-lg);
}

.search-section {
  margin-bottom: var(--lx-space-lg);
}

.search-results {
  max-height: min(400px, 45vh);
  overflow-y: auto;
  margin-bottom: var(--lx-space-lg);
}

.result-title {
  font-size: var(--lx-font-size-base);
  font-weight: 600;
  color: var(--lx-text-primary);
  margin-bottom: var(--lx-space-sm);
  display: flex;
  align-items: center;
}

.result-count {
  font-size: var(--lx-font-size-xs);
  color: var(--lx-text-muted);
  margin-left: var(--lx-space-2xs);
}

.user-list {
  display: flex;
  flex-direction: column;
  gap: var(--lx-space-sm);
}

.user-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: var(--lx-space-sm);
  border: 1px solid var(--lx-border-light);
  border-radius: var(--lx-radius-md);
  background: var(--lx-surface-hover);
  transition: all var(--lx-transition-fast);
}

.user-item:hover {
  border-color: var(--lx-primary-lighter);
  background: var(--lx-primary-faint);
  box-shadow: var(--lx-shadow-sm);
}

.user-info {
  display: flex;
  align-items: center;
  flex: 1;
  min-width: 0;
}

.user-details {
  margin-left: var(--lx-space-sm);
  min-width: 0;
}

.user-name {
  display: flex;
  align-items: center;
  min-width: 0;
  margin-bottom: var(--lx-space-2xs);
}

.nickname {
  font-weight: 600;
  color: var(--lx-text-primary);
  font-size: var(--lx-font-size-base);
  margin-right: var(--lx-space-xs);
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.username {
  font-size: var(--lx-font-size-xs);
  color: var(--lx-text-muted);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  flex-shrink: 0;
}

.user-extra {
  display: flex;
  flex-wrap: wrap;
  gap: var(--lx-space-2xs);
}

.user-extra :deep(.el-tag) {
  display: flex;
  align-items: center;
  gap: 2px;
}

.user-actions {
  flex-shrink: 0;
}

.add-form {
  margin-bottom: var(--lx-space-lg);
}

.selected-user {
  display: flex;
  align-items: center;
  padding: var(--lx-space-sm);
  border: 1px solid var(--lx-border-light);
  border-radius: var(--lx-radius-md);
  background: var(--lx-surface-hover);
}

.selected-user-info {
  margin-left: var(--lx-space-sm);
  min-width: 0;
}

.selected-user-name {
  font-weight: 600;
  color: var(--lx-text-primary);
  font-size: var(--lx-font-size-base);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.selected-user-id {
  font-size: var(--lx-font-size-xs);
  color: var(--lx-text-muted);
  margin-top: 2px;
}

.form-actions {
  display: flex;
  justify-content: flex-end;
  gap: var(--lx-space-sm);
  margin-top: var(--lx-space-lg);
}

.loading-state {
  margin-bottom: var(--lx-space-lg);
}

.dialog-footer {
  margin-top: var(--lx-space-lg);
}

.tips {
  margin-top: var(--lx-space-lg);
}

.tip-content {
  font-size: var(--lx-font-size-xs);
  line-height: 1.5;
}

.tip-content p {
  margin: var(--lx-space-2xs) 0;
}

@media (max-width: 768px) {
  :deep(.el-dialog) {
    margin-top: 8vh !important;
  }
}
</style>