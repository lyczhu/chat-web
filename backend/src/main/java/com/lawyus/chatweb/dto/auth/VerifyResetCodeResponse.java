package com.lawyus.chatweb.dto.auth;

/**
 * 验证重置密码验证码响应DTO
 */
public class VerifyResetCodeResponse {

    private String token;

    public VerifyResetCodeResponse() {
    }

    public VerifyResetCodeResponse(String token) {
        this.token = token;
    }

    public String getToken() {
        return token;
    }

    public void setToken(String token) {
        this.token = token;
    }
}