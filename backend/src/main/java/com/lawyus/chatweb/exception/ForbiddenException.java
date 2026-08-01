package com.lawyus.chatweb.exception;

public class ForbiddenException extends BusinessException {
    
    public ForbiddenException(String message) {
        super("FORBIDDEN", message);
    }
    
    public ForbiddenException() {
        super("FORBIDDEN", "禁止访问");
    }
}
