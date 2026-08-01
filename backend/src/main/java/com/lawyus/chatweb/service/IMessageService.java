package com.lawyus.chatweb.service;

import java.util.List;

import com.lawyus.chatweb.dto.ChatMessageDto;
import com.lawyus.chatweb.entity.Message;
import com.lawyus.chatweb.entity.User;

public interface IMessageService {

    Message saveMessage(Long senderId, Long receiverId, String content);

    List<ChatMessageDto> getMessageHistory(Long userId1, Long userId2, int page, int size);

    List<ChatMessageDto> getRecentMessages(Long userId, int limit);

    void markMessageAsRead(Long messageId, Long readerId);

    void markAllMessagesAsRead(Long senderId, Long receiverId);

    Long getUnreadMessageCount(Long senderId, Long receiverId);

    User getMessageSender(Long messageId);

    Long getCurrentUserId();

    List<ChatMessageDto> getMessageHistoryForCurrentUser(Long contactUserId, int page, int size);

    List<ChatMessageDto> getRecentMessagesForCurrentUser(int limit);

    Long getUnreadMessageCountForCurrentUser(Long contactUserId);

    void markMessagesAsReadForCurrentUser(Long contactUserId);
}