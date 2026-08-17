package com.wenyan.wenyanzhan.controller;

import com.wenyan.wenyanzhan.common.ApiResponse;
import com.wenyan.wenyanzhan.common.ApiResultCode;
import com.wenyan.wenyanzhan.common.BusinessException;
import com.wenyan.wenyanzhan.dto.response.MeProfileVO;
import com.wenyan.wenyanzhan.entity.Users;
import com.wenyan.wenyanzhan.service.UsersService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;

/**
 * 当前用户资料控制器（我的页面）
 * 前缀：/api/me
 */
@RestController
@RequestMapping("/api/me")
@RequiredArgsConstructor
public class MeController {

    private final UsersService usersService;

    /**
     * GET /me/profile — 当前用户资料
     */
    @GetMapping("/profile")
    public ApiResponse<MeProfileVO> profile(HttpServletRequest req) {
        Users user = requireUser(req);
        return ApiResponse.success(toVO(user));
    }

    /**
     * PUT /me/profile — 更新姓名，body: { student_name }
     */
    @PutMapping("/profile")
    public ApiResponse<MeProfileVO> update(@RequestBody Map<String, String> body, HttpServletRequest req) {
        Users user = requireUser(req);
        String name = body.get("student_name");
        if (name == null || name.isBlank() || name.trim().length() > 32) {
            throw new BusinessException(ApiResultCode.PARAM_INVALID.getCode(), "姓名不能为空且不超过 32 字");
        }
        Users update = new Users();
        update.setId(user.getId());
        update.setStudentName(name.trim());
        update.setUpdatedAt(LocalDateTime.now());
        usersService.updateById(update);
        return ApiResponse.success(toVO(usersService.getById(user.getId())));
    }

    private Users requireUser(HttpServletRequest req) {
        Object v = req.getAttribute("userId");
        Long userId = null;
        if (v instanceof Long l) userId = l;
        else if (v instanceof Integer i) userId = i.longValue();
        else if (v instanceof Number n) userId = n.longValue();
        if (userId == null) {
            throw new BusinessException(ApiResultCode.UNAUTHORIZED);
        }
        Users user = usersService.getById(userId);
        if (user == null) {
            throw new BusinessException(ApiResultCode.UNAUTHORIZED);
        }
        return user;
    }

    private MeProfileVO toVO(Users user) {
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
        return new MeProfileVO(
                user.getId(),
                user.getRole(),
                user.getStudentName(),
                user.getStudentNumber(),
                user.getCreatedAt() == null ? "" : user.getCreatedAt().format(fmt));
    }
}
