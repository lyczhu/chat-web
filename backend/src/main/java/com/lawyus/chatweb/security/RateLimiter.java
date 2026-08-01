package com.lawyus.chatweb.security;

import java.util.concurrent.TimeUnit;

import org.springframework.stereotype.Component;

import com.lawyus.chatweb.exception.RateLimitException;
import com.lawyus.chatweb.service.IRedisService;

/**
 * 基于 Redis 的固定窗口限流器
 * <p>
 * 原理：以 key 作为计数器，在固定时间窗口内累加请求次数，
 * 首次请求时设置窗口过期时间，窗口到期后计数自动清零。
 */
@Component
public class RateLimiter {

    private final IRedisService redisService;

    public RateLimiter(IRedisService redisService) {
        this.redisService = redisService;
    }

    /**
     * 检查是否超过限流阈值，超过则抛出 {@link RateLimitException}
     *
     * @param key            限流键（已含业务前缀与标识）
     * @param maxRequests    窗口内允许的最大请求数
     * @param windowSeconds  窗口时长（秒）
     */
    public void checkLimit(String key, long maxRequests, long windowSeconds) {
        Long count = redisService.increment(key);
        if (count == null) {
            // Redis 异常时降级放行，避免阻断正常业务
            return;
        }
        // 首次命中时设置窗口过期时间
        if (count == 1L) {
            redisService.expire(key, windowSeconds, TimeUnit.SECONDS);
        }
        if (count > maxRequests) {
            Long ttl = redisService.getExpire(key, TimeUnit.SECONDS);
            long retryAfter = (ttl == null || ttl < 0) ? windowSeconds : ttl;
            throw new RateLimitException("操作过于频繁，请 " + retryAfter + " 秒后再试", retryAfter);
        }
    }
}
