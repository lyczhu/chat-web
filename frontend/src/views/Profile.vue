<template>
  <div class="profile-container">
    <el-card class="profile-card">
      <template #header>
        <div class="card-header">
          <span>个人资料</span>
          <el-button
            type="primary"
            class="lx-btn-gradient"
            :loading="loading"
            @click="handleSave"
          >
            保存修改
          </el-button>
        </div>
      </template>

      <el-form
        ref="profileForm"
        :model="profileFormData"
        :rules="rules"
        label-width="80px"
      >
        <el-form-item
          label="用户名"
          prop="username"
        >
          <el-input
            v-model="profileFormData.username"
            :disabled="true"
          />
          <div class="form-tip">
            用户名不可修改
          </div>
        </el-form-item>

        <el-form-item
          label="昵称"
          prop="nickname"
        >
          <el-input
            v-model="profileFormData.nickname"
            placeholder="请输入昵称"
          />
          <div class="form-tip">
            将在聊天中显示
          </div>
        </el-form-item>

        <el-form-item
          label="邮箱"
          prop="email"
        >
          <el-input
            v-model="profileFormData.email"
            placeholder="请输入邮箱"
          />
        </el-form-item>

        <el-form-item
          label="性别"
          prop="gender"
        >
          <el-select
            v-model="profileFormData.gender"
            placeholder="请选择性别"
            style="width: 100%"
          >
            <el-option
              label="男"
              value="MALE"
            />
            <el-option
              label="女"
              value="FEMALE"
            />
            <el-option
              label="保密"
              value="UNKNOWN"
            />
          </el-select>
        </el-form-item>

        <el-form-item
          label="生日"
          prop="birthday"
        >
          <el-date-picker
            v-model="profileFormData.birthday"
            type="date"
            placeholder="选择生日"
            format="YYYY-MM-DD"
            value-format="YYYY-MM-DD"
            style="width: 100%"
          />
        </el-form-item>

        <el-form-item
          label="个人简介"
          prop="bio"
        >
          <el-input
            v-model="profileFormData.bio"
            type="textarea"
            :rows="3"
            placeholder="介绍一下自己吧"
            maxlength="200"
            show-word-limit
          />
        </el-form-item>

        <el-form-item label="头像">
          <div class="avatar-upload">
            <el-avatar
              :size="80"
              :src="avatarUrl"
              class="avatar-preview"
            >
              {{ profileFormData.nickname?.charAt(0) || 'U' }}
            </el-avatar>
            <div class="avatar-actions">
              <el-button
                type="primary"
                size="small"
                @click="showAvatarDialog = true"
              >
                更换头像
              </el-button>
              <div class="avatar-tip">
                支持 JPG、PNG 格式，大小不超过 2MB
              </div>
            </div>
          </div>
        </el-form-item>

        <el-divider />

        <el-form-item label="修改密码">
          <el-button
            type="text"
            @click="handleChangePassword"
          >
            点击修改密码
          </el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <!-- 头像上传对话框 -->
    <el-dialog
      v-model="showAvatarDialog"
      title="更换头像"
      width="min(500px, calc(100vw - 32px))"
    >
      <div class="avatar-upload-dialog">
        <el-upload
          class="avatar-uploader"
          action="#"
          :show-file-list="false"
          :before-upload="beforeAvatarUpload"
          :http-request="handleAvatarUpload"
        >
          <el-avatar
            v-if="avatarPreviewUrl"
            :size="120"
            :src="avatarPreviewUrl"
            class="avatar-preview-large"
          />
          <el-icon
            v-else
            class="avatar-upload-icon"
          >
            <Plus />
          </el-icon>
        </el-upload>
        <div class="upload-tips">
          <p>建议尺寸：200x200 像素</p>
          <p>支持格式：JPG、PNG、GIF</p>
          <p>文件大小：不超过 2MB</p>
        </div>
      </div>
      <template #footer>
        <span class="dialog-footer">
          <el-button @click="showAvatarDialog = false">取消</el-button>
          <el-button
            type="primary"
            :loading="avatarLoading"
            @click="handleAvatarSave"
          >
            保存
          </el-button>
        </span>
      </template>
    </el-dialog>

    <!-- 修改密码对话框 -->
    <el-dialog
      v-model="showPasswordDialog"
      title="修改密码"
      width="min(400px, calc(100vw - 32px))"
    >
      <el-form
        ref="passwordForm"
        :model="passwordFormData"
        :rules="passwordRules"
        label-width="80px"
      >
        <el-form-item
          label="原密码"
          prop="oldPassword"
        >
          <el-input
            v-model="passwordFormData.oldPassword"
            type="password"
            show-password
          />
        </el-form-item>
        <el-form-item
          label="新密码"
          prop="newPassword"
        >
          <el-input
            v-model="passwordFormData.newPassword"
            type="password"
            show-password
          />
          <div class="form-tip">
            密码需包含字母和数字，长度6-20位
          </div>
        </el-form-item>
        <el-form-item
          label="确认密码"
          prop="confirmPassword"
        >
          <el-input
            v-model="passwordFormData.confirmPassword"
            type="password"
            show-password
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <span class="dialog-footer">
          <el-button @click="showPasswordDialog = false">取消</el-button>
          <el-button
            type="primary"
            :loading="passwordLoading"
            @click="handlePasswordSave"
          >
            确认修改
          </el-button>
        </span>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted, computed } from 'vue'
import { ElMessage, ElMessageBox, type FormInstance } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import { useAuthStore } from '@/stores/auth'
import { useUserProfileStore } from '@/stores/userProfile'
import { changePassword, uploadAvatar } from '@/api/userProfile'
import { logger } from '@/utils/logger'
import type { UserProfile, PasswordChangeRequest } from '@/types/userProfile'

const authStore = useAuthStore()
const userProfileStore = useUserProfileStore()
const profileForm = ref<FormInstance>()
const passwordForm = ref<FormInstance>()

const loading = ref(false)
const avatarLoading = ref(false)
const passwordLoading = ref(false)
const showAvatarDialog = ref(false)
const showPasswordDialog = ref(false)

const profileFormData = reactive({
  username: '',
  nickname: '',
  email: '',
  gender: 'UNKNOWN' as 'MALE' | 'FEMALE' | 'UNKNOWN',
  birthday: '',
  bio: '',
  avatar: ''
})

const avatarPreviewUrl = ref('')
const avatarFile = ref<File | null>(null)
const passwordFormData = reactive({
  oldPassword: '',
  newPassword: '',
  confirmPassword: ''
})

const rules = {
  nickname: [
    { required: true, message: '请输入昵称', trigger: 'blur' },
    { min: 2, max: 20, message: '昵称长度在 2 到 20 个字符', trigger: 'blur' }
  ],
  email: [
    { required: true, message: '请输入邮箱', trigger: 'blur' },
    { type: 'email', message: '请输入正确的邮箱地址', trigger: 'blur' }
  ]
}

const passwordRules = {
  oldPassword: [
    { required: true, message: '请输入原密码', trigger: 'blur' }
  ],
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { min: 6, max: 20, message: '密码长度在 6 到 20 个字符', trigger: 'blur' },
    {
      pattern: /^(?=.*[A-Za-z])(?=.*\d).+$/,
      message: '密码必须包含字母和数字',
      trigger: 'blur'
    }
  ],
  confirmPassword: [
    { required: true, message: '请确认密码', trigger: 'blur' },
    {
      validator: (_rule: any, value: string, callback: any) => {
        if (value === passwordFormData.newPassword) {
          callback()
        } else {
          callback(new Error('两次输入密码不一致'))
        }
      },
      trigger: 'blur'
    }
  ]
}

const avatarUrl = computed(() => {
  if (profileFormData.avatar) {
    return profileFormData.avatar
  }
  return '/default-avatar.png'
})

// 加载用户资料
const loadProfile = async () => {
  try {
    const user = authStore.user
    if (user) {
      profileFormData.username = user.username || ''
      profileFormData.nickname = user.nickname || ''
      profileFormData.email = user.email || ''
      profileFormData.gender = (user.gender as 'MALE' | 'FEMALE' | 'UNKNOWN') || 'UNKNOWN'
      profileFormData.birthday = user.birthday || ''
      profileFormData.bio = user.bio || ''
      profileFormData.avatar = user.avatar || ''
    }
  } catch (error) {
    logger.error('加载用户资料失败:', error)
  }
}

// 保存资料
const handleSave = async () => {
  if (!profileForm.value) return

  try {
    await profileForm.value.validate()
    loading.value = true

    const requestData: Partial<UserProfile> = {}
    
    if (profileFormData.nickname && profileFormData.nickname.trim()) {
      requestData.nickname = profileFormData.nickname.trim()
    }
    
    if (profileFormData.email && profileFormData.email.trim()) {
      requestData.email = profileFormData.email.trim()
    }
    
    if (profileFormData.gender) {
      requestData.gender = profileFormData.gender
    }
    
    if (profileFormData.birthday) {
      requestData.birthday = profileFormData.birthday
    }
    
    if (profileFormData.bio && profileFormData.bio.trim()) {
      requestData.bio = profileFormData.bio.trim()
    }

    await userProfileStore.updateProfile(requestData)
    await authStore.fetchCurrentUser()
    
    ElMessage.success('资料更新成功')
  } catch (error) {
    logger.error('保存资料失败:', error)
  } finally {
    loading.value = false
  }
}

// 头像上传前检查
const beforeAvatarUpload = (file: File) => {
  const isImage = file.type.startsWith('image/')
  const isLt2M = file.size / 1024 / 1024 < 2

  if (!isImage) {
    ElMessage.error('只能上传图片文件!')
    return false
  }
  if (!isLt2M) {
    ElMessage.error('图片大小不能超过 2MB!')
    return false
  }

  const reader = new FileReader()
  reader.onload = (e) => {
    avatarPreviewUrl.value = e.target?.result as string
  }
  reader.readAsDataURL(file)
  
  avatarFile.value = file
  return true
}

const handleAvatarUpload = async ({ file }: { file: File }) => {
  try {
    avatarLoading.value = true

    const result = await uploadAvatar(file)
    profileFormData.avatar = result.avatarUrl
    await authStore.fetchCurrentUser()
    ElMessage.success('头像上传成功')
    showAvatarDialog.value = false
  } catch (error) {
    logger.error('头像上传失败:', error)
    ElMessage.error('头像上传失败，请重试')
  } finally {
    avatarLoading.value = false
  }
}

const handleAvatarSave = async () => {
  if (!avatarFile.value) {
    ElMessage.warning('请先选择头像图片')
    return
  }
  await handleAvatarUpload({ file: avatarFile.value })
}

// 修改密码
const handleChangePassword = () => {
  showPasswordDialog.value = true
  // 重置表单
  passwordFormData.oldPassword = ''
  passwordFormData.newPassword = ''
  passwordFormData.confirmPassword = ''
}

const handlePasswordSave = async () => {
  if (!passwordForm.value) return

  try {
    await passwordForm.value.validate()
    passwordLoading.value = true

    const requestData: PasswordChangeRequest = {
      oldPassword: passwordFormData.oldPassword,
      newPassword: passwordFormData.newPassword
    }

    await changePassword(requestData)
    
    ElMessage.success('密码修改成功')
    showPasswordDialog.value = false
    
    // 可选：登出用户
    await ElMessageBox.confirm('密码已修改，是否重新登录？', '提示', {
      confirmButtonText: '重新登录',
      cancelButtonText: '稍后',
      type: 'warning'
    })
    await authStore.logout()
    
  } catch (error) {
    logger.error('修改密码失败:', error)
  } finally {
    passwordLoading.value = false
  }
}

onMounted(() => {
  loadProfile()
})
</script>

<style scoped lang="scss">
.profile-container {
  max-width: 720px;
  margin: 0 auto;
  padding: var(--lx-space-xl) var(--lx-space-lg);
  height: 100%;
  overflow-y: auto;
  animation: lx-fade-up 0.35s ease-out;
}

.profile-card {
  border-radius: var(--lx-radius-lg);
  border: 1px solid var(--lx-border-light);
  box-shadow: var(--lx-shadow-card);

  :deep(.el-card__header) {
    border-bottom: 1px solid var(--lx-border-light);
    padding: var(--lx-space-md) var(--lx-space-xl);
  }
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-size: var(--lx-font-size-lg);
  font-weight: 700;
  color: var(--lx-text-primary);
}

.form-tip {
  font-size: var(--lx-font-size-xs);
  color: var(--lx-text-muted);
  margin-top: var(--lx-space-2xs);
}

.avatar-upload {
  display: flex;
  align-items: center;
  gap: var(--lx-space-lg);
}

.avatar-preview {
  background: var(--lx-gradient);
  color: white;
  font-weight: bold;
  box-shadow: 0 4px 14px rgba(99, 102, 241, 0.3);
}

.avatar-actions {
  display: flex;
  flex-direction: column;
  gap: var(--lx-space-xs);
}

.avatar-tip {
  font-size: var(--lx-font-size-xs);
  color: var(--lx-text-muted);
}

.avatar-upload-dialog {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: var(--lx-space-lg);
}

.avatar-uploader {
  border: 2px dashed var(--lx-border);
  border-radius: var(--lx-radius-md);
  cursor: pointer;
  width: 200px;
  height: 200px;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: border-color var(--lx-transition-base), background var(--lx-transition-base);
}

.avatar-uploader:hover {
  border-color: var(--lx-primary);
  background: var(--lx-primary-faint);
}

.avatar-upload-icon {
  font-size: 28px;
  color: var(--lx-text-muted);
}

.avatar-preview-large {
  border-radius: 50%;
}

.upload-tips {
  text-align: center;
  color: var(--lx-text-muted);
  font-size: var(--lx-font-size-base);
}

.upload-tips p {
  margin: var(--lx-space-2xs) 0;
}

.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: var(--lx-space-sm);
}

@media (max-width: 768px) {
  .profile-container {
    padding: var(--lx-space-md) var(--lx-space-sm);
  }

  .avatar-upload {
    flex-direction: column;
    align-items: flex-start;
  }
}
</style>