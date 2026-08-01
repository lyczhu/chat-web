package com.lawyus.chatweb.service;

import java.io.IOException;

import org.springframework.web.multipart.MultipartFile;

import com.lawyus.chatweb.dto.UserProfileDto;
import com.lawyus.chatweb.dto.auth.AuthResponse;
import com.lawyus.chatweb.entity.User;

public interface IUserService {

    User getUserByUsername(String username);

    User getUserById(Long id);

    User getUserByPhone(String phone);

    User getUserByEmail(String email);

    User updateUserProfile(Long userId, UserProfileDto profileDto);

    void updateLastLoginTime(Long userId);

    boolean isUsernameAvailable(String username);

    boolean isPhoneAvailable(String phone);

    boolean isEmailAvailable(String email);

    User updateAvatar(Long userId, String avatarUrl);

    String uploadAvatarFile(MultipartFile file) throws IOException;

    String uploadUserAvatar(Long userId, MultipartFile file) throws IOException;

    AuthResponse.UserInfo toUserInfo(User user);

    AuthResponse.UserInfo updateUserProfileForCurrentUser(UserProfileDto profileDto);

    void changePasswordForCurrentUser(String oldPassword, String newPassword);

    String uploadUserAvatarForCurrentUser(MultipartFile file) throws IOException;
}