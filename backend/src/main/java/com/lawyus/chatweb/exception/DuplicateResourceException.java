package com.lawyus.chatweb.exception;

public class DuplicateResourceException extends BusinessException {
    
    public DuplicateResourceException(String resourceName, String fieldName, Object value) {
        super("DUPLICATE_RESOURCE", String.format("%s 的 %s 已存在: %s", resourceName, fieldName, value));
    }
    
    public DuplicateResourceException(String message) {
        super("DUPLICATE_RESOURCE", message);
    }
}
