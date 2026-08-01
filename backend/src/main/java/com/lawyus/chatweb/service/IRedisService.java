package com.lawyus.chatweb.service;

import java.util.concurrent.TimeUnit;

public interface IRedisService {

    void set(String key, Object value);

    void set(String key, Object value, long timeout, TimeUnit unit);

    void set(String key, Object value, long timeoutSeconds);

    Object getObject(String key);

    String get(String key);

    String get(String key, String defaultValue);

    Boolean delete(String key);

    Boolean hasKey(String key);

    Boolean expire(String key, long timeout, TimeUnit unit);

    Boolean expire(String key, long timeoutSeconds);

    Long getExpire(String key, TimeUnit unit);

    Long getExpire(String key);

    /**
     * 原子自增（key 不存在时从 0 开始）
     */
    Long increment(String key);

    void setUserOnline(Long userId, String sessionId);

    String getUserOnlineStatus(Long userId);

    void removeUserOnline(Long userId);

    boolean isUserOnline(Long userId);
}