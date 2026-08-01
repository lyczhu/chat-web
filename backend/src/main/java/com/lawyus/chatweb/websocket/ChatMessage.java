package com.lawyus.chatweb.websocket;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * WebSocket聊天消息DTO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ChatMessage {
    
    /**
     * 消息类型枚举
     */
    public enum MessageType {
        CHAT,       // 聊天消息
        JOIN,       // 加入聊天
        LEAVE,      // 离开聊天
        TYPING,     // 正在输入
        READ,       // 已读回执
        ERROR       // 错误消息
    }
    
    private MessageType type;
    private Long senderId;
    private Long receiverId;
    private String content;
    private String messageId;
    private LocalDateTime timestamp;
    private String status; // sent, delivered, read
    
    public ChatMessage(MessageType type, Long senderId, Long receiverId, String content) {
        this.type = type;
        this.senderId = senderId;
        this.receiverId = receiverId;
        this.content = content;
        this.timestamp = LocalDateTime.now();
        this.status = "sent";
    }
}