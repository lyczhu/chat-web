import SockJS from 'sockjs-client'
import { Client, type IMessage, type StompSubscription } from '@stomp/stompjs'
import { useAuthStore } from '@/stores/auth'
import { useMessageStore } from '@/stores/message'
import { useChatStore } from '@/stores/chat'
import { ElMessage } from 'element-plus'
import { logger } from '@/utils/logger'
import type {
  ChatMessage,
  Receipt,
  TypingStatus,
  OnlineStatus,
  WebSocketEventName,
  WebSocketEventHandler
} from '@/types/message'

class WebSocketService {
  private client: Client | null = null
  private isConnected: boolean = false
  // 标记主动断开，避免触发自动重连（登出/切换账号场景）
  private manualClose: boolean = false
  private readonly reconnectDelay: number = 3000
  private readonly messageCallbacks: Map<WebSocketEventName, WebSocketEventHandler<WebSocketEventName>[]> = new Map()
  private subscriptions: StompSubscription[] = []

  // 连接WebSocket
  connect(): void {
    const authStore = useAuthStore()

    if (!authStore.token) {
      logger.warn('未找到认证令牌，无法连接WebSocket')
      return
    }

    if (this.client && this.isConnected) {
      logger.info('WebSocket已连接')
      return
    }

    // 每次主动连接都重置 manualClose 标志
    this.manualClose = false

    // 创建STOMP客户端，依赖 STOMP 库自带重连（reconnectDelay）
    // 不再手写 onWebSocketClose 中的 setTimeout 重连，避免双机制冲突
    this.client = new Client({
      webSocketFactory: () => new SockJS(import.meta.env.VITE_WS_URL || 'http://localhost:8080/ws'),
      connectHeaders: {
        Authorization: `Bearer ${authStore.token}`
      },
      debug: (str: string) => {
        if (import.meta.env.DEV) {
          logger.info('STOMP:', str)
        }
      },
      reconnectDelay: this.reconnectDelay,
      heartbeatIncoming: 4000,
      heartbeatOutgoing: 4000,
      onConnect: () => {
        logger.info('WebSocket连接成功')
        this.isConnected = true
        this.setupSubscriptions()
        this.notifyMessage('connect', { connected: true })
      },
      onStompError: (frame) => {
        logger.error('WebSocket错误:', frame)
        ElMessage.error('WebSocket连接错误')
      },
      onDisconnect: () => {
        logger.info('WebSocket断开连接')
        this.isConnected = false
        this.notifyMessage('disconnect', { connected: false })
      },
      onWebSocketClose: () => {
        logger.info('WebSocket关闭')
        this.isConnected = false
        // 主动断开时不再触发任何重连逻辑，由 STOMP 库的 reconnectDelay 控制
        if (this.manualClose) {
          logger.info('主动断开，跳过重连')
        }
      }
    })

    this.client.activate()
  }

  // 断开连接
  disconnect(): void {
    // 标记主动断开，阻止 onWebSocketClose 回调中的幽灵重连
    this.manualClose = true
    if (this.client) {
      this.teardownSubscriptions()
      this.client.deactivate()
      this.isConnected = false
      this.client = null
      logger.info('WebSocket已断开')
    }
  }

  // 解除全部订阅（重连/断开前调用，避免重复订阅）
  private teardownSubscriptions(): void {
    this.subscriptions.forEach(sub => {
      try {
        sub.unsubscribe()
      } catch (error) {
        logger.error('解除订阅失败:', error)
      }
    })
    this.subscriptions = []
  }

  // 设置订阅
  private setupSubscriptions(): void {
    if (!this.client || !this.isConnected) {
      return
    }

    // 重连成功后先解绑旧订阅，避免重复订阅导致回调重复执行
    this.teardownSubscriptions()

    const messageStore = useMessageStore()
    const chatStore = useChatStore()

    // 订阅个人消息队列
    this.subscriptions.push(
      this.client.subscribe('/user/queue/messages', (message: IMessage) => {
        try {
          const chatMessage = JSON.parse(message.body) as ChatMessage
          // 避免打印消息明文，仅记录元信息
          logger.debug('收到消息 id=', chatMessage.id, 'sender=', chatMessage.senderId)

          // 添加到消息列表
          messageStore.addMessage(chatMessage)

          // 触发消息通知
          this.notifyMessage('chat', chatMessage)

          // 显示桌面通知
          if (document.hidden && Notification.permission === 'granted') {
            this.showNotification('新消息', chatMessage.content)
          }
        } catch (error) {
          logger.error('解析消息失败:', error)
        }
      })
    )

    // 订阅回执队列
    this.subscriptions.push(
      this.client.subscribe('/user/queue/receipts', (message: IMessage) => {
        try {
          const receipt = JSON.parse(message.body) as Receipt
          logger.debug('收到回执 messageId=', receipt.messageId, 'status=', receipt.status)

          // 更新消息状态，parseInt 结果需做 NaN 防护
          if (receipt.messageId) {
            const messageId = parseInt(receipt.messageId, 10)
            if (!Number.isNaN(messageId)) {
              messageStore.updateMessageStatus(messageId, receipt.status)
            }
          }

          this.notifyMessage('receipt', receipt)
        } catch (error) {
          logger.error('解析回执失败:', error)
        }
      })
    )

    // 订阅正在输入状态
    this.subscriptions.push(
      this.client.subscribe('/user/queue/typing', (message: IMessage) => {
        try {
          const typing = JSON.parse(message.body) as TypingStatus
          logger.debug('收到正在输入状态 senderId=', typing.senderId)
          this.notifyMessage('typing', typing)
        } catch (error) {
          logger.error('解析正在输入状态失败:', error)
        }
      })
    )

    // 订阅错误队列
    this.subscriptions.push(
      this.client.subscribe('/user/queue/errors', (message: IMessage) => {
        try {
          const error = JSON.parse(message.body) as { content: string }
          logger.error('收到错误:', error)
          ElMessage.error(error.content || '未知错误')
          this.notifyMessage('error', error)
        } catch (error) {
          logger.error('解析错误失败:', error)
        }
      })
    )

    // 订阅在线状态
    this.subscriptions.push(
      this.client.subscribe('/topic/online', (message: IMessage) => {
        try {
          const onlineStatus = JSON.parse(message.body) as OnlineStatus
          logger.debug('收到在线状态 type=', onlineStatus.type, 'senderId=', onlineStatus.senderId)

          if (onlineStatus.type === 'JOIN') {
            chatStore.setUserOnline(onlineStatus.senderId)
          } else if (onlineStatus.type === 'LEAVE') {
            chatStore.setUserOffline(onlineStatus.senderId)
          }

          this.notifyMessage('online', onlineStatus)
        } catch (error) {
          logger.error('解析在线状态失败:', error)
        }
      })
    )

    // 发送上线通知
    this.sendMessage('/app/user.online', {})
  }

  // 发送消息
  sendMessage(destination: string, body: unknown): void {
    if (!this.client || !this.isConnected) {
      logger.error('WebSocket未连接，无法发送消息')
      ElMessage.warning('连接已断开，请刷新页面重试')
      return
    }

    try {
      this.client.publish({
        destination,
        body: JSON.stringify(body)
      })
    } catch (error) {
      logger.error('发送消息失败:', error)
      ElMessage.error('发送消息失败')
    }
  }

  // 发送聊天消息
  sendChatMessage(receiverId: number, content: string): void {
    this.sendMessage('/app/chat.send', {
      type: 'CHAT',
      receiverId,
      content,
      timestamp: new Date().toISOString()
    })
  }

  // 发送已读回执
  sendReadReceipt(messageId: number): void {
    this.sendMessage('/app/chat.read', {
      messageId: messageId.toString(),
      type: 'READ',
      timestamp: new Date().toISOString()
    })
  }

  // 发送正在输入状态
  sendTypingStatus(receiverId: number): void {
    this.sendMessage('/app/chat.typing', {
      receiverId,
      type: 'TYPING',
      timestamp: new Date().toISOString()
    })
  }

  // 注册消息回调
  on<K extends WebSocketEventName>(event: K, callback: WebSocketEventHandler<K>): void {
    if (!this.messageCallbacks.has(event)) {
      this.messageCallbacks.set(event, [])
    }
    this.messageCallbacks.get(event)!.push(callback as WebSocketEventHandler<WebSocketEventName>)
  }

  // 移除消息回调
  off<K extends WebSocketEventName>(event: K, callback: WebSocketEventHandler<K>): void {
    const callbacks = this.messageCallbacks.get(event)
    if (callbacks) {
      const index = callbacks.indexOf(callback as WebSocketEventHandler<WebSocketEventName>)
      if (index > -1) {
        callbacks.splice(index, 1)
      }
    }
  }

  // 通知消息
  private notifyMessage<K extends WebSocketEventName>(event: K, data: Parameters<WebSocketEventHandler<K>>[0]): void {
    const callbacks = this.messageCallbacks.get(event)
    if (callbacks) {
      callbacks.forEach(callback => {
        try {
          callback(data)
        } catch (error) {
          logger.error(`执行回调函数失败 (${event}):`, error)
        }
      })
    }
  }

  // 显示桌面通知
  private showNotification(title: string, body: string): void {
    if ('Notification' in globalThis && Notification.permission === 'granted') {
      new Notification(title, {
        body,
        icon: '/favicon.ico'
      })
    }
  }

  // 请求通知权限
  requestNotificationPermission(): Promise<boolean> {
    return new Promise((resolve) => {
      if (!('Notification' in globalThis)) {
        resolve(false)
        return
      }

      if (Notification.permission === 'granted') {
        resolve(true)
      } else if (Notification.permission === 'denied') {
        resolve(false)
      } else {
        Notification.requestPermission().then(permission => {
          resolve(permission === 'granted')
        })
      }
    })
  }

  // 检查连接状态
  get connected(): boolean {
    return this.isConnected
  }
}

// 创建单例实例
export const webSocketService = new WebSocketService()

// 导出Vue插件
export default {
  install: (app: any) => {
    app.config.globalProperties.$websocket = webSocketService
    app.provide('websocket', webSocketService)
  }
}
