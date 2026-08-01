package com.lawyus.chatweb.security;

import java.nio.charset.StandardCharsets;
import java.text.ParseException;
import java.time.Instant;
import java.util.Date;
import java.util.List;

import com.lawyus.chatweb.security.exception.BadJwtException;
import com.lawyus.chatweb.security.exception.JwtEncodingException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.JWSSigner;
import com.nimbusds.jose.JWSVerifier;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jose.crypto.MACVerifier;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;

/**
 * JWT工具类
 * 用于生成、验证和解析JWT令牌
 * 使用Nimbus JWT库实现
 */
@Component
public class JwtUtil {

    private static final String TOKEN_PREFIX = "Bearer ";

    @Value("${jwt.secret}")
    private String secret;
    
    @Value("${jwt.expiration}")
    private Long expiration;

    /**
     * 从 Authorization 请求头中提取 Bearer 令牌
     *
     * @param authHeader 形如 "Bearer xxx" 的请求头值
     * @return 令牌字符串；若格式不符则返回 null
     */
    public static String extractTokenFromHeader(String authHeader) {
        if (authHeader != null && authHeader.startsWith(TOKEN_PREFIX)) {
            return authHeader.substring(TOKEN_PREFIX.length()).trim();
        }
        return null;
    }
    
    /**
     * 从令牌中提取用户名
     */
    public String extractUsername(String token) {
        return extractClaim(token, JWTClaimsSet::getSubject);
    }
    
    /**
     * 从令牌中提取过期时间
     */
    public Date extractExpiration(String token) {
        return extractClaim(token, JWTClaimsSet::getExpirationTime);
    }

    /**
     * 验证令牌
     */
    public Boolean validateToken(String token) {
        return !isTokenExpired(token);
    }

    /**
     * 从令牌中提取指定类型的声明
     */
    public <T> T extractClaim(String token, JWTClaimsSetExtractor<T> claimsResolver) {
        final JWTClaimsSet claims = parseToken(token);
        return claimsResolver.extract(claims);
    }

    /**
     * 从令牌中提取所有声明
     */
    private JWTClaimsSet parseToken(String token) {
        try {
            SignedJWT signedJWT = SignedJWT.parse(token);
            JWSVerifier verifier = new MACVerifier(secret.getBytes(StandardCharsets.UTF_8));
            if (!signedJWT.verify(verifier)) {
                throw new BadJwtException("JWT Token 不符合规则");
            }
            return signedJWT.getJWTClaimsSet();
        } catch (JOSEException | ParseException e) {
            throw new BadJwtException("JWT Token 解析失败", e);
        }
    }

    /**
     * 检查令牌是否过期
     */
    private Boolean isTokenExpired(String token) {
        return extractExpiration(token).before(new Date());
    }

    /**
     * 为用户生成令牌
     */
    public String generateToken(UserDetails userDetails) {
        List<String> authorities = userDetails.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .toList();

        Instant instant = Instant.now();
        JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .subject(userDetails.getUsername())
                .issueTime(Date.from(instant))
                .expirationTime(Date.from(instant.plusMillis(expiration * 1000)))
                .claim("authorities", authorities)
                .build();

        return createToken(claims);
    }

    /**
     * 生成临时令牌（用于密码重置等短期操作）
     * @param username 用户名
     * @param expirationSeconds 过期时间（秒）
     * @return JWT令牌
     */
    public String generateTempToken(String username, long expirationSeconds) {
        JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .subject(username)
                .issueTime(new Date(System.currentTimeMillis()))
                .expirationTime(new Date(System.currentTimeMillis() + expirationSeconds * 1000))
                .build();

        return createToken(claims);
    }

    /**
     * 创建令牌
     */
    private String createToken(JWTClaimsSet claims) {
        try {
            JWSHeader header = new JWSHeader(JWSAlgorithm.HS256);
            SignedJWT signedJWT = new SignedJWT(header, claims);
            JWSSigner signer = new MACSigner(secret.getBytes(StandardCharsets.UTF_8));
            signedJWT.sign(signer);
            return signedJWT.serialize();
        } catch (JOSEException e) {
            throw new JwtEncodingException("JWT Token 创建失败", e);
        }
    }

    /**
     * 从令牌中提取权限列表
     */
    @SuppressWarnings("unchecked")
    public List<String> extractAuthorities(String token) {
        try {
            JWTClaimsSet claims = parseToken(token);
            Object authorities = claims.getClaim("authorities");
            if (authorities instanceof List) {
                return (List<String>) authorities;
            }
            return List.of();
        } catch (Exception e) {
            return List.of();
        }
    }

    @FunctionalInterface
    public interface JWTClaimsSetExtractor<T> {
        T extract(JWTClaimsSet claims);
    }
}
