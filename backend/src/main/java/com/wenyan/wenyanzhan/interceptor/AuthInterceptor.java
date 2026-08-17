package com.wenyan.wenyanzhan.interceptor;

import com.wenyan.wenyanzhan.utils.JwtUtils;
import io.jsonwebtoken.Claims;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Slf4j
@Component
@RequiredArgsConstructor
public class AuthInterceptor implements HandlerInterceptor {

    private final JwtUtils jwtUtils;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        String token = request.getHeader("Authorization");
        if (token != null && token.startsWith("Bearer ")) {
            token = token.substring(7);
            try {
                Claims claims = jwtUtils.parseToken(token);
                Object uid = claims.get("userId");
                request.setAttribute("userId", uid instanceof Number ? ((Number) uid).longValue() : null);
                request.setAttribute("role", claims.get("role"));
                return true;
            } catch (Exception e) {
                log.warn("Token解析失败: {}", e.getMessage());
            }
        }
        response.setStatus(401);
        return false;
    }
}
