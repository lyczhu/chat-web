package com.lawyus.chatweb.service.impl;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.lawyus.chatweb.service.IChatService;
import com.lawyus.chatweb.service.IRedisService;

/**
 * 聊天/在线状态领域服务
 * <p>
 * 封装用户在线状态的读写，并记录状态变更轨迹。
 * 上层（Controller、WebSocket 监听器）依赖本服务而非直接操作 Redis，
 * 便于后续扩展在线状态广播、心跳管理等能力。
 */
@Service
public class ChatServiceImpl implements IChatService {

    private static final Logger log = LoggerFactory.getLogger(ChatServiceImpl.class);

    private final IRedisService redisService;

    public ChatServiceImpl(IRedisService redisService) {
        this.redisService = redisService;
    }

    @Override
    public boolean isUserOnline(Long userId) {
        return redisService.isUserOnline(userId);
    }

    @Override
    public void setUserOnline(Long userId, String sessionId) {
        boolean wasOnline = redisService.isUserOnline(userId);
        redisService.setUserOnline(userId, sessionId);
        if (!wasOnline) {
            log.info("用户上线: userId={}, sessionId={}", userId, sessionId);
        }
    }

    @Override
    public void removeUserOnline(Long userId) {
        if (redisService.isUserOnline(userId)) {
            redisService.removeUserOnline(userId);
            log.info("用户下线: userId={}", userId);
        }
    }
}
