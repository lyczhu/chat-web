package com.lawyus.chatweb.exception;

public class ResourceNotFoundException extends BusinessException {
    
    public ResourceNotFoundException(String resourceName, Object resourceId) {
        super("RESOURCE_NOT_FOUND", String.format("%s 不存在: %s", resourceName, resourceId));
    }
    
    public ResourceNotFoundException(String message) {
        super("RESOURCE_NOT_FOUND", message);
    }
}
