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
            欢迎回来
          </h1>
          <p class="auth-subtitle">
            登录您的账号继续聊天
          </p>
        </div>

        <el-form 
          ref="loginFormRef" 
          :model="loginForm" 
          :rules="loginRules" 
          class="auth-form"
          label-position="top"
          @submit.prevent="handleLogin"
        >
          <el-form-item
            label="账号"
            prop="account"
          >
            <el-input 
              v-model="loginForm.account" 
              placeholder="用户名 / 邮箱 / 手机号"
              size="large"
              :prefix-icon="User"
            />
          </el-form-item>
          
          <el-form-item
            label="密码"
            prop="password"
          >
            <el-input 
              v-model="loginForm.password" 
              type="password" 
              placeholder="请输入密码"
              size="large"
              :prefix-icon="Lock"
              show-password
            />
          </el-form-item>

          <div class="form-options">
            <el-checkbox v-model="loginForm.rememberMe">
              <span class="remember-text">记住我(7天)</span>
            </el-checkbox>
            <el-link
              type="primary"
              class="forgot-link"
              @click="$router.push('/forgot-password')"
            >
              忘记密码？
            </el-link>
          </div>

          <el-form-item class="submit-item">
            <el-button 
              type="primary" 
              native-type="submit" 
              :loading="loading" 
              class="submit-btn lx-btn-gradient"
              size="large"
            >
              <span v-if="!loading">登 录</span>
              <span v-else>登录中...</span>
            </el-button>
          </el-form-item>

          <div class="auth-footer">
            <span class="footer-text">还没有账号？</span>
            <el-link
              type="primary"
              class="switch-link"
              @click="$router.push('/register')"
            >
              立即注册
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
import { STORAGE_KEYS } from '@/constants'

const router = useRouter()
const authStore = useAuthStore()
const loginFormRef = ref<FormInstance>()

const loginForm = reactive({
  account: '',
  password: '',
  rememberMe: false
})

const loginRules: FormRules = {
  account: [
    { required: true, message: '请输入账号', trigger: 'blur' },
    { min: 3, message: '长度至少3个字符', trigger: 'blur' }
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, message: '密码长度至少6位', trigger: 'blur' }
  ]
}

const loading = ref(false)

const handleLogin = async () => {
  if (!loginFormRef.value) return

  try {
    await loginFormRef.value.validate()
    loading.value = true
    const result = await authStore.login(loginForm)

    if (result.success) {
      // 登录成功后根据 "记住我" 决定是否持久化账号（仅账号，不含密码）
      if (loginForm.rememberMe) {
        localStorage.setItem(STORAGE_KEYS.REMEMBERED_ACCOUNT, loginForm.account)
      } else {
        localStorage.removeItem(STORAGE_KEYS.REMEMBERED_ACCOUNT)
      }
      ElMessage.success('登录成功')
      router.push('/chat')
    } else {
      ElMessage.error(result.message || '登录失败')
    }
  } catch (error) {
    console.error('登录失败:', error)
    ElMessage.error('登录失败，请检查输入信息')
  } finally {
    loading.value = false
  }
}

const loadRememberedAccount = () => {
  const rememberedAccount = localStorage.getItem(STORAGE_KEYS.REMEMBERED_ACCOUNT)
  if (rememberedAccount) {
    loginForm.account = rememberedAccount
    loginForm.rememberMe = true
  }
}

loadRememberedAccount()
</script>

<style scoped lang="scss">
@use '@/styles/auth.scss';

.form-options {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: var(--lx-space-xl);
}

.remember-text {
  font-size: var(--lx-font-size-base);
  color: #4b5563;
}

.forgot-link {
  font-size: var(--lx-font-size-base);
  font-weight: 500;
  text-decoration: none;
}

.forgot-link:hover {
  text-decoration: underline;
}
</style>
