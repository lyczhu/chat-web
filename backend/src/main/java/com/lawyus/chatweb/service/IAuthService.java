package com.lawyus.chatweb.service;

import com.lawyus.chatweb.dto.auth.AuthResponse;
import com.lawyus.chatweb.dto.auth.LoginRequest;
import com.lawyus.chatweb.dto.auth.RegisterRequest;
import com.lawyus.chatweb.entity.User;

public interface IAuthService {

    AuthResponse login(LoginRequest loginRequest);

    AuthResponse register(RegisterRequest registerRequest);

    void sendCaptcha(String target, String type);

    void resetPassword(String account, String captcha, String newPassword);

    User getCurrentUser();

    Long getCurrentUserId();

    AuthResponse.UserInfo getCurrentUserInfo();

    AuthResponse.UserInfo toUserInfo(User user);

    void sendResetPasswordCode(String email);

    String verifyResetPasswordCode(String email, String code);

    void resetPasswordWithCode(String email, String code, String newPassword);

    void changePassword(Long userId, String oldPassword, String newPassword);
}