package com.lawyus.chatweb.security;

import java.util.Collections;
import java.util.concurrent.TimeUnit;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.lawyus.chatweb.entity.User;
import com.lawyus.chatweb.repository.UserRepository;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

/**
 * 自定义用户详情服务
 * 用于从数据库加载用户信息
 * <p>
 * 通过 Caffeine 本地缓存（TTL 5 分钟）降低 JWT 过滤器每请求查库的压力。
 * 被封禁用户最多在缓存过期后生效。
 */
@Service
public class CustomUserDetailsService implements UserDetailsService {

    private static final long CACHE_TTL_MINUTES = 5;
    private static final long CACHE_MAX_SIZE = 10_000;

    private final UserRepository userRepository;

    private final Cache<String, UserDetails> userDetailsCache = Caffeine.newBuilder()
            .expireAfterWrite(CACHE_TTL_MINUTES, TimeUnit.MINUTES)
            .maximumSize(CACHE_MAX_SIZE)
            .build();

    public CustomUserDetailsService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        UserDetails cached = userDetailsCache.getIfPresent(username);
        if (cached != null) {
            return copyOf(cached);
        }

        UserDetails userDetails = loadFromDatabase(username);
        // 缓存与返回值使用相互独立的副本：认证成功后 Spring Security 会对返回的
        // UserDetails 执行 eraseCredentials（password 置 null），若缓存同一实例，
        // 缓存中的密码会被清空，导致后续登录在缓存过期前一直失败
        userDetailsCache.put(username, copyOf(userDetails));
        return copyOf(userDetails);
    }

    private static UserDetails copyOf(UserDetails source) {
        return new org.springframework.security.core.userdetails.User(
                source.getUsername(),
                source.getPassword(),
                source.isEnabled(),
                source.isAccountNonExpired(),
                source.isCredentialsNonExpired(),
                source.isAccountNonLocked(),
                source.getAuthorities());
    }

    private UserDetails loadFromDatabase(String username) {
        // 根据用户名查找用户（可以是用户名、手机号或邮箱）
        User user = userRepository.findByUsernameOrPhoneOrEmail(username, username, username)
                .orElseThrow(() -> new UsernameNotFoundException("用户不存在: " + username));

        // 检查用户状态
        if (user.getStatus() != 1) {
            throw new UsernameNotFoundException("用户已被禁用: " + username);
        }

        // 创建Spring Security UserDetails对象
        return new org.springframework.security.core.userdetails.User(
                user.getUsername(),
                user.getPassword(),
                Collections.singletonList(new SimpleGrantedAuthority("ROLE_USER"))
        );
    }
}
