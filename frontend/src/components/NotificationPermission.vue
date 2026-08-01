<template>
  <div class="notification-permission-modal">
    <el-dialog
      v-model="visible"
      title="通知权限请求"
      width="min(400px, calc(100vw - 32px))"
      :close-on-click-modal="false"
      :show-close="false"
    >
      <div class="permission-content">
        <div class="permission-icon">
          <el-icon
            :size="60"
            color="#6366f1"
          >
            <Bell />
          </el-icon>
        </div>
        
        <div class="permission-text">
          <h3>启用桌面通知</h3>
          <p>为了及时收到新消息提醒，请允许浏览器发送桌面通知。</p>
          <p class="permission-tip">
            <el-icon><InfoFilled /></el-icon>
            即使浏览器窗口最小化或不在当前标签页，也能收到通知
          </p>
        </div>
        
        <div class="permission-actions">
          <el-button
            type="primary"
            :loading="requesting"
            @click="requestPermission"
          >
            允许通知
          </el-button>
          <el-button
            :disabled="requesting"
            @click="denyPermission"
          >
            暂不开启
          </el-button>
        </div>
        
        <div class="permission-note">
          <p>
            <small>
              您可以在浏览器的设置中随时更改通知权限。
              <el-link
                type="primary"
                size="small"
                @click="showHelp"
              >查看帮助</el-link>
            </small>
          </p>
        </div>
      </div>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { Bell, InfoFilled } from '@element-plus/icons-vue'

const props = defineProps<{
  modelValue: boolean
}>()

const emit = defineEmits<{
  'update:modelValue': [value: boolean]
  'granted': []
  'denied': []
}>()

const visible = ref(props.modelValue)
const requesting = ref(false)

const requestPermission = async () => {
  if (!('Notification' in globalThis)) {
    ElMessage.warning('您的浏览器不支持通知功能')
    emit('denied')
    visible.value = false
    return
  }

  requesting.value = true
  try {
    const permission = await Notification.requestPermission()
    
    if (permission === 'granted') {
      ElMessage.success('通知权限已启用')
      emit('granted')
    } else {
      ElMessage.warning('通知权限被拒绝')
      emit('denied')
    }
  } catch (error: any) {
    console.error('请求通知权限失败:', error)
    ElMessage.error(error.message || '请求通知权限失败')
    emit('denied')
  } finally {
    requesting.value = false
    visible.value = false
  }
}

const denyPermission = () => {
  ElMessage.info('您可以在浏览器设置中手动开启通知权限')
  emit('denied')
  visible.value = false
}

const showHelp = () => {
  ElMessage.info('请参考浏览器帮助文档设置通知权限')
}

watch(() => props.modelValue, (newVal) => {
  visible.value = newVal
})

watch(visible, (newVal) => {
  if (newVal !== props.modelValue) {
    emit('update:modelValue', newVal)
  }
})
</script>

<style scoped lang="scss">
.permission-content {
  text-align: center;
  padding: var(--lx-space-lg) 0;
}

.permission-icon {
  margin-bottom: var(--lx-space-lg);
  display: flex;
  justify-content: center;
}

.permission-text {
  margin-bottom: var(--lx-space-xl);
}

.permission-text h3 {
  margin: 0 0 var(--lx-space-sm);
  font-size: 18px;
  font-weight: 700;
  color: var(--lx-text-primary);
}

.permission-text p {
  margin: 0 0 10px;
  color: var(--lx-text-secondary);
  line-height: 1.5;
  font-size: var(--lx-font-size-base);
}

.permission-tip {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
  margin-top: var(--lx-space-md) !important;
  padding: 10px;
  background: var(--lx-primary-faint);
  border-radius: var(--lx-radius-sm);
  border-left: 4px solid var(--lx-primary);
  color: var(--lx-primary-dark);
  font-size: var(--lx-font-size-sm);
}

.permission-tip .el-icon {
  font-size: 16px;
}

.permission-actions {
  display: flex;
  justify-content: center;
  gap: var(--lx-space-sm);
  margin-bottom: var(--lx-space-lg);
}

.permission-actions .el-button {
  min-width: 120px;
  height: 40px;
  font-size: var(--lx-font-size-base);
}

.permission-note {
  margin-top: var(--lx-space-lg);
  padding-top: var(--lx-space-md);
  border-top: 1px solid var(--lx-border-light);
}

.permission-note p {
  margin: 0;
  color: var(--lx-text-muted);
  font-size: var(--lx-font-size-xs);
  line-height: 1.4;
}

.permission-note .el-link {
  vertical-align: baseline;
}

:deep(.el-dialog__header) {
  border-bottom: 1px solid var(--lx-border-light);
  padding-bottom: 15px;
  margin-bottom: 0;
}

:deep(.el-dialog__body) {
  padding: 0;
}
</style>