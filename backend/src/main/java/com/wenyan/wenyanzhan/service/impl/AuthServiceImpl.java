package com.wenyan.wenyanzhan.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.wenyan.wenyanzhan.common.ApiResultCode;
import com.wenyan.wenyanzhan.common.BusinessException;
import com.wenyan.wenyanzhan.common.ResultCode;
import com.wenyan.wenyanzhan.dto.request.LoginRequest;
import com.wenyan.wenyanzhan.dto.request.RegisterRequest;
import com.wenyan.wenyanzhan.dto.response.LoginResponse;
import com.wenyan.wenyanzhan.entity.AuthSessions;
import com.wenyan.wenyanzhan.entity.ClassMembers;
import com.wenyan.wenyanzhan.entity.Classes;
import com.wenyan.wenyanzhan.entity.Users;
import com.wenyan.wenyanzhan.mapper.AuthSessionsMapper;
import com.wenyan.wenyanzhan.mapper.ClassMembersMapper;
import com.wenyan.wenyanzhan.mapper.ClassesMapper;
import com.wenyan.wenyanzhan.service.AuthService;
import com.wenyan.wenyanzhan.service.UsersService;
import com.wenyan.wenyanzhan.utils.JwtUtils;
import com.wenyan.wenyanzhan.utils.PasswordUtils;
import io.jsonwebtoken.Claims;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * 认证服务实现：登录校验密码并签发 JWT，注册加密密码并创建用户
 */
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final UsersService usersService;
    private final PasswordUtils passwordUtils;
    private final JwtUtils jwtUtils;
    private final AuthSessionsMapper authSessionsMapper;
    private final ClassesMapper classesMapper;
    private final ClassMembersMapper classMembersMapper;

    @Override
    public LoginResponse login(LoginRequest request) {
        Users user = usersService.selectByStudentNumber(request.getStudentNumber());
        if (user == null) {
            throw new BusinessException(ResultCode.UNAUTHORIZED.getCode(), "学号不存在");
        }
        if (!passwordUtils.matches(request.getPassword(), user.getPasswordHash())) {
            throw new BusinessException(ResultCode.UNAUTHORIZED.getCode(), "学号或密码错误");
        }

        // 创建会话 + 签发双令牌 + 构造响应
        return createSessionAndIssueTokens(user);
    }

    @Override
    @Transactional
    public Long register(RegisterRequest request) {
        String classCode = request.getClassCode();
        String studentNumber = request.getStudentNumber();

        // 1. 校验学号唯一（全局）
        if (usersService.selectByStudentNumber(studentNumber) != null) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "该学号已注册");
        }

        // 2. 校验班级码
        if (classCode == null || classCode.isBlank()) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "班级码不能为空");
        }

        Classes clazz = classesMapper.selectOne(
            new LambdaQueryWrapper<Classes>()
                .eq(Classes::getClassCode, classCode)
        );
        if (clazz == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "班级码无效");
        }

        // 3. 检查班级状态
        if (clazz.getCodeStatus() == null || clazz.getCodeStatus() != 1) {
            String msg = clazz.getCodeStatus() == 2 ? "班级码已过期" : "班级码已停用";
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), msg);
        }

        // 4. 检查班级码过期时间
        if (clazz.getCodeExpiresAt() != null && clazz.getCodeExpiresAt().isBefore(LocalDateTime.now())) {
            // 顺手置为过期状态
            Classes update = new Classes();
            update.setId(clazz.getId());
            update.setCodeStatus(2);
            classesMapper.updateById(update);
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "班级码已过期");
        }

        // 5. 校验班内学号唯一（同班不能有重复学号）
        List<ClassMembers> existing = classMembersMapper.selectList(
            new LambdaQueryWrapper<ClassMembers>()
                .eq(ClassMembers::getClassId, clazz.getId())
                .eq(ClassMembers::getStudentNumber, studentNumber)
                .eq(ClassMembers::getActiveFlag, 1)
        );
        if (!existing.isEmpty()) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "该学号已在班内注册");
        }

        // 6. 创建用户
        Users user = new Users();
        user.setStudentNumber(studentNumber);
        user.setStudentName(request.getStudentName());
        user.setPasswordHash(passwordUtils.encode(request.getPassword()));
        user.setRole(request.getRole() != null ? request.getRole() : 1);
        user.setRequestId("reg-" + System.currentTimeMillis()); // request_id 列无默认值，显式赋值
        user.setCreatedAt(LocalDateTime.now());
        user.setUpdatedAt(LocalDateTime.now());
        usersService.save(user);

        // 7. 写入班级成员关系
        ClassMembers member = new ClassMembers();
        member.setClassId(clazz.getId());
        member.setUserId(user.getId());
        member.setStudentNumber(studentNumber);
        member.setJoinedAt(LocalDateTime.now());
        member.setActiveFlag(1);
        classMembersMapper.insert(member);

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

    @Override
    @Transactional
    public LoginResponse refreshToken(String refreshToken) {
        // 1. 验签
        Claims claims;
        try {
            claims = jwtUtils.parseToken(refreshToken);
        } catch (Exception e) {
            throw new BusinessException(ApiResultCode.UNAUTHORIZED.getCode(), "刷新令牌无效");
        }

        // 2. 校验 tokenType
        String tokenType = jwtUtils.getTokenType(claims);
        if (!"refresh".equals(tokenType)) {
            throw new BusinessException(ApiResultCode.UNAUTHORIZED.getCode(), "无效的刷新令牌");
        }

        // 3. 按 sid 查会话
        Long sid = jwtUtils.getSid(claims);
        AuthSessions session = authSessionsMapper.findValidById(sid);
        if (session == null) {
            throw new BusinessException(ApiResultCode.UNAUTHORIZED.getCode(), "刷新令牌已过期或已吊销");
        }

        // 4. 轮换：吊销旧会话
        authSessionsMapper.revokeById(sid);

        // 5. 获取用户信息
        Long userId = jwtUtils.getUserId(claims);
        Integer role = jwtUtils.getRole(claims);
        Users user = usersService.getById(userId);
        if (user == null) {
            throw new BusinessException(ApiResultCode.UNAUTHORIZED.getCode(), "用户不存在");
        }

        // 6. 新建会话 + 签发双令牌（复用登录逻辑的公共方法）
        AuthSessions newSession = new AuthSessions();
        newSession.setUserId(userId);
        newSession.setExpiresAt(LocalDateTime.now().plusSeconds(604800));
        newSession.setRequestId(UUID.randomUUID().toString());
        authSessionsMapper.insert(newSession);

        Long newSid = newSession.getId();
        String newAccess = jwtUtils.generateAccessToken(userId, role, newSid);
        String newRefresh = jwtUtils.generateRefreshToken(userId, role, newSid);

        String accessHash = sha256Hex(newAccess);
        String refreshHash = sha256Hex(newRefresh);
        AuthSessions update = new AuthSessions();
        update.setId(newSid);
        update.setAccessTokenHash(accessHash);
        update.setRefreshTokenHash(refreshHash);
        authSessionsMapper.updateById(update);

        // 7. 构造响应
        return buildLoginResponse(user, newSid, newAccess, newRefresh);
    }

    @Override
    public void logout(Long userId, Long sid) {
        if (sid != null) {
            authSessionsMapper.revokeById(sid);
        }
    }

    /**
     * 抽取公共逻辑：创建会话 + 签发双令牌 + hash 落库 + 构造响应
     * 供 login() 调用；refreshToken() 内联写法以符合轮换流程的可读性
     */
    private LoginResponse createSessionAndIssueTokens(Users user) {
        AuthSessions session = new AuthSessions();
        session.setUserId(user.getId());
        session.setExpiresAt(LocalDateTime.now().plusSeconds(604800));
        session.setRequestId(UUID.randomUUID().toString());
        authSessionsMapper.insert(session);

        Long sid = session.getId();
        String accessToken = jwtUtils.generateAccessToken(user.getId(), user.getRole(), sid);
        String refreshToken = jwtUtils.generateRefreshToken(user.getId(), user.getRole(), sid);

        String accessHash = sha256Hex(accessToken);
        String refreshHash = sha256Hex(refreshToken);
        AuthSessions update = new AuthSessions();
        update.setId(sid);
        update.setAccessTokenHash(accessHash);
        update.setRefreshTokenHash(refreshHash);
        authSessionsMapper.updateById(update);

        return buildLoginResponse(user, sid, accessToken, refreshToken);
    }

    /**
     * 构造 LoginResponse（login 和 refresh 共用）
     */
    private LoginResponse buildLoginResponse(Users user, Long sid, String accessToken, String refreshToken) {
        LoginResponse response = new LoginResponse();
        response.setAccessToken(accessToken);
        response.setRefreshToken(refreshToken);
        response.setExpiresIn(1800L);
        response.setTokenType("Bearer");
        response.setToken(accessToken);
        response.setUserId(user.getId());
        response.setRole(user.getRole());
        response.setStudentName(user.getStudentName());
        return response;
    }

    /**
     * 计算 SHA-256 哈希并返回十六进制字符串
     * Spring 6.x 移除了 DigestUtils.sha256Hex，使用 Java 原生实现
     */
    private String sha256Hex(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder hexString = new StringBuilder();
            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) {
                    hexString.append('0');
                }
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 algorithm not available", e);
        }
    }
}
