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
 * 教师端学生详情控制器（按学生 id 解析其当前班级）
 * 路径：/api/teacher/students/{studentId}
 * 角色约束：教师(2)/管理员(3)
 */
@RestController
@RequestMapping("/api/teacher/students/{studentId}")
@RequiredArgsConstructor
public class TeacherStudentController {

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
     * GET /teacher/students/{studentId} — 学生详情
     */
    @GetMapping
    public ApiResponse<ReportDtos.StudentDetail> student(@PathVariable Long studentId,
                                                        HttpServletRequest req) {
        requireManagerOrTeacher(role(req));
        return ApiResponse.success(reportService.studentDetailByStudent(studentId, userId(req), role(req)));
    }
}