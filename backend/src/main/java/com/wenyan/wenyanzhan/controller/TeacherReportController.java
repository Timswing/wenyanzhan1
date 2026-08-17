package com.wenyan.wenyanzhan.controller;

import com.wenyan.wenyanzhan.common.ApiResponse;
import com.wenyan.wenyanzhan.common.ApiResultCode;
import com.wenyan.wenyanzhan.common.BusinessException;
import com.wenyan.wenyanzhan.dto.response.ReportDtos;
import com.wenyan.wenyanzhan.service.ReportService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * 教师端班级统计报表控制器（薄弱分析 / 学生详情）
 * 路径：/api/teacher/classes/{classId}/analysis、/students/{studentId}
 * 角色约束：教师(2)/管理员(3)
 */
@RestController
@RequestMapping("/api/teacher/classes/{classId}")
@RequiredArgsConstructor
public class TeacherReportController {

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

    private void requireManagerOrTeacher(Integer role) {
        if (role == null || (role != 2 && role != 3)) {
            throw new BusinessException(ApiResultCode.FORBIDDEN);
        }
    }

    /**
     * GET /teacher/classes/{classId}/analysis — 班级薄弱分析
     */
    @GetMapping("/analysis")
    public ApiResponse<ReportDtos.WeakAnalysis> analysis(@PathVariable Long classId,
                                                        HttpServletRequest req) {
        requireManagerOrTeacher(role(req));
        return ApiResponse.success(reportService.weakAnalysis(classId, userId(req), role(req)));
    }

    /**
     * GET /teacher/classes/{classId}/students/{studentId} — 学生详情
     */
    @GetMapping("/students/{studentId}")
    public ApiResponse<ReportDtos.StudentDetail> student(@PathVariable Long classId,
                                                        @PathVariable Long studentId,
                                                        HttpServletRequest req) {
        requireManagerOrTeacher(role(req));
        return ApiResponse.success(reportService.studentDetail(classId, studentId, userId(req), role(req)));
    }
}