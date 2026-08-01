package com.lawyus.chatweb.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.lawyus.chatweb.dto.ApiResponse;
import com.lawyus.chatweb.service.IChatService;

@RestController
@RequestMapping("/api/chat")
public class ChatController {

    private final IChatService chatService;

    public ChatController(IChatService chatService) {
        this.chatService = chatService;
    }

    @GetMapping("/users/{userId}/online-status")
    public ApiResponse<Boolean> getUserOnlineStatus(@PathVariable Long userId) {
        boolean isOnline = chatService.isUserOnline(userId);
        return ApiResponse.success(isOnline);
    }
}
