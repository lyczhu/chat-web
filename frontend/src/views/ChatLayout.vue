<template>
  <div class="chat-layout">
    <!-- 顶部导航栏 -->
    <header class="app-header">
      <div class="header-left">
        <button
          class="hamburger"
          aria-label="打开联系人列表"
          @click="sidebarOpen = !sidebarOpen"
        >
          <span /><span /><span />
        </button>
        <router-link
          to="/chat"
          class="brand"
        >
          <svg
            class="brand-logo"
            viewBox="0 0 48 48"
            fill="none"
            xmlns="http://www.w3.org/2000/svg"
          >
            <circle
              cx="24"
              cy="24"
              r="22"
              fill="url(#header-gradient)"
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
                id="header-gradient"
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
          <span class="app-title">乐信</span>
        </router-link>
      </div>

      <div class="header-right">
        <ContactRequests
          ref="contactRequestsRef"
          @confirmed="handleContactConfirmed"
        />
        <el-dropdown @command="handleUserCommand">
          <div class="user-info">
            <el-avatar
              :size="36"
              :src="currentUser?.avatarUrl || '/avatars/default-avatar.png'"
            />
            <span class="username">{{
              currentUser?.nickname || currentUser?.username
            }}</span>
            <el-icon class="dropdown-arrow">
              <ArrowDown />
            </el-icon>
          </div>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="profile">
                <el-icon><User /></el-icon>
                个人资料
              </el-dropdown-item>
              <el-dropdown-item command="contacts">
                <el-icon><List /></el-icon>
                联系人管理
              </el-dropdown-item>
              <el-dropdown-item
                divided
                command="logout"
              >
                <el-icon><SwitchButton /></el-icon>
                退出登录
              </el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </div>
    </header>

    <!-- 主内容区域 -->
    <div class="main-container">
      <!-- 移动端遮罩 -->
      <div
        class="sidebar-backdrop"
        :class="{ visible: sidebarOpen }"
        @click="sidebarOpen = false"
      />

      <!-- 左侧联系人侧边栏 -->
      <aside
        class="sidebar"
        :class="{ open: sidebarOpen }"
      >
        <ContactList
          ref="contactListRef"
          :search-keyword="searchKeyword"
          @select-contact="handleSelectContact"
          @add-contact="showAddContactDialog = true"
        />
      </aside>

      <!-- 右侧聊天主区域 -->
      <main class="chat-main">
        <router-view
          v-slot="{ Component }"
          :key="$route.fullPath"
        >
          <component :is="Component" />
        </router-view>
      </main>
    </div>

    <!-- WebSocket连接状态 -->
    <el-dialog
      v-model="showConnectionDialog"
      title="连接状态"
      width="min(400px, calc(100vw - 32px))"
      :close-on-click-modal="false"
      :show-close="false"
    >
      <div class="connection-status">
        <el-alert
          :title="connectionStatus.title"
          :type="connectionStatus.type"
          :closable="false"
          show-icon
        >
          <p>{{ connectionStatus.message }}</p>
        </el-alert>
        <div
          v-if="!connectionStatus.connected"
          class="reconnect-buttons"
        >
          <el-button
            type="primary"
            :loading="reconnecting"
            @click="reconnectWebSocket"
          >
            重新连接
          </el-button>
          <el-button @click="showConnectionDialog = false">
            稍后重试
          </el-button>
        </div>
      </div>
    </el-dialog>

    <!-- 添加联系人对话框 -->
    <AddContactDialog
      v-model="showAddContactDialog"
      @success="handleAddContactSuccess"
    />

    <!-- 通知权限请求 -->
    <NotificationPermission
      v-model="showNotificationPermission"
      @granted="handleNotificationGranted"
      @denied="handleNotificationDenied"
    />
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, onUnmounted, watch } from "vue";
import { useRouter } from "vue-router";
import { useAuthStore } from "@/stores/auth";
import { useContactStore } from "@/stores/contact";
import { useMessageStore } from "@/stores/message";
import { useChatStore } from "@/stores/chat";
import { webSocketService } from "@/utils/websocket";
import ContactList from "@/components/ContactList.vue";
import AddContactDialog from "@/components/AddContactDialog.vue";
import NotificationPermission from "@/components/NotificationPermission.vue";
import ContactRequests from "@/components/ContactRequests.vue";
import { ElMessage, ElMessageBox } from "element-plus";
import { ArrowDown, User, List, SwitchButton } from "@element-plus/icons-vue";
import {
  WS_RECONNECT_DISCONNECT_DELAY_MS,
  WS_RECONNECT_CHECK_DELAY_MS,
  STORAGE_KEYS,
} from "@/constants";

const router = useRouter();
const authStore = useAuthStore();
const contactStore = useContactStore();
const messageStore = useMessageStore();
const chatStore = useChatStore();

// 搜索关键词
const searchKeyword = ref("");

// 移动端侧边栏状态
const sidebarOpen = ref(false);

// 对话框状态
const showAddContactDialog = ref(false);
const showConnectionDialog = ref(false);
const showNotificationPermission = ref(false);

// WebSocket状态
const reconnecting = ref(false);
const connectionStatus = ref({
  connected: false,
  title: "连接中...",
  message: "正在连接到聊天服务器",
  type: "info" as "success" | "warning" | "info" | "error",
});

// 计算属性
const currentUser = computed(() => authStore.currentUser);

// 联系人列表引用
const contactListRef = ref<InstanceType<typeof ContactList>>();

// 处理选择联系人
const handleSelectContact = (contact: any) => {
  sidebarOpen.value = false;
  router.push(`/chat/conversation/${contact.contactUserId}`);
};

// 处理添加联系人成功
const handleAddContactSuccess = () => {
  ElMessage.success("联系人请求已发送");
  contactListRef.value?.refreshContacts();
};

// 处理联系人请求确认
const handleContactConfirmed = () => {
  contactListRef.value?.refreshContacts();
};

// 处理用户操作
const handleUserCommand = (command: string) => {
  switch (command) {
    case "profile":
      router.push("/chat/profile");
      break;
    case "contacts":
      router.push("/chat/contacts");
      break;
    case "logout":
      handleLogout();
      break;
  }
};

// 处理退出登录
const handleLogout = async () => {
  try {
    await ElMessageBox.confirm("确定要退出登录吗？", "提示", {
      confirmButtonText: "确定",
      cancelButtonText: "取消",
      type: "warning",
    });

    // 先断开 WebSocket，避免登出期间触发幽灵重连
    webSocketService.disconnect();

    // 退出登录（调用后端使 token 失效，再清前端状态）
    await authStore.logout();

    // 清除聊天状态
    contactStore.clearState();
    messageStore.clearState();
    chatStore.clearState();

    // 跳转到登录页
    router.push("/login");

    ElMessage.success("退出成功");
  } catch (error) {
    // 用户取消
  }
};

// 处理WebSocket连接状态变化
const handleWebSocketStatusChange = (status: any) => {
  const connected = status.connected || webSocketService.connected;

  connectionStatus.value.connected = connected;

  if (connected) {
    connectionStatus.value.title = "连接成功";
    connectionStatus.value.message = "已连接到聊天服务器";
    connectionStatus.value.type = "success";
    showConnectionDialog.value = false;
  } else {
    connectionStatus.value.title = "连接断开";
    connectionStatus.value.message = "与聊天服务器的连接已断开，请检查网络连接";
    connectionStatus.value.type = "error";
    showConnectionDialog.value = true;
  }
};

// 重新连接WebSocket
const reconnectWebSocket = async () => {
  reconnecting.value = true;
  try {
    webSocketService.disconnect();
    await new Promise((resolve) =>
      setTimeout(resolve, WS_RECONNECT_DISCONNECT_DELAY_MS),
    );
    webSocketService.connect();
    await new Promise((resolve) =>
      setTimeout(resolve, WS_RECONNECT_CHECK_DELAY_MS),
    );
  } finally {
    reconnecting.value = false;
  }
};

// 处理通知权限
const handleNotificationGranted = () => {
  ElMessage.success("通知权限已启用");
  showNotificationPermission.value = false;
};

const handleNotificationDenied = () => {
  ElMessage.warning("通知权限被拒绝，将无法收到桌面通知");
  showNotificationPermission.value = false;
};

// 请求通知权限
const requestNotificationPermission = async () => {
  if ("Notification" in window) {
    const permission = await webSocketService.requestNotificationPermission();
    if (!permission) {
      showNotificationPermission.value = true;
    }
  }
};

// 初始化WebSocket连接
const initWebSocket = () => {
  // 监听连接状态
  webSocketService.on("connect", handleWebSocketStatusChange);
  webSocketService.on("disconnect", handleWebSocketStatusChange);

  // 连接WebSocket
  webSocketService.connect();

  // 显示连接状态
  connectionStatus.value.title = "连接中...";
  connectionStatus.value.message = "正在连接到聊天服务器";
  connectionStatus.value.type = "info";
  showConnectionDialog.value = true;

  // 2秒后检查连接状态
  setTimeout(() => {
    if (!webSocketService.connected) {
      connectionStatus.value.title = "连接失败";
      connectionStatus.value.message = "无法连接到聊天服务器，请检查网络连接";
      connectionStatus.value.type = "error";
    }
  }, WS_RECONNECT_CHECK_DELAY_MS);
};

onMounted(async () => {
  const token = localStorage.getItem(STORAGE_KEYS.TOKEN);
  if (!token) {
    router.push("/login");
    return;
  }

  try {
    await authStore.fetchCurrentUser();
  } catch (error) {
    console.error("获取用户信息失败:", error);
    router.push("/login");
    return;
  }

  await contactStore.fetchContacts();

  initWebSocket();

  await requestNotificationPermission();
});

// 组件卸载
onUnmounted(() => {
  // 移除WebSocket监听
  webSocketService.off("connect", handleWebSocketStatusChange);
  webSocketService.off("disconnect", handleWebSocketStatusChange);
});

// 监听路由变化
watch(
  () => router.currentRoute.value.path,
  (newPath) => {
    if (newPath === "/chat") {
      contactListRef.value?.refreshContacts();
    }
  },
);
</script>

<style scoped lang="scss">
.chat-layout {
  height: 100vh;
  height: 100dvh;
  display: flex;
  flex-direction: column;
  background: var(--lx-bg);
}

// ---- 顶栏 ----
.app-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 var(--lx-space-lg);
  background: var(--lx-surface);
  border-bottom: 1px solid var(--lx-border-light);
  box-shadow: var(--lx-shadow-sm);
  height: var(--lx-header-height);
  flex-shrink: 0;
  position: relative;
  z-index: 200;
}

.header-left {
  display: flex;
  align-items: center;
  gap: var(--lx-space-sm);
}

.hamburger {
  display: none;
  flex-direction: column;
  justify-content: center;
  gap: 5px;
  width: 40px;
  height: 40px;
  padding: 9px;
  border: none;
  background: transparent;
  border-radius: var(--lx-radius-md);
  cursor: pointer;
  transition: background var(--lx-transition-fast);

  span {
    display: block;
    height: 2px;
    width: 100%;
    background: var(--lx-text-primary);
    border-radius: 1px;
    transition:
      transform var(--lx-transition-base),
      opacity var(--lx-transition-base);
  }

  &:hover {
    background: var(--lx-surface-hover);
  }
}

.brand {
  display: flex;
  align-items: center;
  gap: 10px;
  text-decoration: none;
}

.brand-logo {
  width: 32px;
  height: 32px;
  filter: drop-shadow(0 2px 6px rgba(99, 102, 241, 0.3));
}

.app-title {
  font-size: var(--lx-font-size-xl);
  font-weight: 700;
  color: var(--lx-primary-ink);
  letter-spacing: 1px;
}

.header-right {
  display: flex;
  align-items: center;
  gap: var(--lx-space-md);
}

.user-info {
  display: flex;
  align-items: center;
  cursor: pointer;
  padding: 6px 10px;
  border-radius: var(--lx-radius-md);
  transition: background var(--lx-transition-fast);
  outline: none;
}

.user-info:hover {
  background: var(--lx-surface-hover);
}

.username {
  margin: 0 var(--lx-space-xs);
  font-weight: 500;
  color: var(--lx-text-primary);
  max-width: 120px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.dropdown-arrow {
  font-size: 12px;
  color: var(--lx-text-muted);
}

// ---- 主体 ----
.main-container {
  flex: 1;
  display: flex;
  overflow: hidden;
  position: relative;
}

.sidebar {
  width: var(--lx-sidebar-width);
  flex-shrink: 0;
  background: var(--lx-surface);
  border-right: 1px solid var(--lx-border-light);
  overflow: hidden;
  display: flex;
  flex-direction: column;
}

.chat-main {
  flex: 1;
  min-width: 0;
  overflow: hidden;
  background: var(--lx-bg);
}

.sidebar-backdrop {
  display: none;
}

.connection-status {
  text-align: center;
}

.reconnect-buttons {
  margin-top: var(--lx-space-lg);
  display: flex;
  justify-content: center;
  gap: 10px;
}

// ---- 移动端：侧边栏抽屉化 ----
@media (max-width: 768px) {
  .app-header {
    padding: 0 var(--lx-space-sm);
  }

  .hamburger {
    display: flex;
  }

  .username {
    display: none;
  }

  .dropdown-arrow {
    display: none;
  }

  .sidebar {
    position: fixed;
    top: var(--lx-header-height);
    left: 0;
    bottom: 0;
    width: min(84vw, 320px);
    z-index: 300;
    transform: translateX(-100%);
    transition: transform var(--lx-transition-slow);
    box-shadow: none;
  }

  .sidebar.open {
    transform: translateX(0);
    box-shadow: var(--lx-shadow-lg);
  }

  .sidebar-backdrop {
    display: block;
    position: fixed;
    inset: 0;
    top: var(--lx-header-height);
    background: rgba(30, 27, 75, 0.4);
    backdrop-filter: blur(2px);
    z-index: 250;
    opacity: 0;
    pointer-events: none;
    transition: opacity var(--lx-transition-base);
  }

  .sidebar-backdrop.visible {
    opacity: 1;
    pointer-events: auto;
  }
}
</style>
