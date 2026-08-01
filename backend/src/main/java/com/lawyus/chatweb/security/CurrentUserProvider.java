package com.lawyus.chatweb.security;

import com.lawyus.chatweb.entity.User;
import com.lawyus.chatweb.repository.UserRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/**
 * 当前用户上下文提供者
 * <p>
 * 统一从 SecurityContext 获取当前登录用户，供各业务服务依赖，
 * 避免业务服务耦合认证服务（IAuthService）。
 */
@Component
public class CurrentUserProvider {

    private final UserRepository userRepository;

    public CurrentUserProvider(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    /**
     * 获取当前登录用户，未登录时返回 null
     */
    public User getCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            return null;
        }
        String username = authentication.getName();
        return userRepository.findByUsername(username).orElse(null);
    }

    /**
     * 获取当前登录用户 ID，未登录时返回 null
     */
    public Long getCurrentUserId() {
        User user = getCurrentUser();
        return user != null ? user.getId() : null;
    }

    /**
     * 获取当前登录用户 ID，未登录时抛出异常
     */
    public Long requireCurrentUserId() {
        Long userId = getCurrentUserId();
        if (userId == null) {
            throw new com.lawyus.chatweb.exception.UnauthorizedException("用户未登录");
        }
        return userId;
    }
}
