package com.lawyus.chatweb.service.impl;

import com.lawyus.chatweb.service.IRedisService;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

/**
 * Redis服务
 */
@Service
public class RedisServiceImpl implements IRedisService {
    
    private final RedisTemplate<String, Object> redisTemplate;
    
    public RedisServiceImpl(RedisTemplate<String, Object> redisTemplate) {
        this.redisTemplate = redisTemplate;
    }
    
    /**
     * 设置键值对
     */
    @Override
    public void set(String key, Object value) {
        redisTemplate.opsForValue().set(key, value);
    }
    
    /**
     * 设置键值对并设置过期时间
     */
    @Override
    public void set(String key, Object value, long timeout, TimeUnit unit) {
        redisTemplate.opsForValue().set(key, value, timeout, unit);
    }
    
    /**
     * 设置键值对并设置过期时间（秒）
     */
    @Override
    public void set(String key, Object value, long timeoutSeconds) {
        set(key, value, timeoutSeconds, TimeUnit.SECONDS);
    }
    
    /**
     * 获取值（返回Object）
     */
    @Override
    public Object getObject(String key) {
        return redisTemplate.opsForValue().get(key);
    }
    
    /**
     * 获取字符串值
     */
    @Override
    public String get(String key) {
        Object value = getObject(key);
        return value != null ? value.toString() : null;
    }
    
    /**
     * 获取字符串值（带默认值）
     */
    @Override
    public String get(String key, String defaultValue) {
        String value = get(key);
        return value != null ? value : defaultValue;
    }
    
    /**
     * 删除键
     */
    @Override
    public Boolean delete(String key) {
        return redisTemplate.delete(key);
    }
    
    /**
     * 检查键是否存在
     */
    @Override
    public Boolean hasKey(String key) {
        return redisTemplate.hasKey(key);
    }
    
    /**
     * 设置过期时间
     */
    @Override
    public Boolean expire(String key, long timeout, TimeUnit unit) {
        return redisTemplate.expire(key, timeout, unit);
    }
    
    /**
     * 设置过期时间（秒）
     */
    @Override
    public Boolean expire(String key, long timeoutSeconds) {
        return expire(key, timeoutSeconds, TimeUnit.SECONDS);
    }
    
    /**
     * 获取剩余过期时间
     */
    @Override
    public Long getExpire(String key, TimeUnit unit) {
        return redisTemplate.getExpire(key, unit);
    }
    
    /**
     * 获取剩余过期时间（秒）
     */
    @Override
    public Long getExpire(String key) {
        return getExpire(key, TimeUnit.SECONDS);
    }

    /**
     * 原子自增（key 不存在时从 0 开始）
     */
    @Override
    public Long increment(String key) {
        return redisTemplate.opsForValue().increment(key);
    }

    /**
     * 存储用户在线状态
     */
    @Override
    public void setUserOnline(Long userId, String sessionId) {
        String key = "user:online:" + userId;
        set(key, sessionId, 7, TimeUnit.DAYS); // 7天过期
    }
    
    /**
     * 获取用户在线状态
     */
    @Override
    public String getUserOnlineStatus(Long userId) {
        String key = "user:online:" + userId;
        return get(key);
    }
    
    /**
     * 移除用户在线状态
     */
    @Override
    public void removeUserOnline(Long userId) {
        String key = "user:online:" + userId;
        delete(key);
    }
    
    /**
     * 检查用户是否在线
     */
    @Override
    public boolean isUserOnline(Long userId) {
        return getUserOnlineStatus(userId) != null;
    }
    
    /**
     * 存储用户WebSocket会话ID
     */
    public void setUserSession(Long userId, String sessionId) {
        String key = "user:session:" + userId;
        set(key, sessionId, 1, TimeUnit.HOURS); // 1小时过期
    }
    
    /**
     * 获取用户WebSocket会话ID
     */
    public String getUserSession(Long userId) {
        String key = "user:session:" + userId;
        return get(key);
    }
    
    /**
     * 移除用户WebSocket会话ID
     */
    public void removeUserSession(Long userId) {
        String key = "user:session:" + userId;
        delete(key);
    }
}