package com.lawyus.chatweb.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 聊天消息DTO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ChatMessageDto {
    
    private Long id;
    private Long senderId;
    private String senderUsername;
    private String senderNickname;
    private String senderAvatar;
    private Long receiverId;
    private String receiverUsername;
    private String receiverNickname;
    private String receiverAvatar;
    private String content;
    private String messageType;
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime readAt;
}