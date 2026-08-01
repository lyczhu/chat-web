package com.lawyus.chatweb.exception;

public class InvalidCaptchaException extends BusinessException {
    
    public InvalidCaptchaException(String message) {
        super("INVALID_CAPTCHA", message);
    }
    
    public InvalidCaptchaException() {
        super("INVALID_CAPTCHA", "验证码错误或已过期");
    }
}
