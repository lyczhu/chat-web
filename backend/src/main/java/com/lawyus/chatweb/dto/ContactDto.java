package com.lawyus.chatweb.dto;

import com.lawyus.chatweb.entity.ContactStatus;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ContactDto {
    
    private Long id;
    private Long contactUserId;
    private String contactUsername;
    private String contactNickname;
    private String contactAvatar;
    private String alias;
    private ContactStatus status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    private Integer unreadCount;
    private LocalDateTime lastMessageTime;
    private String lastMessageContent;
}