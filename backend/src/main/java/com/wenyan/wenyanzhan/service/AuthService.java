package com.wenyan.wenyanzhan.service;

import com.wenyan.wenyanzhan.dto.request.LoginRequest;
import com.wenyan.wenyanzhan.dto.request.RegisterRequest;
import com.wenyan.wenyanzhan.dto.response.LoginResponse;

/**
 * 认证服务：登录、注册
 */
public interface AuthService {

    /**
     * 登录
     *
     * @param request 登录请求（学号 + 密码）
     * @return 登录响应（含 JWT token）
     */
    LoginResponse login(LoginRequest request);

    /**
     * 注册
     *
     * @param request 注册请求
     * @return 用户ID
     */
    Long register(RegisterRequest request);

    /**
     * 修改密码（校验旧密码后更新哈希）
     *
     * @param userId      当前用户ID
     * @param oldPassword 旧密码
     * @param newPassword 新密码（>=6位）
     */
    void changePassword(Long userId, String oldPassword, String newPassword);
}
