package com.wenyan.wenyanzhan.interceptor;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.wenyan.wenyanzhan.common.ApiResponse;
import com.wenyan.wenyanzhan.entity.AuthSessions;
import com.wenyan.wenyanzhan.mapper.AuthSessionsMapper;
import com.wenyan.wenyanzhan.utils.JwtUtils;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.MalformedJwtException;
import io.jsonwebtoken.security.SignatureException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.io.IOException;

@Slf4j
@Component
@RequiredArgsConstructor
public class AuthInterceptor implements HandlerInterceptor {

    private final JwtUtils jwtUtils;
    private final ObjectMapper objectMapper;
    private final AuthSessionsMapper authSessionsMapper;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws IOException {
        String token = request.getHeader("Authorization");
        if (token == null || !token.startsWith("Bearer ")) {
            sendUnauthorizedResponse(request, response, "登录已过期或未登录");
            return false;
        }
        token = token.substring(7);
        try {
            Claims claims = jwtUtils.parseToken(token);

            // ====== 新增：会话有效性校验 ======
            Long sid = jwtUtils.getSid(claims);
            if (sid == null) {
                log.warn("Token中缺少sid");
                sendUnauthorizedResponse(request, response, "登录已过期，请重新登录");
                return false;
            }
            AuthSessions session = authSessionsMapper.findValidById(sid);
            if (session == null) {
                log.warn("会话无效或已吊销: sid={}", sid);
                sendUnauthorizedResponse(request, response, "登录已过期，请重新登录");
                return false;
            }
            // ====== 新增结束 ======

            Object uid = claims.get("userId");
            request.setAttribute("userId", uid instanceof Number ? ((Number) uid).longValue() : null);
            request.setAttribute("role", claims.get("role"));
            return true;
        } catch (ExpiredJwtException e) {
            log.warn("Token已过期: {}", e.getMessage());
            sendUnauthorizedResponse(request, response, "登录已过期，请重新登录");
        } catch (MalformedJwtException | SignatureException e) {
            log.warn("Token无效: {}", e.getMessage());
            sendUnauthorizedResponse(request, response, "令牌无效，请重新登录");
        } catch (Exception e) {
            log.warn("Token解析失败: {}", e.getMessage());
            sendUnauthorizedResponse(request, response, "登录已过期或未登录");
        }
        return false;
    }

    private void sendUnauthorizedResponse(HttpServletRequest request, HttpServletResponse response, String message) throws IOException {
        response.setStatus(401);
        response.setContentType("application/json;charset=UTF-8");
        // request_id 由 ApiResponse.error() 内部自动从 request 上下文获取（X-Request-Id 头或生成 UUID）
        ApiResponse<Void> body = ApiResponse.error(40003, message);
        String jsonString = objectMapper.writeValueAsString(body);
        response.getWriter().write(jsonString);
        response.getWriter().flush();
    }
}
