package com.lawyus.chatweb.service.impl;

import java.time.LocalDateTime;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.lawyus.chatweb.entity.Message;
import com.lawyus.chatweb.entity.User;
import com.lawyus.chatweb.exception.ResourceNotFoundException;
import com.lawyus.chatweb.service.IChatMessagingService;
import com.lawyus.chatweb.service.IContactService;
import com.lawyus.chatweb.service.IMessageService;
import com.lawyus.chatweb.service.IUserService;
import com.lawyus.chatweb.service.dto.ChatSendResult;

/**
 * 聊天消息业务编排服务实现
 * <p>
 * 将消息落库、联系人最近消息更新、已读回执解析等业务逻辑集中于此，
 * 供 WebSocket Controller 等传输层复用。
 */
@Service
public class ChatMessagingServiceImpl implements IChatMessagingService {

    private final IMessageService messageService;
    private final IContactService contactService;
    private final IUserService userService;

    public ChatMessagingServiceImpl(
            IMessageService messageService,
            IContactService contactService,
            IUserService userService) {
        this.messageService = messageService;
        this.contactService = contactService;
        this.userService = userService;
    }

    @Transactional
    @Override
    public ChatSendResult sendChatMessage(String senderUsername, Long receiverId, String content) {
        User sender = userService.getUserByUsername(senderUsername);
        if (sender == null) {
            throw new ResourceNotFoundException("用户", senderUsername);
        }

        User receiver = userService.getUserById(receiverId);
        if (receiver == null) {
            throw new ResourceNotFoundException("接收者", receiverId);
        }

        LocalDateTime now = LocalDateTime.now();

        Message savedMessage = messageService.saveMessage(sender.getId(), receiver.getId(), content);

        contactService.updateContactLastMessage(sender.getId(), receiver.getId(), content, now);

        return new ChatSendResult(
                sender.getUsername(),
                receiver.getUsername(),
                savedMessage.getId(),
                sender.getId(),
                receiver.getId(),
                content,
                now
        );
    }

    @Transactional
    @Override
    public String markMessageRead(String messageId, String readerUsername) {
        if (messageId == null) {
            throw new IllegalArgumentException("消息ID不能为空");
        }

        User reader = userService.getUserByUsername(readerUsername);
        if (reader == null) {
            throw new ResourceNotFoundException("用户", readerUsername);
        }

        long id = Long.parseLong(messageId);

        messageService.markMessageAsRead(id, reader.getId());

        User sender = messageService.getMessageSender(id);
        return sender != null ? sender.getUsername() : null;
    }
}
