package com.wenyan.wenyanzhan.controller;

import com.wenyan.wenyanzhan.common.ApiResponse;
import com.wenyan.wenyanzhan.common.ApiResultCode;
import com.wenyan.wenyanzhan.common.BusinessException;
import com.wenyan.wenyanzhan.dto.request.LoginRequest;
import com.wenyan.wenyanzhan.dto.request.RegisterRequest;
import com.wenyan.wenyanzhan.dto.response.LoginResponse;
import com.wenyan.wenyanzhan.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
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
public class AuthController {

    private final AuthService authService;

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
     * 刷新令牌（占位骨架 · 双 Token 后续实现）
     * 前端：POST /auth/refresh
     */
    @PostMapping("/refresh")
    public ApiResponse<LoginResponse> refreshToken(@RequestBody(required = false) Map<String, Object> body) {
        // TODO: 双 Token 机制 + refresh_token 校验
        return ApiResponse.success(null, "refresh 接口占位，双 Token 后续实现");
    }

    /**
     * 注销（占位骨架 · 会话失效后续实现）
     * 前端：POST /auth/logout
     */
    @PostMapping("/logout")
    public ApiResponse<Void> logout() {
        // TODO: auth_sessions 失效 / Redis 清理
        return ApiResponse.success(null, "logout 成功");
    }

    /**
     * 修改密码（校验旧密码后更新哈希）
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
        return ApiResponse.success(null, "修改密码成功");
    }

    /** 从 JWT 过滤器写入的 request attribute 取当前用户ID */
    private Long currentUserId(HttpServletRequest req) {
        Object v = req.getAttribute("userId");
        if (v instanceof Long l) return l;
        if (v instanceof Integer i) return i.longValue();
        if (v instanceof Number n) return n.longValue();
        return null;
    }
}
