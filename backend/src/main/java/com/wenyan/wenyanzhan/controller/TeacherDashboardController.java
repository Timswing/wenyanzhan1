package com.wenyan.wenyanzhan.controller;

import com.wenyan.wenyanzhan.common.ApiResponse;
import com.wenyan.wenyanzhan.common.ApiResultCode;
import com.wenyan.wenyanzhan.common.BusinessException;
import com.wenyan.wenyanzhan.dto.response.ReportDtos;
import com.wenyan.wenyanzhan.service.ReportService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 教师端班级看板控制器
 * 路径：/api/teacher/classes/overview
 * 角色约束：教师(2)/管理员(3)
 */
@RestController
@RequestMapping("/api/teacher/classes")
@RequiredArgsConstructor
public class TeacherDashboardController {

    private final ReportService reportService;

    private Long userId(HttpServletRequest req) {
        Object v = req.getAttribute("userId");
        if (v instanceof Long l) return l;
        if (v instanceof Integer i) return i.longValue();
        if (v instanceof Number n) return n.longValue();
        return null;
    }

    private Integer role(HttpServletRequest req) {
        Object v = req.getAttribute("role");
        if (v instanceof Integer i) return i;
        if (v instanceof Long l) return l.intValue();
        if (v instanceof Number n) return n.intValue();
        return null;
    }

    /**
     * GET /teacher/classes/overview — 名下全部班级看板概览
     */
    @GetMapping("/overview")
    public ApiResponse<List<ReportDtos.ClassOverview>> overview(HttpServletRequest req) {
        Integer role = role(req);
        if (role == null || (role != 2 && role != 3)) {
            throw new BusinessException(ApiResultCode.FORBIDDEN);
        }
        return ApiResponse.success(reportService.classOverviews(userId(req), role));
    }
}
