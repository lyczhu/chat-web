package com.lawyus.chatweb.service.impl;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.UUID;

import com.lawyus.chatweb.security.CurrentUserProvider;
import com.lawyus.chatweb.service.IAuthService;
import com.lawyus.chatweb.service.IUserService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.lawyus.chatweb.dto.UserProfileDto;
import com.lawyus.chatweb.dto.auth.AuthResponse;
import com.lawyus.chatweb.entity.User;
import com.lawyus.chatweb.exception.ResourceNotFoundException;
import com.lawyus.chatweb.repository.UserRepository;

@Service
public class UserServiceImpl implements IUserService {

    private final UserRepository userRepository;
    private final IAuthService authService;
    private final CurrentUserProvider currentUserProvider;

    @Value("${app.upload.dir:uploads}")
    private String uploadDir;

    public UserServiceImpl(UserRepository userRepository, IAuthService authService,
            CurrentUserProvider currentUserProvider) {
        this.userRepository = userRepository;
        this.authService = authService;
        this.currentUserProvider = currentUserProvider;
    }

    @Override
    public AuthResponse.UserInfo updateUserProfileForCurrentUser(UserProfileDto profileDto) {
        Long currentUserId = currentUserProvider.getCurrentUserId();
        User updatedUser = updateUserProfile(currentUserId, profileDto);
        return authService.toUserInfo(updatedUser);
    }

    @Override
    public void changePasswordForCurrentUser(String oldPassword, String newPassword) {
        Long currentUserId = currentUserProvider.getCurrentUserId();
        authService.changePassword(currentUserId, oldPassword, newPassword);
    }

    @Override
    public String uploadUserAvatarForCurrentUser(MultipartFile file) throws IOException {
        Long currentUserId = currentUserProvider.getCurrentUserId();
        return uploadUserAvatar(currentUserId, file);
    }

    @Override
    public User getUserByUsername(String username) {
        return userRepository.findByUsername(username).orElse(null);
    }

    @Override
    public User getUserById(Long id) {
        return userRepository.findById(id).orElse(null);
    }

    @Override
    public User getUserByPhone(String phone) {
        return userRepository.findByPhone(phone).orElse(null);
    }

    @Override
    public User getUserByEmail(String email) {
        return userRepository.findByEmail(email).orElse(null);
    }

    @Transactional
    @Override
    public User updateUserProfile(Long userId, UserProfileDto profileDto) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("用户", userId));

        if (profileDto.getNickname() != null && !profileDto.getNickname().trim().isEmpty()) {
            user.setNickname(profileDto.getNickname().trim());
        }

        if (profileDto.getEmail() != null && !profileDto.getEmail().trim().isEmpty()) {
            user.setEmail(profileDto.getEmail().trim());
        }

        if (profileDto.getGender() != null) {
            user.setGender(profileDto.getGender());
        }

        if (profileDto.getBirthday() != null) {
            user.setBirthday(profileDto.getBirthday());
        }

        if (profileDto.getBio() != null) {
            user.setBio(profileDto.getBio());
        }

        if (profileDto.getEmail() != null && !profileDto.getEmail().trim().isEmpty()) {
            user.setEmail(profileDto.getEmail().trim());
        }

        if (profileDto.getAvatarUrl() != null && !profileDto.getAvatarUrl().trim().isEmpty()) {
            user.setAvatarUrl(profileDto.getAvatarUrl().trim());
        }

        user.setUpdatedAt(LocalDateTime.now());

        return userRepository.save(user);
    }

    @Transactional
    @Override
    public void updateLastLoginTime(Long userId) {
        User user = userRepository.findById(userId).orElse(null);
        if (user != null) {
            user.setLastLoginTime(LocalDateTime.now());
            userRepository.save(user);
        }
    }

    @Override
    public boolean isUsernameAvailable(String username) {
        return !userRepository.existsByUsername(username);
    }

    @Override
    public boolean isPhoneAvailable(String phone) {
        return !userRepository.existsByPhone(phone);
    }

    @Override
    public boolean isEmailAvailable(String email) {
        return !userRepository.existsByEmail(email);
    }

    @Transactional
    public User updateAvatar(Long userId, String avatarUrl) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("用户", userId));

        user.setAvatarUrl(avatarUrl);
        user.setUpdatedAt(LocalDateTime.now());

        return userRepository.save(user);
    }

    public String uploadAvatarFile(MultipartFile file) throws IOException {
        if (file.isEmpty()) {
            throw new IllegalArgumentException("请选择要上传的文件");
        }
        String contentType = file.getContentType();
        if (contentType == null || !contentType.startsWith("image/")) {
            throw new IllegalArgumentException("只能上传图片文件");
        }
        long maxSize = 2 * 1024 * 1024;
        if (file.getSize() > maxSize) {
            throw new IllegalArgumentException("图片大小不能超过2MB");
        }
        String originalFilename = file.getOriginalFilename();
        String extension = "";
        if (originalFilename != null && originalFilename.contains(".")) {
            extension = originalFilename.substring(originalFilename.lastIndexOf("."));
        }
        String filename = UUID.randomUUID().toString() + extension;

        Path uploadPath = Paths.get(uploadDir, "avatars");
        if (!Files.exists(uploadPath)) {
            Files.createDirectories(uploadPath);
        }

        Path filePath = uploadPath.resolve(filename);
        file.transferTo(filePath.toFile());

        return "/uploads/avatars/" + filename;
    }

    @Transactional
    @Override
    public String uploadUserAvatar(Long userId, MultipartFile file) throws IOException {
        String avatarUrl = uploadAvatarFile(file);
        updateAvatar(userId, avatarUrl);
        return avatarUrl;
    }

    @Override
    public AuthResponse.UserInfo toUserInfo(User user) {
        var userInfo = new AuthResponse.UserInfo();
        userInfo.setId(user.getId());
        userInfo.setUsername(user.getUsername());
        userInfo.setNickname(user.getNickname());
        userInfo.setPhone(user.getPhone());
        userInfo.setEmail(user.getEmail());
        userInfo.setAvatarUrl(user.getAvatarUrl());
        userInfo.setGender(user.getGender());
        userInfo.setBirthday(user.getBirthday());
        userInfo.setBio(user.getBio());
        return userInfo;
    }
}