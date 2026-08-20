package com.wenyan.wenyanzhan.controller;

import com.wenyan.wenyanzhan.common.ApiResponse;
import com.wenyan.wenyanzhan.common.ApiResultCode;
import com.wenyan.wenyanzhan.common.BusinessException;
import com.wenyan.wenyanzhan.dto.response.DashboardSummary;
import com.wenyan.wenyanzhan.dto.response.MeProfileVO;
import com.wenyan.wenyanzhan.entity.Users;
import com.wenyan.wenyanzhan.service.DashboardService;
import com.wenyan.wenyanzhan.service.UsersService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Map;

@RestController
@RequestMapping("/api/me")
@RequiredArgsConstructor
public class MeController {

    private final UsersService usersService;
    private final DashboardService dashboardService;

    @GetMapping("/dashboard")
    public ApiResponse<DashboardSummary> dashboard(HttpServletRequest request) {
        return ApiResponse.success(dashboardService.getDashboard(requireUser(request).getId()));
    }

    @GetMapping("/profile")
    public ApiResponse<MeProfileVO> profile(HttpServletRequest request) {
        return ApiResponse.success(toVO(requireUser(request)));
    }

    @PutMapping("/profile")
    public ApiResponse<MeProfileVO> update(
            @RequestBody Map<String, String> body, HttpServletRequest request) {
        Users user = requireUser(request);
        String name = body.get("student_name");
        if (name == null || name.isBlank() || name.trim().length() > 32) {
            throw new BusinessException(
                    ApiResultCode.PARAM_INVALID.getCode(), "姓名不能为空且不超过 32 字");
        }
        Users update = new Users();
        update.setId(user.getId());
        update.setStudentName(name.trim());
        update.setUpdatedAt(LocalDateTime.now(ZoneOffset.UTC));
        usersService.updateById(update);
        return ApiResponse.success(toVO(usersService.getById(user.getId())));
    }

    private Users requireUser(HttpServletRequest request) {
        Object value = request.getAttribute("userId");
        Long userId = value instanceof Number number ? number.longValue() : null;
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
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
        return new MeProfileVO(
                user.getId(),
                user.getRole(),
                user.getStudentName(),
                user.getStudentNumber(),
                user.getCreatedAt() == null ? "" : user.getCreatedAt().format(formatter));
    }
}
