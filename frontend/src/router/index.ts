import { createRouter, createWebHistory } from 'vue-router'
import { STORAGE_KEYS } from '@/constants'

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes: [
    {
      path: '/',
      redirect: '/login'
    },
    {
      path: '/login',
      name: 'login',
      component: () => import('@/views/Login.vue'),
      meta: { requiresAuth: false }
    },
    {
      path: '/register',
      name: 'register',
      component: () => import('@/views/Register.vue'),
      meta: { requiresAuth: false }
    },
    {
      path: '/forgot-password',
      name: 'forgot-password',
      component: () => import('@/views/ForgotPassword.vue'),
      meta: { requiresAuth: false }
    },
    {
      path: '/chat',
      name: 'chat',
      component: () => import('@/views/ChatLayout.vue'),
      meta: { requiresAuth: true },
      children: [
        {
          path: '',
          name: 'chat-home',
          component: () => import('@/views/ChatHome.vue')
        },
        {
          path: 'conversation/:contactId',
          name: 'conversation',
          component: () => import('@/views/Conversation.vue'),
          props: true
        },
        {
          path: 'profile',
          name: 'profile',
          component: () => import('@/views/Profile.vue')
        },
        {
          path: 'user/:userId',
          name: 'user-profile',
          component: () => import('@/views/UserProfile.vue'),
          props: true
        },
        {
          path: 'contacts',
          name: 'contacts',
          component: () => import('@/views/ContactManagement.vue')
        }
      ]
    }
  ]
})

// 路由守卫
router.beforeEach((to, _from) => {
  const token = localStorage.getItem(STORAGE_KEYS.TOKEN)
  
  // 检查路由是否需要认证
  if (to.meta.requiresAuth && !token) {
    // 如果需要认证但用户未登录，重定向到登录页
    return '/login'
  } else if ((to.path === '/login' || to.path === '/register') && token) {
    // 如果用户已登录但尝试访问登录/注册页，重定向到聊天主页
    return '/chat'
  }
})

export default router