package com.lawyus.chatweb.service;

public interface IChatService {

    boolean isUserOnline(Long userId);

    void setUserOnline(Long userId, String sessionId);

    void removeUserOnline(Long userId);
}