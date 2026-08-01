<template>
  <div class="auth-page">
    <div class="auth-background">
      <div class="floating-shapes">
        <div class="shape shape-1" />
        <div class="shape shape-2" />
        <div class="shape shape-3" />
        <div class="shape shape-4" />
        <div class="shape shape-5" />
      </div>
    </div>
    
    <div class="auth-container">
      <div class="auth-card">
        <div class="auth-header">
          <div class="logo">
            <svg
              viewBox="0 0 48 48"
              fill="none"
              xmlns="http://www.w3.org/2000/svg"
            >
              <circle
                cx="24"
                cy="24"
                r="22"
                fill="url(#gradient)"
              />
              <path
                d="M16 20C16 16.6863 18.6863 14 22 14H26C29.3137 14 32 16.6863 32 20V28C32 31.3137 29.3137 34 26 34H22C18.6863 34 16 31.3137 16 28V20Z"
                fill="white"
                fill-opacity="0.9"
              />
              <circle
                cx="21"
                cy="22"
                r="2"
                fill="#6366f1"
              />
              <circle
                cx="27"
                cy="22"
                r="2"
                fill="#6366f1"
              />
              <path
                d="M21 27C21 27 22.5 29 24 29C25.5 29 27 27 27 27"
                stroke="#6366f1"
                stroke-width="2"
                stroke-linecap="round"
              />
              <defs>
                <linearGradient
                  id="gradient"
                  x1="0"
                  y1="0"
                  x2="48"
                  y2="48"
                >
                  <stop stop-color="#6366f1" />
                  <stop
                    offset="1"
                    stop-color="#8b5cf6"
                  />
                </linearGradient>
              </defs>
            </svg>
          </div>
          <h1 class="auth-title">
            创建账号
          </h1>
          <p class="auth-subtitle">
            开始您的聊天之旅
          </p>
        </div>

        <el-form 
          ref="registerFormRef" 
          :model="registerForm" 
          :rules="registerRules" 
          class="auth-form"
          label-position="top"
          @submit.prevent="handleRegister"
        >
          <el-form-item
            label="用户名"
            prop="username"
          >
            <el-input 
              v-model="registerForm.username" 
              placeholder="请输入用户名"
              size="large"
              :prefix-icon="User"
            />
          </el-form-item>
          
          <!-- <el-form-item
            label="昵称"
            prop="nickname"
          >
            <el-input 
              v-model="registerForm.nickname" 
              placeholder="请输入昵称（可选）"
              size="large"
              :prefix-icon="UserFilled"
            />
          </el-form-item> -->

          <el-form-item
            label="密码"
            prop="password"
          >
            <el-input 
              v-model="registerForm.password" 
              type="password" 
              placeholder="请输入密码"
              size="large"
              :prefix-icon="Lock"
              show-password
            />
          </el-form-item>
          
          <el-form-item
            label="确认密码"
            prop="confirmPassword"
          >
            <el-input 
              v-model="registerForm.confirmPassword" 
              type="password" 
              placeholder="请再次输入密码"
              size="large"
              :prefix-icon="Lock"
              show-password
            />
          </el-form-item>

          <el-form-item class="submit-item">
            <el-button 
              type="primary" 
              native-type="submit" 
              :loading="loading" 
              class="submit-btn lx-btn-gradient"
              size="large"
            >
              <span v-if="!loading">注 册</span>
              <span v-else>注册中...</span>
            </el-button>
          </el-form-item>

          <div class="auth-footer">
            <span class="footer-text">已有账号？</span>
            <el-link
              type="primary"
              class="switch-link"
              @click="$router.push('/login')"
            >
              立即登录
            </el-link>
          </div>
        </el-form>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { User, Lock } from '@element-plus/icons-vue'

const router = useRouter()
const authStore = useAuthStore()
const registerFormRef = ref<FormInstance>()

const registerForm = reactive({
  username: '',
  password: '',
  confirmPassword: '',
  nickname: '',
  phone: '',
  email: ''
})

const validateConfirmPassword = (_rule: any, value: string, callback: any) => {
  if (value === registerForm.password) {
    callback()
  } else {
    callback(new Error('两次输入的密码不一致'))
  }
}

const registerRules: FormRules = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { min: 3, max: 20, message: '用户名长度为3-20个字符', trigger: 'blur' },
    { pattern: /^\w+$/, message: '用户名只能包含字母、数字和下划线', trigger: 'blur' }
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, max: 20, message: '密码长度为6-20个字符', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: '请确认密码', trigger: 'blur' },
    { validator: validateConfirmPassword, trigger: 'blur' }
  ]
}

const loading = ref(false)

const handleRegister = async () => {
  if (!registerFormRef.value) return

  try {
    await registerFormRef.value.validate()
    loading.value = true

    const registerData: {
      username: string
      password: string
      nickname: string
      phone?: string
      email?: string
    } = {
      username: registerForm.username,
      password: registerForm.password,
      nickname: registerForm.nickname || registerForm.username
    }

    if (registerForm.phone && registerForm.phone.trim()) {
      registerData.phone = registerForm.phone.trim()
    }

    if (registerForm.email && registerForm.email.trim()) {
      registerData.email = registerForm.email.trim()
    }

    const result = await authStore.register(registerData)

    if (result.success) {
      ElMessage.success('注册成功')
      router.push('/chat')
    } else {
      ElMessage.error(result.message || '注册失败')
    }
  } catch (error) {
    console.error('注册失败:', error)
  } finally {
    loading.value = false
  }
}
</script>

<style scoped lang="scss">
@use '@/styles/auth.scss';
</style>
