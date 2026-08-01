package com.lawyus.chatweb.exception;

public class ContactRequestPendingException extends BusinessException {
    
    public ContactRequestPendingException(String message) {
        super("CONTACT_REQUEST_PENDING", message);
    }
    
    public ContactRequestPendingException() {
        super("CONTACT_REQUEST_PENDING", "联系人请求已发送，等待对方确认");
    }
}
