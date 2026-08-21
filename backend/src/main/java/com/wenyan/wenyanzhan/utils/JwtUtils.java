package com.wenyan.wenyanzhan.utils;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

@Component
public class JwtUtils {

    @Value("${jwt.secret}")
    private String secret;

    @Value("${jwt.access-expiration:1800}")
    private Long accessExpiration;

    @Value("${jwt.refresh-expiration:604800}")
    private Long refreshExpiration;

    private SecretKey getKey() {
        if (secret == null || secret.length() < 32) {
            throw new IllegalStateException("JWT secret must be at least 32 characters");
        }
        return Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    public String generateToken(Long userId, Integer role) {
        return generateToken(userId, role, null, "access");
    }

    public String generateAccessToken(Long userId, Integer role, Long sid) {
        return generateToken(userId, role, sid, "access");
    }

    public String generateRefreshToken(Long userId, Integer role, Long sid) {
        return generateToken(userId, role, sid, "refresh");
    }

    private String generateToken(Long userId, Integer role, Long sid, String tokenType) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("userId", userId);
        claims.put("role", role);
        claims.put("tokenType", tokenType);
        if (sid != null) {
            claims.put("sid", sid);
        }
        long expSeconds = "access".equals(tokenType) ? accessExpiration : refreshExpiration;
        return Jwts.builder()
                .claims(claims)
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + expSeconds * 1000))
                .signWith(getKey())
                .compact();
    }

    public String getTokenType(Claims claims) {
        return claims.get("tokenType", String.class);
    }

    public Long getSid(Claims claims) {
        Object sid = claims.get("sid");
        if (sid instanceof Number) {
            return ((Number) sid).longValue();
        }
        return null;
    }

    public Long getUserId(Claims claims) {
        Object uid = claims.get("userId");
        if (uid instanceof Number) {
            return ((Number) uid).longValue();
        }
        return null;
    }

    public Integer getRole(Claims claims) {
        Object role = claims.get("role");
        if (role instanceof Integer) {
            return (Integer) role;
        }
        if (role instanceof Number) {
            return ((Number) role).intValue();
        }
        return null;
    }

    public Claims parseToken(String token) {
        return Jwts.parser()
                .verifyWith(getKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public boolean validateToken(String token) {
        try {
            parseToken(token);
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}
