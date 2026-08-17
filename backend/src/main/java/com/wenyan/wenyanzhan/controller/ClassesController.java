package com.wenyan.wenyanzhan.controller;

import com.wenyan.wenyanzhan.common.ApiResponse;
import com.wenyan.wenyanzhan.common.ApiResultCode;
import com.wenyan.wenyanzhan.common.BusinessException;
import com.wenyan.wenyanzhan.dto.response.ClassInfoVO;
import com.wenyan.wenyanzhan.dto.response.ClassStudentVO;
import com.wenyan.wenyanzhan.service.ClassesService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 班级管理控制器
 * 前端 teacher/ClassesView 调用：创建 / 列表 / 启停 / 轮换码 / 学生名单 / 重置密码
 * 路径：/api/teacher/classes*
 * 角色约束：教师(2)/管理员(3)；教师仅可操作本人班级
 */
@RestController
@RequestMapping("/api/teacher/classes")
@RequiredArgsConstructor
public class ClassesController {

    private final ClassesService classesService;

    /** JWT 中 userId/role 反序列化后可能是 Integer，安全转 Long */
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
     * GET /teacher/classes — 本人班级列表（含在籍人数，可按状态过滤）
     */
    @GetMapping
    public ApiResponse<List<ClassInfoVO>> list(
            @RequestParam(required = false) String status,
            HttpServletRequest req) {
        requireManagerOrTeacher(role(req));
        return ApiResponse.success(classesService.listByTeacher(userId(req), role(req), status));
    }

    /**
     * POST /teacher/classes — 创建班级（自动生成班级码）
     */
    @PostMapping
    public ApiResponse<Long> create(@RequestBody Map<String, Object> body, HttpServletRequest req) {
        requireManagerOrTeacher(role(req));
        String name = body.get("name") == null ? null : body.get("name").toString();
        Long id = classesService.createClass(userId(req), role(req), name);
        return ApiResponse.success(id, "班级创建成功");
    }

    /**
     * PATCH /teacher/classes/{id} — 更新班级名称 / 启停班级码
     */
    @PatchMapping("/{id}")
    public ApiResponse<Void> patch(@PathVariable Long id,
                                   @RequestBody Map<String, Object> body,
                                   HttpServletRequest req) {
        requireManagerOrTeacher(role(req));
        String name = body.get("name") == null ? null : body.get("name").toString();
        String status = body.get("status") == null ? null : body.get("status").toString();
        classesService.updateClass(id, userId(req), role(req), name, status);
        return ApiResponse.success(null, "班级已更新");
    }

    /**
     * POST /teacher/classes/{id}/rotate-code — 轮换班级码
     */
    @PostMapping("/{id}/rotate-code")
    public ApiResponse<String> rotateCode(@PathVariable Long id, HttpServletRequest req) {
        requireManagerOrTeacher(role(req));
        String newCode = classesService.rotateClassCode(id, userId(req), role(req));
        return ApiResponse.success(newCode, "班级码已轮换");
    }

    /**
     * GET /teacher/classes/{id}/students — 本班在籍学生名单
     */
    @GetMapping("/{id}/students")
    public ApiResponse<List<ClassStudentVO>> students(@PathVariable Long id, HttpServletRequest req) {
        requireManagerOrTeacher(role(req));
        return ApiResponse.success(classesService.listStudents(id, userId(req), role(req)));
    }

    /**
     * POST /teacher/classes/{id}/students/{studentId}/reset-password — 重置学生密码
     */
    @PostMapping("/{id}/students/{studentId}/reset-password")
    public ApiResponse<String> resetPassword(@PathVariable Long id,
                                             @PathVariable Long studentId,
                                             HttpServletRequest req) {
        requireManagerOrTeacher(role(req));
        String newPassword = classesService.resetStudentPassword(id, studentId, userId(req), role(req));
        return ApiResponse.success(newPassword, "密码已重置为初始密码");
    }
}