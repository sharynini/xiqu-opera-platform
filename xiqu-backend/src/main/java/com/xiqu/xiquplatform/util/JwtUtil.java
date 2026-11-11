package com.xiqu.xiquplatform.util;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

/**
 * JWT 工具类
 * 用于生成、解析和验证 JWT Token
 */
@Component
public class JwtUtil {

    /**
     * HMAC-SHA256 要求密钥至少 256 位（32 字节）
     */
    private static final int MIN_SECRET_BYTES = 32;

    @Value("${jwt.secret}")
    private String secret;

    /** access token 过期毫秒数，默认 2 小时 */
    @Value("${jwt.access-expiration:7200000}")
    private Long accessExpiration;

    /** refresh token 过期毫秒数，默认 7 天 */
    @Value("${jwt.refresh-expiration:604800000}")
    private Long refreshExpiration;

    /**
     * 启动时校验密钥配置，缺失或过短时快速失败，避免运行期安全隐患
     */
    @PostConstruct
    public void validateSecret() {
        if (!StringUtils.hasText(secret)) {
            throw new IllegalStateException(
                    "JWT 密钥未配置，请通过环境变量 JWT_SECRET 注入（至少 32 字节随机字符串）");
        }
        if (secret.getBytes(StandardCharsets.UTF_8).length < MIN_SECRET_BYTES) {
            throw new IllegalStateException(
                    "JWT 密钥长度不足 " + MIN_SECRET_BYTES + " 字节，请使用更强的随机密钥");
        }
    }

    /**
     * 获取密钥
     */
    private SecretKey getSigningKey() {
        byte[] keyBytes = secret.getBytes(StandardCharsets.UTF_8);
        return Keys.hmacShaKeyFor(keyBytes);
    }

    /**
     * 生成 JWT Token（access token，2 小时有效）
     *
     * @param userId   用户ID
     * @param username 用户名
     * @param role     角色（user/admin）
     * @return access JWT Token
     */
    public String generateToken(Long userId, String username, String role) {
        return generateAccessToken(userId, username, role);
    }

    /**
     * 生成 access token（默认 2 小时）
     */
    public String generateAccessToken(Long userId, String username, String role) {
        Map<String, Object> claims = buildClaims(userId, username, role);
        claims.put("type", "access");
        return buildJwt(claims, accessExpiration);
    }

    /**
     * 生成 refresh token（默认 7 天），需单独校验 type
     */
    public String generateRefreshToken(Long userId, String username, String role) {
        Map<String, Object> claims = buildClaims(userId, username, role);
        claims.put("type", "refresh");
        return buildJwt(claims, refreshExpiration);
    }

    /**
     * 校验是否为 refresh token
     */
    public boolean isRefreshToken(String token) {
        try {
            Claims claims = parseToken(token);
            return "refresh".equals(claims.get("type", String.class));
        } catch (Exception e) {
            return false;
        }
    }

    private Map<String, Object> buildClaims(Long userId, String username, String role) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("userId", userId);
        claims.put("username", username);
        claims.put("role", role == null ? "user" : role);
        return claims;
    }

    private String buildJwt(Map<String, Object> claims, long ttlMillis) {
        long now = System.currentTimeMillis();
        return Jwts.builder()
                .claims(claims)
                .subject(String.valueOf(claims.get("userId")))
                .issuedAt(new Date(now))
                .expiration(new Date(now + ttlMillis))
                .signWith(getSigningKey())
                .compact();
    }

    /**
     * 解析 Token 获取 Claims
     *
     * @param token JWT Token
     * @return Claims 对象
     */
    public Claims parseToken(String token) {
        return Jwts.parser()
                .verifyWith(getSigningKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    /**
     * 从 Token 中提取用户ID
     *
     * @param token JWT Token
     * @return 用户ID
     */
    public Long getUserIdFromToken(String token) {
        Claims claims = parseToken(token);
        Object userId = claims.get("userId");
        if (userId instanceof Number) {
            return ((Number) userId).longValue();
        }
        if (userId != null) {
            return Long.parseLong(userId.toString());
        }
        throw new IllegalArgumentException("Token 中缺少 userId");
    }

    /**
     * 从 Token 中提取用户名
     *
     * @param token JWT Token
     * @return 用户名
     */
    public String getUsernameFromToken(String token) {
        Claims claims = parseToken(token);
        return claims.get("username", String.class);
    }

    /**
     * 从 Token 中提取角色
     *
     * @param token JWT Token
     * @return 角色，缺省为 user
     */
    public String getRoleFromToken(String token) {
        Claims claims = parseToken(token);
        String role = claims.get("role", String.class);
        return role == null ? "user" : role;
    }

    /**
     * 验证 Token 是否过期
     *
     * @param token JWT Token
     * @return true-未过期，false-已过期
     */
    public boolean isTokenExpired(String token) {
        Claims claims = parseToken(token);
        return claims.getExpiration().before(new Date());
    }

    /**
     * 验证 Token 是否有效
     *
     * @param token    JWT Token
     * @param username 用户名
     * @return true-有效，false-无效
     */
    public boolean validateToken(String token, String username) {
        String tokenUsername = getUsernameFromToken(token);
        return username.equals(tokenUsername) && !isTokenExpired(token);
    }
}
