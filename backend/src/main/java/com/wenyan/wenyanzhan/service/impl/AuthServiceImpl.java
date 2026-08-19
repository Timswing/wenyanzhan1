package com.wenyan.wenyanzhan.service.impl;

import com.wenyan.wenyanzhan.common.BusinessException;
import com.wenyan.wenyanzhan.common.ResultCode;
import com.wenyan.wenyanzhan.dto.request.LoginRequest;
import com.wenyan.wenyanzhan.dto.request.RegisterRequest;
import com.wenyan.wenyanzhan.dto.response.LoginResponse;
import com.wenyan.wenyanzhan.entity.Users;
import com.wenyan.wenyanzhan.service.AuthService;
import com.wenyan.wenyanzhan.service.UsersService;
import com.wenyan.wenyanzhan.utils.JwtUtils;
import com.wenyan.wenyanzhan.utils.PasswordUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/**
 * 认证服务实现：登录校验密码并签发 JWT，注册加密密码并创建用户
 */
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final UsersService usersService;
    private final PasswordUtils passwordUtils;
    private final JwtUtils jwtUtils;

    @Override
    public LoginResponse login(LoginRequest request) {
        Users user = usersService.selectByStudentNumber(request.getStudentNumber());
        if (user == null) {
            throw new BusinessException(ResultCode.UNAUTHORIZED.getCode(), "学号不存在");
        }
        if (!passwordUtils.matches(request.getPassword(), user.getPasswordHash())) {
            throw new BusinessException(ResultCode.UNAUTHORIZED.getCode(), "学号或密码错误");
        }
        String token = jwtUtils.generateToken(user.getId(), user.getRole());
        LoginResponse response = new LoginResponse();
        response.setToken(token);
        response.setUserId(user.getId());
        response.setRole(user.getRole());
        response.setStudentName(user.getStudentName());
        return response;
    }

    @Override
    public Long register(RegisterRequest request) {
        // 校验学号唯一
        if (usersService.selectByStudentNumber(request.getStudentNumber()) != null) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "该学号已注册");
        }
        Users user = new Users();
        user.setStudentNumber(request.getStudentNumber());
        user.setStudentName(request.getStudentName());
        user.setPasswordHash(passwordUtils.encode(request.getPassword()));
        user.setRole(request.getRole() != null ? request.getRole() : 1);
        user.setRequestId("reg-" + System.currentTimeMillis()); // request_id 列无默认值，显式赋值
        user.setCreatedAt(LocalDateTime.now());
        user.setUpdatedAt(LocalDateTime.now());
        usersService.save(user);
        return user.getId();
    }

    @Override
    public void changePassword(Long userId, String oldPassword, String newPassword) {
        if (oldPassword == null || oldPassword.isBlank() || newPassword == null || newPassword.length() < 6) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "密码不能为空且新密码至少 6 位");
        }
        Users user = usersService.getById(userId);
        if (user == null) {
            throw new BusinessException(ResultCode.UNAUTHORIZED.getCode(), "用户不存在");
        }
        if (!passwordUtils.matches(oldPassword, user.getPasswordHash())) {
            throw new BusinessException(ResultCode.UNAUTHORIZED.getCode(), "旧密码错误");
        }
        Users update = new Users();
        update.setId(userId);
        update.setPasswordHash(passwordUtils.encode(newPassword));
        update.setUpdatedAt(LocalDateTime.now());
        usersService.updateById(update);
    }
}
