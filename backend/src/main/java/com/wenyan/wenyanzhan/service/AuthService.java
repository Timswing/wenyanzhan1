package com.wenyan.wenyanzhan.service;

import com.wenyan.wenyanzhan.dto.request.LoginRequest;
import com.wenyan.wenyanzhan.dto.request.RegisterRequest;
import com.wenyan.wenyanzhan.dto.response.LoginResponse;

/**
 * 认证服务：登录、注册、刷新令牌、注销、修改密码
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

    /**
     * 刷新令牌（轮换机制：吊销旧会话，签发新双令牌）
     *
     * @param refreshToken 刷新令牌
     * @return 新的登录响应（含新的 access_token 和 refresh_token）
     */
    LoginResponse refreshToken(String refreshToken);

    /**
     * 注销（吊销指定会话）
     *
     * @param userId 用户ID（用于日志/校验，可为 null）
     * @param sid    会话ID
     */
    void logout(Long userId, Long sid);
}
