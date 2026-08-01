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
                fill="url(#fp-gradient)"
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
                  id="fp-gradient"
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
            忘记密码
          </h1>
          <p class="auth-subtitle">
            请按照以下步骤重置您的密码
          </p>
        </div>

        <el-steps
          :active="activeStep"
          finish-status="success"
          simple
          class="reset-steps"
        >
          <el-step title="验证邮箱" />
          <el-step title="输入验证码" />
          <el-step title="重置密码" />
        </el-steps>

        <!-- 步骤1: 验证邮箱 -->
        <div
          v-if="activeStep === 0"
          class="step-form"
        >
          <el-form
            ref="emailFormRef"
            :model="emailForm"
            :rules="emailRules"
            label-position="top"
            @submit.prevent="handleEmailSubmit"
          >
            <el-form-item
              label="注册邮箱"
              prop="email"
            >
              <el-input
                v-model="emailForm.email"
                placeholder="请输入您的注册邮箱"
                type="email"
                size="large"
              >
                <template #prefix>
                  <el-icon><Message /></el-icon>
                </template>
              </el-input>
            </el-form-item>

            <div class="form-actions">
              <el-button
                type="primary"
                size="large"
                class="lx-btn-gradient action-btn"
                :loading="sendingEmail"
                @click="handleEmailSubmit"
              >
                发送验证码
              </el-button>
              <el-button
                size="large"
                class="action-btn"
                @click="$router.push('/login')"
              >
                返回登录
              </el-button>
            </div>
          </el-form>
        </div>

        <!-- 步骤2: 输入验证码 -->
        <div
          v-else-if="activeStep === 1"
          class="step-form"
        >
          <el-form
            ref="codeFormRef"
            :model="codeForm"
            :rules="codeRules"
            label-position="top"
            @submit.prevent="handleCodeSubmit"
          >
            <el-form-item
              label="验证码"
              prop="code"
            >
              <div class="code-input-container">
                <el-input
                  v-model="codeForm.code"
                  placeholder="请输入6位验证码"
                  maxlength="6"
                  size="large"
                >
                  <template #prefix>
                    <el-icon><Key /></el-icon>
                  </template>
                </el-input>
                <el-button
                  type="text"
                  :disabled="countdown > 0"
                  class="resend-btn"
                  @click="resendCode"
                >
                  {{ countdown > 0 ? `${countdown}s后重发` : '重新发送' }}
                </el-button>
              </div>
              <div class="field-hint">
                验证码已发送至 {{ emailForm.email }}，请查收
              </div>
            </el-form-item>

            <div class="form-actions">
              <el-button
                type="primary"
                size="large"
                class="lx-btn-gradient action-btn"
                :loading="verifyingCode"
                @click="handleCodeSubmit"
              >
                验证并继续
              </el-button>
              <el-button
                size="large"
                class="action-btn"
                @click="activeStep = 0"
              >
                上一步
              </el-button>
            </div>
          </el-form>
        </div>

        <!-- 步骤3: 重置密码 -->
        <div
          v-else-if="activeStep === 2"
          class="step-form"
        >
          <el-form
            ref="passwordFormRef"
            :model="passwordForm"
            :rules="passwordRules"
            label-position="top"
            @submit.prevent="handlePasswordSubmit"
          >
            <el-form-item
              label="新密码"
              prop="newPassword"
            >
              <el-input
                v-model="passwordForm.newPassword"
                placeholder="请输入新密码"
                type="password"
                show-password
                size="large"
              >
                <template #prefix>
                  <el-icon><Lock /></el-icon>
                </template>
              </el-input>
              <div class="field-hint">
                密码长度8-20位，需包含字母和数字
              </div>
            </el-form-item>

            <el-form-item
              label="确认新密码"
              prop="confirmPassword"
            >
              <el-input
                v-model="passwordForm.confirmPassword"
                placeholder="请再次输入新密码"
                type="password"
                show-password
                size="large"
              >
                <template #prefix>
                  <el-icon><Lock /></el-icon>
                </template>
              </el-input>
            </el-form-item>

            <div class="form-actions">
              <el-button
                type="primary"
                size="large"
                class="lx-btn-gradient action-btn"
                :loading="resettingPassword"
                @click="handlePasswordSubmit"
              >
                重置密码
              </el-button>
              <el-button
                size="large"
                class="action-btn"
                @click="activeStep = 1"
              >
                上一步
              </el-button>
            </div>
          </el-form>
        </div>

        <!-- 步骤4: 完成 -->
        <div
          v-else
          class="success-step"
        >
          <div class="success-icon">
            <el-icon><CircleCheckFilled /></el-icon>
          </div>
          <h3>密码重置成功！</h3>
          <p>您的密码已成功重置，请使用新密码登录</p>
          <div class="form-actions">
            <el-button
              type="primary"
              size="large"
              class="lx-btn-gradient action-btn"
              @click="$router.push('/login')"
            >
              立即登录
            </el-button>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onUnmounted } from 'vue'
import { ElMessage } from 'element-plus'
import { Message, Key, Lock, CircleCheckFilled } from '@element-plus/icons-vue'
import type { FormInstance, FormRules } from 'element-plus'
import { authApi } from '@/api/auth'
import { VERIFY_CODE_COUNTDOWN_SECONDS } from '@/constants'

// 步骤管理
const activeStep = ref(0)

// 步骤1: 邮箱表单
const emailFormRef = ref<FormInstance>()
const emailForm = reactive({
  email: ''
})
const emailRules = reactive<FormRules>({
  email: [
    { required: true, message: '请输入邮箱地址', trigger: 'blur' },
    { type: 'email', message: '请输入有效的邮箱地址', trigger: 'blur' }
  ]
})
const sendingEmail = ref(false)

// 步骤2: 验证码表单
const codeFormRef = ref<FormInstance>()
const codeForm = reactive({
  code: ''
})
const codeRules = reactive<FormRules>({
  code: [
    { required: true, message: '请输入验证码', trigger: 'blur' },
    { min: 6, max: 6, message: '验证码为6位数字', trigger: 'blur' },
    { pattern: /^\d{6}$/, message: '验证码为6位数字', trigger: 'blur' }
  ]
})
const verifyingCode = ref(false)
const countdown = ref(0)
let countdownTimer: ReturnType<typeof setInterval> | null = null

// 步骤3: 密码表单
const passwordFormRef = ref<FormInstance>()
const passwordForm = reactive({
  newPassword: '',
  confirmPassword: ''
})
const passwordRules = reactive<FormRules>({
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { min: 8, max: 20, message: '密码长度8-20位', trigger: 'blur' },
    { 
      pattern: /^(?=.*[A-Za-z])(?=.*\d)[A-Za-z\d@$!%*#?&]{8,}$/,
      message: '密码需包含字母和数字',
      trigger: 'blur'
    }
  ],
  confirmPassword: [
    { required: true, message: '请确认密码', trigger: 'blur' },
    {
      validator: (_rule, value, callback) => {
        if (value !== passwordForm.newPassword) {
          callback(new Error('两次输入的密码不一致'))
        } else {
          callback()
        }
      },
      trigger: 'blur'
    }
  ]
})
const resettingPassword = ref(false)

// 步骤1: 发送验证码
const handleEmailSubmit = async () => {
  if (!emailFormRef.value) return

  try {
    await emailFormRef.value.validate()
    sendingEmail.value = true

    // 调用API发送验证码
    await authApi.sendResetPasswordCode(emailForm.email)
    
    ElMessage.success('验证码已发送到您的邮箱，请查收')
    activeStep.value = 1
    
    // 开始倒计时
    startCountdown()
  } catch (error) {
    console.error('发送验证码失败:', error)
    if (error instanceof Error) {
      ElMessage.error(error.message)
    }
  } finally {
    sendingEmail.value = false
  }
}

// 步骤2: 验证验证码
const handleCodeSubmit = async () => {
  if (!codeFormRef.value) return

  try {
    await codeFormRef.value.validate()
    verifyingCode.value = true

    // 调用API验证验证码
    await authApi.verifyResetPasswordCode(emailForm.email, codeForm.code)
    
    ElMessage.success('验证码验证成功')
    activeStep.value = 2
  } catch (error) {
    console.error('验证码验证失败:', error)
    if (error instanceof Error) {
      ElMessage.error(error.message)
    }
  } finally {
    verifyingCode.value = false
  }
}

// 步骤3: 重置密码
const handlePasswordSubmit = async () => {
  if (!passwordFormRef.value) return

  try {
    await passwordFormRef.value.validate()
    resettingPassword.value = true

    // 调用API重置密码
    await authApi.resetPassword(
      emailForm.email,
      codeForm.code,
      passwordForm.newPassword
    )
    
    ElMessage.success('密码重置成功！')
    activeStep.value = 3
  } catch (error) {
    console.error('密码重置失败:', error)
    if (error instanceof Error) {
      ElMessage.error(error.message)
    }
  } finally {
    resettingPassword.value = false
  }
}

// 重新发送验证码
const resendCode = async () => {
  try {
    sendingEmail.value = true
    await authApi.sendResetPasswordCode(emailForm.email)
    ElMessage.success('验证码已重新发送')
    startCountdown()
  } catch (error) {
    console.error('重发验证码失败:', error)
    if (error instanceof Error) {
      ElMessage.error(error.message)
    }
  } finally {
    sendingEmail.value = false
  }
}

// 开始倒计时
const startCountdown = () => {
  countdown.value = VERIFY_CODE_COUNTDOWN_SECONDS
  if (countdownTimer) {
    clearInterval(countdownTimer)
  }
  
  countdownTimer = setInterval(() => {
    if (countdown.value > 0) {
      countdown.value--
    } else {
      if (countdownTimer) {
        clearInterval(countdownTimer)
        countdownTimer = null
      }
    }
  }, 1000)
}

// 清理定时器
onUnmounted(() => {
  if (countdownTimer) {
    clearInterval(countdownTimer)
    countdownTimer = null
  }
})
</script>

<style scoped lang="scss">
@use '@/styles/auth.scss';

.auth-container {
  max-width: 480px;
}

.auth-card {
  padding: 40px;
}

.reset-steps {
  margin-bottom: var(--lx-space-xl);

  :deep(.el-step__title) {
    font-size: var(--lx-font-size-xs);
  }
}

.step-form {
  animation: lx-fade-up 0.35s ease-out;
}

.code-input-container {
  display: flex;
  align-items: center;
  gap: var(--lx-space-sm);
  width: 100%;
}

.resend-btn {
  flex-shrink: 0;
  padding: 0;
  height: auto;
  font-weight: 500;
}

.field-hint {
  font-size: var(--lx-font-size-xs);
  color: var(--lx-text-secondary);
  margin-top: var(--lx-space-2xs);
}

.form-actions {
  display: flex;
  gap: var(--lx-space-sm);
  margin-top: var(--lx-space-xl);
}

.action-btn {
  flex: 1;
  height: 44px;
  border-radius: var(--lx-radius-md);
}

.success-step {
  text-align: center;
  padding: var(--lx-space-xl) 0 var(--lx-space-md);
  animation: lx-fade-up 0.35s ease-out;
}

.success-icon {
  margin: 0 auto var(--lx-space-lg);
  width: 72px;
  height: 72px;
  border-radius: 50%;
  background: var(--lx-primary-faint);
  display: flex;
  align-items: center;
  justify-content: center;
  animation: lx-pulse 2s ease-in-out infinite;
}

.success-icon .el-icon {
  font-size: 40px;
  color: var(--lx-success);
}

.success-step h3 {
  margin: 0 0 var(--lx-space-xs);
  color: var(--lx-text-primary);
  font-size: var(--lx-font-size-xl);
  font-weight: 700;
}

.success-step p {
  margin: 0 0 var(--lx-space-lg);
  color: var(--lx-text-secondary);
  font-size: var(--lx-font-size-base);
}

@media (max-width: 480px) {
  .auth-card {
    padding: var(--lx-space-xl);
  }

  .form-actions {
    flex-direction: column;
  }
}
</style>
