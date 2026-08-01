package com.lawyus.chatweb.service.impl;

import java.security.SecureRandom;
import java.time.LocalDateTime;

import com.lawyus.chatweb.security.RateLimiter;
import com.lawyus.chatweb.service.IAuthService;
import com.lawyus.chatweb.service.IRedisService;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import jakarta.servlet.http.HttpServletRequest;

import com.lawyus.chatweb.dto.auth.AuthResponse;
import com.lawyus.chatweb.dto.auth.LoginRequest;
import com.lawyus.chatweb.dto.auth.RegisterRequest;
import com.lawyus.chatweb.entity.User;
import com.lawyus.chatweb.exception.DuplicateResourceException;
import com.lawyus.chatweb.exception.ForbiddenException;
import com.lawyus.chatweb.exception.InvalidCaptchaException;
import com.lawyus.chatweb.exception.ResourceNotFoundException;
import com.lawyus.chatweb.repository.UserRepository;
import com.lawyus.chatweb.security.JwtUtil;

import lombok.extern.slf4j.Slf4j;

/**
 * 认证服务
 */
@Service
@Slf4j
public class AuthServiceImpl implements IAuthService {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final AuthenticationManager authenticationManager;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final IRedisService redisService;
    private final RateLimiter rateLimiter;
    
    public AuthServiceImpl(
            AuthenticationManager authenticationManager,
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtUtil jwtUtil,
            IRedisService redisService,
            RateLimiter rateLimiter) {
        this.authenticationManager = authenticationManager;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
        this.redisService = redisService;
        this.rateLimiter = rateLimiter;
    }
    
    /**
     * 用户登录
     */
    @Override
    public AuthResponse login(LoginRequest loginRequest) {
        // 按 账号+IP 限流，防止暴力破解
        rateLimiter.checkLimit(
                "rl:login:" + loginRequest.getAccount() + ":" + getClientIp(),
                5, 60);

        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        loginRequest.getAccount(),
                        loginRequest.getPassword()
                )
        );

        SecurityContextHolder.getContext().setAuthentication(authentication);

        User user = userRepository.findByIdentifier(loginRequest.getAccount())
                .orElseThrow(() -> new ResourceNotFoundException("用户", loginRequest.getAccount()));

        user.setLastLoginTime(LocalDateTime.now());
        userRepository.save(user);

        UserDetails userDetails = (UserDetails) authentication.getPrincipal();
        String token = jwtUtil.generateToken(userDetails);

        AuthResponse response = new AuthResponse();
        response.setToken(token);
        response.setExpiresIn(jwtUtil.extractExpiration(token).getTime());
        response.setUser(toUserInfo(user));

        return response;
    }
    
    /**
     * 用户注册
     */
    @Transactional
    @Override
    public AuthResponse register(RegisterRequest registerRequest) {
        // 对用户名、手机号、邮箱进行trim处理
        String trimmedUsername = registerRequest.getUsername().trim();
        String trimmedPhone = registerRequest.getPhone() != null ? registerRequest.getPhone().trim() : null;
        String trimmedEmail = registerRequest.getEmail() != null ? registerRequest.getEmail().trim() : null;

        if (userRepository.existsByUsername(trimmedUsername)) {
            throw new DuplicateResourceException("用户", "用户名", trimmedUsername);
        }

        if (trimmedPhone != null && !trimmedPhone.isEmpty() 
                && userRepository.existsByPhone(trimmedPhone)) {
            throw new DuplicateResourceException("用户", "手机号", registerRequest.getPhone());
        }

        if (trimmedEmail != null && !trimmedEmail.isEmpty()
                && userRepository.existsByEmail(trimmedEmail)) {
            throw new DuplicateResourceException("用户", "邮箱", trimmedEmail);
        }

        if (registerRequest.getCaptcha() != null && !registerRequest.getCaptcha().isEmpty()) {
            String captchaKey = "register:" + (trimmedPhone != null ? trimmedPhone : trimmedEmail);
            String storedCaptcha = redisService.get(captchaKey);
            
            if (storedCaptcha == null || !storedCaptcha.equals(registerRequest.getCaptcha())) {
                throw new InvalidCaptchaException();
            }

            redisService.delete(captchaKey);
        }

        User user = new User();
        user.setUsername(trimmedUsername);
        user.setPassword(passwordEncoder.encode(registerRequest.getPassword()));
        user.setNickname(registerRequest.getNickname() != null && !registerRequest.getNickname().isEmpty() 
                ? registerRequest.getNickname() : registerRequest.getUsername());
        user.setPhone(trimmedPhone);
        user.setEmail(trimmedEmail);
        user.setStatus(1);
        
        userRepository.save(user);
        
        LoginRequest loginRequest = new LoginRequest();
        loginRequest.setAccount(registerRequest.getUsername());
        loginRequest.setPassword(registerRequest.getPassword());
        
        return login(loginRequest);
    }
    
    /**
     * 发送验证码
     */
    @Override
    public void sendCaptcha(String target, String type) {
        String captcha = generateSecureCaptcha();

        String key = type + ":" + target;
        redisService.set(key, captcha, 300);
        
        // 这里应该调用短信或邮件服务发送验证码
        // 实际项目中需要集成短信或邮件服务
        log.info("验证码已发送至 {}（有效期5分钟）", target);
    }
    
    /**
     * 忘记密码 - 重置密码
     */
    @Override
    @Transactional
    public void resetPassword(String account, String captcha, String newPassword) {
        String captchaKey = "reset-password:" + account;
        String storedCaptcha = redisService.get(captchaKey);
        
        if (storedCaptcha == null || !storedCaptcha.equals(captcha)) {
            throw new InvalidCaptchaException();
        }
        
        User user = userRepository.findByIdentifier(account)
                .orElseThrow(() -> new ResourceNotFoundException("用户", account));
        
        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);
        
        redisService.delete(captchaKey);
    }

    /**
     * 获取当前登录用户
     */
    @Override
    public User getCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            return null;
        }

        String username = authentication.getName();
        return userRepository.findByUsername(username).orElse(null);
    }

    /**
     * 获取当前登录用户ID
     */
    @Override
    public Long getCurrentUserId() {
        User user = getCurrentUser();
        return user != null ? user.getId() : null;
    }

    /**
     * 获取当前登录用户信息（VO）
     */
    @Override
    public AuthResponse.UserInfo getCurrentUserInfo() {
        User user = getCurrentUser();
        if (user == null) {
            throw new ResourceNotFoundException("用户", "当前用户");
        }
        return toUserInfo(user);
    }

    /**
     * User → UserInfo 转换
     */
    @Override
    public AuthResponse.UserInfo toUserInfo(User user) {
        AuthResponse.UserInfo userInfo = new AuthResponse.UserInfo();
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
    
    /**
     * 忘记密码 - 发送重置密码验证码
     */
    @Override
    public void sendResetPasswordCode(String email) {
        userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("邮箱", email));
        
        String captcha = generateSecureCaptcha();
        
        String key = "reset-password:" + email;
        redisService.set(key, captcha, 600);
        
        log.info("重置密码验证码已发送至 {}（有效期10分钟）", email);
    }

    /**
     * 忘记密码 - 验证重置密码验证码
     */
    @Override
    public String verifyResetPasswordCode(String email, String code) {
        String key = "reset-password:" + email;
        String storedCaptcha = redisService.get(key);
        
        if (storedCaptcha == null || !storedCaptcha.equals(code)) {
            throw new InvalidCaptchaException("重置密码验证码错误");
        }
        
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("用户", email));
        
        // 生成短期临时令牌返回前端（重置密码仍以验证码为准校验）
        return jwtUtil.generateTempToken(user.getUsername(), 300);
    }

    /**
     * 忘记密码 - 重置密码（带验证码流程）
     */
    @Transactional
    @Override
    public void resetPasswordWithCode(String email, String code, String newPassword) {
        String key = "reset-password:" + email;
        String storedCaptcha = redisService.get(key);
        
        if (storedCaptcha == null || !storedCaptcha.equals(code)) {
            throw new InvalidCaptchaException("重置密码验证码错误");
        }
        
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("用户", email));

        user.setPassword(passwordEncoder.encode(newPassword));
        user.setUpdatedAt(LocalDateTime.now());
        userRepository.save(user);
        
        redisService.delete(key);
    }
    
    @Transactional
    @Override
    public void changePassword(Long userId, String oldPassword, String newPassword) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("用户", userId));
        
        if (!passwordEncoder.matches(oldPassword, user.getPassword())) {
            throw new ForbiddenException("原密码错误");
        }
        
        user.setPassword(passwordEncoder.encode(newPassword));
        user.setUpdatedAt(LocalDateTime.now());
        userRepository.save(user);
    }

    /**
     * 生成 6 位数字验证码（密码学安全）
     */
    private String generateSecureCaptcha() {
        // 100000 ~ 999999
        return String.valueOf(100000 + SECURE_RANDOM.nextInt(900000));
    }

    /**
     * 获取当前请求的客户端 IP
     */
    private String getClientIp() {
        ServletRequestAttributes attrs =
                (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attrs == null) {
            return "unknown";
        }
        HttpServletRequest request = attrs.getRequest();
        String xff = request.getHeader("X-Forwarded-For");
        if (xff != null && !xff.isBlank() && !"unknown".equalsIgnoreCase(xff)) {
            return xff.split(",")[0].trim();
        }
        String realIp = request.getHeader("X-Real-IP");
        if (realIp != null && !realIp.isBlank() && !"unknown".equalsIgnoreCase(realIp)) {
            return realIp;
        }
        return request.getRemoteAddr();
    }
}