package com.lawyus.chatweb.controller;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.lawyus.chatweb.dto.ApiResponse;
import com.lawyus.chatweb.dto.ChangePasswordRequest;
import com.lawyus.chatweb.dto.UserProfileDto;
import com.lawyus.chatweb.dto.auth.AuthResponse;
import com.lawyus.chatweb.entity.User;
import com.lawyus.chatweb.exception.ResourceNotFoundException;
import com.lawyus.chatweb.service.IUserService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/user")
public class UserProfileController {

    private final IUserService userService;

    public UserProfileController(IUserService userService) {
        this.userService = userService;
    }

    @GetMapping("/{userId}")
    public ApiResponse<AuthResponse.UserInfo> getUserProfile(@PathVariable Long userId) {
        User user = userService.getUserById(userId);
        if (user == null) {
            throw new ResourceNotFoundException("用户", userId);
        }
        AuthResponse.UserInfo userInfo = userService.toUserInfo(user);
        return ApiResponse.success(userInfo);
    }

    @PutMapping("/profile")
    public ApiResponse<AuthResponse.UserInfo> updateProfile(@Valid @RequestBody UserProfileDto profileDto) {
        AuthResponse.UserInfo updatedUser = userService.updateUserProfileForCurrentUser(profileDto);
        return ApiResponse.success("资料更新成功", updatedUser);
    }

    @GetMapping("/check-username")
    public ApiResponse<Boolean> checkUsername(@RequestParam String username) {
        boolean available = userService.isUsernameAvailable(username);
        return ApiResponse.success(available);
    }

    @GetMapping("/check-phone")
    public ApiResponse<Boolean> checkPhone(@RequestParam String phone) {
        boolean available = userService.isPhoneAvailable(phone);
        return ApiResponse.success(available);
    }

    @GetMapping("/check-email")
    public ApiResponse<Boolean> checkEmail(@RequestParam String email) {
        boolean available = userService.isEmailAvailable(email);
        return ApiResponse.success(available);
    }

    @PutMapping("/password")
    public ApiResponse<Void> changePassword(@Valid @RequestBody ChangePasswordRequest request) {
        userService.changePasswordForCurrentUser(request.getOldPassword(), request.getNewPassword());
        return ApiResponse.success("密码修改成功", null);
    }

    @PostMapping("/avatar")
    public ApiResponse<Map<String, String>> uploadAvatar(@RequestParam("file") MultipartFile file) throws IOException {
        String avatarUrl = userService.uploadUserAvatarForCurrentUser(file);
        Map<String, String> result = new HashMap<>();
        result.put("avatarUrl", avatarUrl);
        return ApiResponse.success("头像上传成功", result);
    }
}
