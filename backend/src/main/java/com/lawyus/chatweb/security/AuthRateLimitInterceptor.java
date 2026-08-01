package com.lawyus.chatweb.security;

import com.lawyus.chatweb.security.RateLimiter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * 认证接口限流拦截器
 * <p>
 * 针对注册、验证码等接口按 "目标/IP" 维度限流，
 * 防止暴力破解与验证码轰炸。登录限流在 AuthService 中按 账号+IP 实现。
 */
@Component
public class AuthRateLimitInterceptor implements HandlerInterceptor {

    /** 注册：同一 IP 每小时最多 5 次 */
    private static final long REGISTER_MAX = 5;
    private static final long REGISTER_WINDOW = 3600;

    /** 验证码：同一目标 60 秒最多 1 次，每日最多 10 次 */
    private static final long CAPTCHA_PER_MIN_MAX = 1;
    private static final long CAPTCHA_PER_MIN_WINDOW = 60;
    private static final long CAPTCHA_DAILY_MAX = 10;
    private static final long CAPTCHA_DAILY_WINDOW = 86400;

    /** 密码重置相关：同一邮箱 60 秒最多 1 次，每日最多 5 次 */
    private static final long RESET_PER_MIN_MAX = 1;
    private static final long RESET_PER_MIN_WINDOW = 60;
    private static final long RESET_DAILY_MAX = 5;
    private static final long RESET_DAILY_WINDOW = 86400;

    private final RateLimiter rateLimiter;

    public AuthRateLimitInterceptor(RateLimiter rateLimiter) {
        this.rateLimiter = rateLimiter;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        String path = request.getRequestURI();
        String ip = getClientIp(request);

        if (path.endsWith("/api/auth/register")) {
            String key = "rl:register:" + ip;
            rateLimiter.checkLimit(key, REGISTER_MAX, REGISTER_WINDOW);
        } else if (path.endsWith("/api/auth/captcha")) {
            String target = request.getParameter("target");
            if (target != null) {
                rateLimiter.checkLimit("rl:captcha:min:" + target + ":" + ip,
                        CAPTCHA_PER_MIN_MAX, CAPTCHA_PER_MIN_WINDOW);
                rateLimiter.checkLimit("rl:captcha:day:" + target,
                        CAPTCHA_DAILY_MAX, CAPTCHA_DAILY_WINDOW);
            }
        } else if (path.endsWith("/api/auth/send-reset-code")) {
            // 邮箱在请求体中，拦截器阶段无法读取（body 已被消费），改用 IP 维度
            rateLimiter.checkLimit("rl:reset:min:" + ip, RESET_PER_MIN_MAX, RESET_PER_MIN_WINDOW);
            rateLimiter.checkLimit("rl:reset:day:" + ip, RESET_DAILY_MAX, RESET_DAILY_WINDOW);
        }

        return true;
    }

    private String getClientIp(HttpServletRequest request) {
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
