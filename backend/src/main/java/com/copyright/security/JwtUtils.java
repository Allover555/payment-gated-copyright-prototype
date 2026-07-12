package com.copyright.security;

import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import java.nio.charset.StandardCharsets;
import java.security.Key;
import java.util.Base64;
import java.util.Date;

@Slf4j
@Component
public class JwtUtils {

    /** HS256 推荐密钥强度（位） */
    private static final int RECOMMENDED_KEY_BITS = 256;

    @Value("${jwt.secret}")
    private String secret;

    @Value("${jwt.expiration}")
    private long expiration;

    private Key key;

    @PostConstruct
    public void init() {
        // 1) 优先尝试当作 Base64 编码字符串解析；失败则按原文 UTF-8 字节处理（向后兼容）
        byte[] keyBytes;
        try {
            keyBytes = Base64.getDecoder().decode(secret);
            if (keyBytes.length * 8 < RECOMMENDED_KEY_BITS) {
                // base64 解码长度不足，fallback 到原文字节
                keyBytes = secret.getBytes(StandardCharsets.UTF_8);
            }
        } catch (IllegalArgumentException e) {
            keyBytes = secret.getBytes(StandardCharsets.UTF_8);
        }
        // 2) 强度校验：HS256 推荐 ≥ 256 位（32 字节）
        if (keyBytes.length * 8 < RECOMMENDED_KEY_BITS) {
            log.warn("[SECURITY] JWT secret 强度不足：当前 {} 位，推荐 ≥ {} 位。" +
                            "请通过环境变量 JWT_SECRET 配置一个 Base64 编码的 32 字节以上随机串。",
                    keyBytes.length * 8, RECOMMENDED_KEY_BITS);
        }
        this.key = Keys.hmacShaKeyFor(keyBytes);
    }

    public String generateToken(Long userId, String username, Integer role) {
        return Jwts.builder()
                .setSubject(String.valueOf(userId))
                .claim("username", username)
                .claim("role", role)
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + expiration))
                .signWith(key, SignatureAlgorithm.HS256)
                .compact();
    }

    public Claims parseToken(String token) {
        return Jwts.parserBuilder()
                .setSigningKey(key)
                .build()
                .parseClaimsJws(token)
                .getBody();
    }

    public boolean validateToken(String token) {
        try {
            parseToken(token);
            return true;
        } catch (JwtException e) {
            return false;
        }
    }

    public Long getUserId(String token) {
        return Long.valueOf(parseToken(token).getSubject());
    }

    public String getUsername(String token) {
        return parseToken(token).get("username", String.class);
    }

    public Integer getRole(String token) {
        return parseToken(token).get("role", Integer.class);
    }
}
