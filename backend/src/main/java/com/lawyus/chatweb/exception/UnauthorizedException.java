package com.lawyus.chatweb.exception;

public class UnauthorizedException extends BusinessException {
    
    public UnauthorizedException(String message) {
        super("UNAUTHORIZED", message);
    }
    
    public UnauthorizedException() {
        super("UNAUTHORIZED", "未授权访问");
    }
}
