package com.lawyus.chatweb.websocket;

import com.lawyus.chatweb.service.IChatService;
import com.lawyus.chatweb.service.IUserService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.messaging.SessionConnectedEvent;
import org.springframework.web.socket.messaging.SessionDisconnectEvent;
import org.springframework.web.socket.messaging.SessionSubscribeEvent;

import java.security.Principal;

/**
 * WebSocket事件监听器
 * 监听WebSocket连接、断开、订阅等事件
 */
@Component
public class WebSocketEventListener {
    
    private static final Logger logger = LoggerFactory.getLogger(WebSocketEventListener.class);
    
    private final IChatService chatService;
    private final IUserService userService;
    
    public WebSocketEventListener(IChatService chatService, IUserService userService) {
        this.chatService = chatService;
        this.userService = userService;
    }
    
    /**
     * 处理WebSocket连接事件
     * @param event 会话连接事件
     */
    @EventListener
    public void handleWebSocketConnectListener(SessionConnectedEvent event) {
        StompHeaderAccessor headerAccessor = StompHeaderAccessor.wrap(event.getMessage());
        Principal principal = headerAccessor.getUser();
        
        if (principal != null) {
            String username = principal.getName();
            var user = userService.getUserByUsername(username);
            
            if (user != null) {
                String sessionId = headerAccessor.getSessionId();
                
                // 设置用户在线状态
                chatService.setUserOnline(user.getId(), sessionId);
                
                // 更新最后登录时间
                userService.updateLastLoginTime(user.getId());
                
                logger.info("用户连接: {} (ID: {}, Session: {})", username, user.getId(), sessionId);
            }
        }
    }
    
    /**
     * 处理WebSocket断开连接事件
     */
    @EventListener
    public void handleWebSocketDisconnectListener(SessionDisconnectEvent event) {
        StompHeaderAccessor headerAccessor = StompHeaderAccessor.wrap(event.getMessage());
        Principal principal = headerAccessor.getUser();
        
        if (principal != null) {
            String username = principal.getName();
            var user = userService.getUserByUsername(username);
            
            if (user != null) {
                // 移除用户在线状态
                chatService.removeUserOnline(user.getId());
                
                logger.info("用户断开连接: {} (ID: {})", username, user.getId());
            }
        }
    }
    
    /**
     * 处理WebSocket订阅事件
     */
    @EventListener
    public void handleWebSocketSubscribeListener(SessionSubscribeEvent event) {
        SimpMessageHeaderAccessor headerAccessor = SimpMessageHeaderAccessor.wrap(event.getMessage());
        Principal principal = headerAccessor.getUser();
        String destination = headerAccessor.getDestination();
        
        if (principal != null && destination != null) {
            String username = principal.getName();
            var user = userService.getUserByUsername(username);
            
            if (user != null) {
                logger.debug("用户订阅: {} (ID: {}) 订阅了 {}", username, user.getId(), destination);
                
                // 可以根据不同的目的地进行特定处理
                if (destination.startsWith("/user/queue/messages")) {
                    logger.info("用户 {} 订阅了消息队列", username);
                } else if (destination.startsWith("/topic/")) {
                    logger.info("用户 {} 订阅了主题: {}", username, destination);
                }
            }
        }
    }
}