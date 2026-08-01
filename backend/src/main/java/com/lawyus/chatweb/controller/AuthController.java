package com.lawyus.chatweb.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.lawyus.chatweb.dto.ApiResponse;
import com.lawyus.chatweb.dto.auth.AuthResponse;
import com.lawyus.chatweb.dto.auth.LoginRequest;
import com.lawyus.chatweb.dto.auth.RegisterRequest;
import com.lawyus.chatweb.dto.auth.ResetPasswordRequest;
import com.lawyus.chatweb.dto.auth.SendResetCodeRequest;
import com.lawyus.chatweb.dto.auth.VerifyResetCodeRequest;
import com.lawyus.chatweb.dto.auth.VerifyResetCodeResponse;
import com.lawyus.chatweb.service.IAuthService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final IAuthService authService;

    public AuthController(IAuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public ApiResponse<AuthResponse> login(@Valid @RequestBody LoginRequest loginRequest) {
        AuthResponse response = authService.login(loginRequest);
        return ApiResponse.success("登录成功", response);
    }

    @PostMapping("/register")
    public ApiResponse<AuthResponse> register(@Valid @RequestBody RegisterRequest registerRequest) {
        AuthResponse response = authService.register(registerRequest);
        return ApiResponse.success("注册成功", response);
    }

    @PostMapping("/captcha")
    public ApiResponse<Void> sendCaptcha(
            @RequestParam String target,
            @RequestParam String type) {
        authService.sendCaptcha(target, type);
        return ApiResponse.success("验证码发送成功", null);
    }

    @PostMapping("/send-reset-code")
    public ApiResponse<Void> sendResetPasswordCode(
            @RequestBody SendResetCodeRequest request) {
        authService.sendResetPasswordCode(request.getEmail());
        return ApiResponse.success("验证码发送成功", null);
    }

    @PostMapping("/verify-reset-code")
    public ApiResponse<VerifyResetCodeResponse> verifyResetPasswordCode(
            @RequestBody VerifyResetCodeRequest request) {
        String token = authService.verifyResetPasswordCode(request.getEmail(), request.getCode());
        VerifyResetCodeResponse response = new VerifyResetCodeResponse(token);
        return ApiResponse.success("验证码验证成功", response);
    }

    @PostMapping("/reset-password")
    public ApiResponse<Void> resetPassword(
            @Valid @RequestBody ResetPasswordRequest request) {
        authService.resetPasswordWithCode(request.getEmail(), request.getCode(), request.getNewPassword());
        return ApiResponse.success("密码重置成功", null);
    }

    @PostMapping("/logout")
    public ApiResponse<Void> logout() {
        return ApiResponse.success("退出成功", null);
    }

    @GetMapping("/me")
    public ApiResponse<AuthResponse.UserInfo> getCurrentUser() {
        AuthResponse.UserInfo userInfo = authService.getCurrentUserInfo();
        return ApiResponse.success(userInfo);
    }
}