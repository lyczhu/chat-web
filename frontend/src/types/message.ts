/** 消息类型，与后端 Message.messageType 字段对齐 */
export type MessageType = 'text' | 'image' | 'system'

/** 消息状态，与后端 Message.status 字段对齐 */
export type MessageStatus = 'sent' | 'delivered' | 'read'

export interface ChatMessage {
  id: number
  senderId: number
  senderUsername: string
  senderNickname: string
  senderAvatar: string
  receiverId: number
  receiverUsername: string
  receiverNickname: string
  receiverAvatar: string
  content: string
  messageType: MessageType
  status: MessageStatus
  createdAt: string
  readAt?: string
}

export interface MessageHistoryRequest {
  contactUserId: number
  page: number
  size: number
}

export interface WebSocketMessage {
  type: 'CHAT' | 'JOIN' | 'LEAVE' | 'TYPING' | 'READ' | 'ERROR'
  senderId?: number
  receiverId?: number
  content?: string
  messageId?: string
  timestamp: string
  status?: MessageStatus
}

/** 消息回执（送达 / 已读） */
export interface Receipt {
  messageId: string
  status: MessageStatus
  timestamp?: string
}

/** 正在输入状态 */
export interface TypingStatus {
  senderId: number
  receiverId?: number
  timestamp?: string
}

/** 在线状态 */
export interface OnlineStatus {
  type: 'JOIN' | 'LEAVE'
  senderId: number
  content?: string
}

/** 连接状态通知 */
export interface ConnectionState {
  connected: boolean
}

/** WebSocket 事件 → 载荷类型映射 */
export interface WebSocketEvents {
  connect: ConnectionState
  disconnect: ConnectionState
  chat: ChatMessage
  receipt: Receipt
  typing: TypingStatus
  online: OnlineStatus
  error: { content: string }
}

export type WebSocketEventName = keyof WebSocketEvents
export type WebSocketEventHandler<K extends WebSocketEventName> = (data: WebSocketEvents[K]) => void
