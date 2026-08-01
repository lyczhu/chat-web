package com.lawyus.chatweb.service.impl;

import java.time.LocalDateTime;
import java.util.List;

import com.lawyus.chatweb.security.CurrentUserProvider;
import com.lawyus.chatweb.service.IContactService;
import com.lawyus.chatweb.service.IMessageService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.lawyus.chatweb.dto.ChatMessageDto;
import com.lawyus.chatweb.entity.Message;
import com.lawyus.chatweb.entity.User;
import com.lawyus.chatweb.exception.ForbiddenException;
import com.lawyus.chatweb.exception.ResourceNotFoundException;
import com.lawyus.chatweb.repository.MessageRepository;
import com.lawyus.chatweb.repository.UserRepository;

@Service
public class MessageServiceImpl implements IMessageService {

    private final MessageRepository messageRepository;
    private final UserRepository userRepository;
    private final IContactService contactService;
    private final CurrentUserProvider currentUserProvider;

    public MessageServiceImpl(
            MessageRepository messageRepository,
            UserRepository userRepository,
            IContactService contactService,
            CurrentUserProvider currentUserProvider) {
        this.messageRepository = messageRepository;
        this.userRepository = userRepository;
        this.contactService = contactService;
        this.currentUserProvider = currentUserProvider;
    }

    @Override
    public Long getCurrentUserId() {
        return currentUserProvider.getCurrentUserId();
    }

    @Override
    public List<ChatMessageDto> getMessageHistoryForCurrentUser(Long contactUserId, int page, int size) {
        Long currentUserId = currentUserProvider.getCurrentUserId();
        return getMessageHistory(currentUserId, contactUserId, page, size);
    }

    @Override
    public List<ChatMessageDto> getRecentMessagesForCurrentUser(int limit) {
        Long currentUserId = currentUserProvider.getCurrentUserId();
        return getRecentMessages(currentUserId, limit);
    }

    @Override
    public Long getUnreadMessageCountForCurrentUser(Long contactUserId) {
        Long currentUserId = currentUserProvider.getCurrentUserId();
        return getUnreadMessageCount(contactUserId, currentUserId);
    }

    @Override
    public void markMessagesAsReadForCurrentUser(Long contactUserId) {
        Long currentUserId = currentUserProvider.getCurrentUserId();
        markAllMessagesAsRead(contactUserId, currentUserId);
    }

    @Transactional
    @Override
    public Message saveMessage(Long senderId, Long receiverId, String content) {
        // 使用懒加载代理建立外键关联，无需真实查询用户实体
        User sender = userRepository.getReferenceById(senderId);
        User receiver = userRepository.getReferenceById(receiverId);

        Message message = new Message();
        message.setSender(sender);
        message.setReceiver(receiver);
        message.setContent(content);
        message.setMessageType("text");
        message.setStatus("sent");
        message.setCreatedAt(LocalDateTime.now());

        Message savedMessage = messageRepository.save(message);

        contactService.incrementUnreadCount(senderId, receiverId);

        return savedMessage;
    }

    @Override
    public List<ChatMessageDto> getMessageHistory(Long userId1, Long userId2, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        Page<Message> messagePage = messageRepository.findMessagesBetweenUsers(userId1, userId2, pageable);
        return messagePage.getContent().stream().map(this::convertToDto).toList();
    }

    @Override
    public List<ChatMessageDto> getRecentMessages(Long userId, int limit) {
        Pageable pageable = PageRequest.of(0, limit, Sort.by("createdAt").descending());
        return messageRepository.findRecentMessagesByUser(userId, pageable).getContent()
                .stream()
                .map(this::convertToDto)
                .toList();
    }

    @Transactional
    @Override
    public void markMessageAsRead(Long messageId, Long readerId) {
        Message message = messageRepository.findById(messageId)
                .orElseThrow(() -> new ResourceNotFoundException("消息", messageId));

        if (!message.getReceiver().getId().equals(readerId)) {
            throw new ForbiddenException("无权标记此消息为已读");
        }

        message.setStatus("read");
        message.setReadAt(LocalDateTime.now());
        messageRepository.save(message);

        contactService.decrementUnreadCount(message.getSender().getId(), message.getReceiver().getId());
    }

    @Transactional
    @Override
    public void markAllMessagesAsRead(Long senderId, Long receiverId) {
        messageRepository.markMessagesAsRead(senderId, receiverId, LocalDateTime.now());
        contactService.resetUnreadCount(senderId, receiverId);
    }

    @Override
    public Long getUnreadMessageCount(Long senderId, Long receiverId) {
        return messageRepository.countUnreadMessages(senderId, receiverId);
    }

    @Override
    public User getMessageSender(Long messageId) {
        Message message = messageRepository.findById(messageId).orElse(null);
        return message != null ? message.getSender() : null;
    }

    private ChatMessageDto convertToDto(Message message) {
        ChatMessageDto dto = new ChatMessageDto();
        dto.setId(message.getId());
        dto.setSenderId(message.getSender().getId());
        dto.setSenderUsername(message.getSender().getUsername());
        dto.setSenderNickname(message.getSender().getNickname());
        dto.setSenderAvatar(message.getSender().getAvatarUrl());
        dto.setReceiverId(message.getReceiver().getId());
        dto.setReceiverUsername(message.getReceiver().getUsername());
        dto.setReceiverNickname(message.getReceiver().getNickname());
        dto.setReceiverAvatar(message.getReceiver().getAvatarUrl());
        dto.setContent(message.getContent());
        dto.setMessageType(message.getMessageType());
        dto.setStatus(message.getStatus());
        dto.setCreatedAt(message.getCreatedAt());
        dto.setReadAt(message.getReadAt());
        return dto;
    }
}
