package com.wenyan.wenyanzhan.controller;

import com.wenyan.wenyanzhan.common.ApiResponse;
import com.wenyan.wenyanzhan.common.ApiResultCode;
import com.wenyan.wenyanzhan.common.BusinessException;
import com.wenyan.wenyanzhan.dto.request.LoginRequest;
import com.wenyan.wenyanzhan.dto.request.RegisterRequest;
import com.wenyan.wenyanzhan.dto.response.LoginResponse;
import com.wenyan.wenyanzhan.mapper.AuthSessionsMapper;
import com.wenyan.wenyanzhan.service.AuthService;
import com.wenyan.wenyanzhan.utils.JwtUtils;
import io.jsonwebtoken.Claims;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 认证控制器：登录/注册/刷新/注销/改密
 * 前缀：/api/auth（通过 @RequestMapping("/api/auth")）
 * 前端 API axios baseURL = "/api"，所以前端调 "/auth/xxx" 会变成 "/api/auth/xxx"
 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Slf4j
public class AuthController {

    private final AuthService authService;
    private final AuthSessionsMapper authSessionsMapper;
    private final JwtUtils jwtUtils;

    /**
     * 统一登录（学生 / 教师）
     * 前端：POST /auth/login
     */
    @PostMapping("/login")
    public ApiResponse<LoginResponse> login(@RequestBody LoginRequest request) {
        return ApiResponse.success(authService.login(request));
    }

    /**
     * 学生注册（含班级码）
     * 前端：POST /auth/student/register
     */
    @PostMapping("/student/register")
    public ApiResponse<Long> registerStudent(@RequestBody RegisterRequest request) {
        // TODO: 后续接入班级码有效性校验（class_code 是否存在/启用）
        return ApiResponse.success(authService.register(request));
    }

    /**
     * 刷新令牌（轮换机制：吊销旧会话，签发新双令牌）
     * 前端：POST /auth/refresh
     */
    @PostMapping("/refresh")
    public ApiResponse<LoginResponse> refreshToken(@RequestBody Map<String, String> body,
                                                    HttpServletRequest request) {
        String refreshToken = body.get("refresh_token");
        if (refreshToken == null || refreshToken.isBlank()) {
            throw new BusinessException(ApiResultCode.UNAUTHORIZED.getCode(), "refresh_token 不能为空");
        }
        return ApiResponse.success(authService.refreshToken(refreshToken));
    }

    /**
     * 注销（吊销当前会话）
     * 前端：POST /auth/logout
     */
    @PostMapping("/logout")
    public ApiResponse<Void> logout(HttpServletRequest request) {
        String token = extractToken(request);
        if (token != null) {
            try {
                Claims claims = jwtUtils.parseToken(token);
                Long sid = jwtUtils.getSid(claims);
                Long userId = jwtUtils.getUserId(claims);
                if (sid != null) {
                    authService.logout(userId, sid);
                }
            } catch (Exception e) {
                // 解析失败也返回成功（前端不关心，只做本地清理）
                log.warn("logout 解析 token 失败: {}", e.getMessage());
            }
        }
        return ApiResponse.success(null, "注销成功");
    }

    /**
     * 修改密码（校验旧密码后更新哈希，并吊销全部会话）
     * 前端：PUT /auth/password，body: { old_password, new_password }
     */
    @PutMapping("/password")
    public ApiResponse<Void> changePassword(@RequestBody Map<String, String> body,
                                            HttpServletRequest req) {
        Long userId = currentUserId(req);
        if (userId == null) {
            throw new BusinessException(ApiResultCode.UNAUTHORIZED);
        }
        authService.changePassword(userId, body.get("old_password"), body.get("new_password"));

        // 改密成功后吊销该用户全部会话
        authSessionsMapper.revokeAllByUserId(userId);

        return ApiResponse.success(null, "修改密码成功，请重新登录");
    }

    /** 从 JWT 过滤器写入的 request attribute 取当前用户ID */
    private Long currentUserId(HttpServletRequest req) {
        Object v = req.getAttribute("userId");
        if (v instanceof Long l) return l;
        if (v instanceof Integer i) return i.longValue();
        if (v instanceof Number n) return n.longValue();
        return null;
    }

    /** 从 Authorization 请求头提取 Bearer Token */
    private String extractToken(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            return header.substring(7);
        }
        return null;
    }
}
