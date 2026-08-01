package com.lawyus.chatweb.websocket;

import java.security.Principal;
import java.time.LocalDateTime;

import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;

import com.lawyus.chatweb.entity.User;
import com.lawyus.chatweb.service.IChatMessagingService;
import com.lawyus.chatweb.service.IUserService;
import com.lawyus.chatweb.service.dto.ChatSendResult;

/**
 * WebSocket 消息处理器
 * <p>
 * 仅负责协议转换与消息推送，业务逻辑下沉至 {@link IChatMessagingService}。
 */
@Controller
public class WebSocketController {

    private final SimpMessagingTemplate messagingTemplate;
    private final IChatMessagingService chatMessagingService;
    private final IUserService userService;

    public WebSocketController(
            SimpMessagingTemplate messagingTemplate,
            IChatMessagingService chatMessagingService,
            IUserService userService) {
        this.messagingTemplate = messagingTemplate;
        this.chatMessagingService = chatMessagingService;
        this.userService = userService;
    }

    @MessageMapping("/chat.send")
    public void sendMessage(@Payload ChatMessage chatMessage, Principal principal) {
        if (chatMessage.getReceiverId() == null) {
            sendError(principal, "接收者不能为空");
            return;
        }
        try {
            ChatSendResult result = chatMessagingService.sendChatMessage(
                    principal.getName(),
                    chatMessage.getReceiverId(),
                    chatMessage.getContent()
            );

            // 推送聊天消息给接收者
            chatMessage.setSenderId(result.getSenderId());
            chatMessage.setMessageId(result.getMessageId().toString());
            chatMessage.setStatus("delivered");
            chatMessage.setTimestamp(result.getTimestamp());
            messagingTemplate.convertAndSendToUser(
                    result.getReceiverUsername(), "/queue/messages", chatMessage);

            // 回执给发送者
            ChatMessage receipt = new ChatMessage();
            receipt.setType(ChatMessage.MessageType.READ);
            receipt.setMessageId(result.getMessageId().toString());
            receipt.setStatus("delivered");
            receipt.setTimestamp(result.getTimestamp());
            messagingTemplate.convertAndSendToUser(
                    result.getSenderUsername(), "/queue/receipts", receipt);
        } catch (Exception e) {
            sendError(principal, "发送消息失败: " + e.getMessage());
        }
    }

    @MessageMapping("/chat.read")
    public void markMessageAsRead(@Payload ChatMessage chatMessage, Principal principal) {
        if (chatMessage.getMessageId() == null) {
            sendError(principal, "消息ID不能为空");
            return;
        }
        try {
            String senderUsername = chatMessagingService.markMessageRead(
                    chatMessage.getMessageId(), principal.getName());

            if (senderUsername != null) {
                ChatMessage readReceipt = new ChatMessage();
                readReceipt.setType(ChatMessage.MessageType.READ);
                readReceipt.setMessageId(chatMessage.getMessageId());
                readReceipt.setStatus("read");
                readReceipt.setTimestamp(LocalDateTime.now());
                messagingTemplate.convertAndSendToUser(
                        senderUsername, "/queue/receipts", readReceipt);
            }
        } catch (Exception e) {
            sendError(principal, "标记消息已读失败: " + e.getMessage());
        }
    }

    @MessageMapping("/chat.typing")
    public void sendTypingStatus(@Payload ChatMessage chatMessage, Principal principal) {
        if (chatMessage.getReceiverId() == null) {
            return;
        }
        User sender = userService.getUserByUsername(principal.getName());
        User receiver = userService.getUserById(chatMessage.getReceiverId());
        if (sender == null || receiver == null) {
            return;
        }

        chatMessage.setSenderId(sender.getId());
        chatMessage.setType(ChatMessage.MessageType.TYPING);
        chatMessage.setTimestamp(LocalDateTime.now());
        messagingTemplate.convertAndSendToUser(
                receiver.getUsername(), "/queue/typing", chatMessage);
    }

    @MessageMapping("/user.online")
    public void userOnline(Principal principal) {
        User user = userService.getUserByUsername(principal.getName());
        if (user == null) {
            return;
        }

        ChatMessage onlineMessage = new ChatMessage();
        onlineMessage.setType(ChatMessage.MessageType.JOIN);
        onlineMessage.setSenderId(user.getId());
        onlineMessage.setTimestamp(LocalDateTime.now());
        onlineMessage.setContent(user.getUsername() + " 已上线");
        messagingTemplate.convertAndSend("/topic/online", onlineMessage);
    }

    private void sendError(Principal principal, String errorMessage) {
        ChatMessage error = new ChatMessage();
        error.setType(ChatMessage.MessageType.ERROR);
        error.setContent(errorMessage);
        error.setTimestamp(LocalDateTime.now());
        messagingTemplate.convertAndSendToUser(
                principal.getName(), "/queue/errors", error);
    }
}
