package com.lawyus.chatweb.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.lawyus.chatweb.dto.ApiResponse;
import com.lawyus.chatweb.dto.ChatMessageDto;
import com.lawyus.chatweb.service.IMessageService;

@RestController
@RequestMapping("/api/chat/messages")
public class MessageController {

    private final IMessageService messageService;

    public MessageController(IMessageService messageService) {
        this.messageService = messageService;
    }

    @GetMapping
    public ApiResponse<List<ChatMessageDto>> getMessageHistory(
            @RequestParam Long contactUserId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        if (size > 100) {
            size = 100;
        }
        List<ChatMessageDto> messages = messageService.getMessageHistoryForCurrentUser(contactUserId, page, size);
        messageService.markAllMessagesAsRead(contactUserId, messageService.getCurrentUserId());
        return ApiResponse.success(messages);
    }

    @GetMapping("/recent")
    public ApiResponse<List<ChatMessageDto>> getRecentMessages(
            @RequestParam(defaultValue = "20") int limit) {
        List<ChatMessageDto> messages = messageService.getRecentMessagesForCurrentUser(limit);
        return ApiResponse.success(messages);
    }

    @GetMapping("/unread-count")
    public ApiResponse<Long> getUnreadMessageCount(@RequestParam Long contactUserId) {
        Long count = messageService.getUnreadMessageCountForCurrentUser(contactUserId);
        return ApiResponse.success(count);
    }

    @PostMapping("/mark-read")
    public ApiResponse<Void> markMessagesAsRead(@RequestParam Long contactUserId) {
        messageService.markMessagesAsReadForCurrentUser(contactUserId);
        return ApiResponse.success("消息已标记为已读", null);
    }
}
