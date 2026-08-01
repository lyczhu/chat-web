<template>
  <div class="contact-management">
    <el-card>
      <template #header>
        <div class="header">
          <h3>联系人管理</h3>
          <el-button
            type="primary"
            class="lx-btn-gradient"
            @click="showAddDialog = true"
          >
            添加联系人
          </el-button>
        </div>
      </template>
      <el-table
        v-loading="loading"
        :data="contacts"
        stripe
      >
        <el-table-column
          label="头像"
          width="80"
        >
          <template #default="{ row }">
            <el-avatar
              :size="40"
              :src="row.contactAvatar || '/avatars/default-avatar.png'"
            />
          </template>
        </el-table-column>
        <el-table-column label="昵称">
          <template #default="{ row }">
            {{ row.alias || row.contactNickname || row.contactUsername }}
          </template>
        </el-table-column>
        <el-table-column
          prop="contactUsername"
          label="用户名"
        />
        <el-table-column label="状态">
          <template #default="{ row }">
            <el-tag
              :type="row.status === 'ACTIVE' ? 'success' : 'warning'"
              size="small"
            >
              {{ row.status === 'ACTIVE' ? '已确认' : '待确认' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column
          label="操作"
          width="140"
        >
          <template #default="{ row }">
            <el-button
              type="primary"
              link
              @click="chat(row.contactUserId)"
            >
              聊天
            </el-button>
            <el-button
              type="danger"
              link
              @click="remove(row.contactUserId, row)"
            >
              删除
            </el-button>
          </template>
        </el-table-column>
      </el-table>
      
      <div
        v-if="contacts.length === 0 && !loading"
        class="empty-state"
      >
        <el-empty description="暂无联系人" />
      </div>
    </el-card>

    <AddContactDialog
      v-model="showAddDialog"
      @success="handleAddSuccess"
    />
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { useContactStore } from '@/stores/contact'
import { ElMessage, ElMessageBox } from 'element-plus'
import AddContactDialog from '@/components/AddContactDialog.vue'

const router = useRouter()
const contactStore = useContactStore()
const showAddDialog = ref(false)
const loading = ref(false)

const contacts = computed(() => contactStore.contacts)

onMounted(async () => {
  loading.value = true
  try {
    await contactStore.fetchContacts()
  } finally {
    loading.value = false
  }
})

const chat = (contactUserId: number) => {
  router.push(`/chat/conversation/${contactUserId}`)
}

const remove = async (contactUserId: number, contact: any) => {
  try {
    await ElMessageBox.confirm(
      `确定要删除联系人 ${contact.alias || contact.contactNickname || contact.contactUsername} 吗？`,
      '提示',
      { type: 'warning' }
    )
    const result = await contactStore.deleteContact(contactUserId)
    if (result.success) {
      ElMessage.success('删除成功')
    } else {
      ElMessage.error(result.message || '删除失败')
    }
  } catch {
    // 取消删除
  }
}

const handleAddSuccess = () => {
  contactStore.fetchContacts()
}
</script>

<style scoped lang="scss">
.contact-management {
  padding: var(--lx-space-xl) var(--lx-space-lg);
  height: 100%;
  overflow-y: auto;
  animation: lx-fade-up 0.35s ease-out;

  :deep(.el-card) {
    border-radius: var(--lx-radius-lg);
    border: 1px solid var(--lx-border-light);
    box-shadow: var(--lx-shadow-card);
  }

  :deep(.el-card__header) {
    border-bottom: 1px solid var(--lx-border-light);
    padding: var(--lx-space-md) var(--lx-space-xl);
  }

  :deep(.el-table th.el-table__cell) {
    background: var(--lx-surface-hover);
    color: var(--lx-text-secondary);
    font-weight: 600;
  }
}

.header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.header h3 {
  margin: 0;
  font-size: var(--lx-font-size-lg);
  font-weight: 700;
  color: var(--lx-text-primary);
}

.empty-state {
  padding: var(--lx-space-2xl) 0;
}

@media (max-width: 768px) {
  .contact-management {
    padding: var(--lx-space-md) var(--lx-space-sm);
  }
}
</style>
