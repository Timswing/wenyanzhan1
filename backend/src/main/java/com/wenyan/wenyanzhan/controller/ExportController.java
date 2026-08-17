package com.wenyan.wenyanzhan.controller;

import com.wenyan.wenyanzhan.common.ApiResponse;
import com.wenyan.wenyanzhan.dto.response.ExportJobVO;
import com.wenyan.wenyanzhan.service.ExportService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.File;
import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

/**
 * 教师端数据导出控制器
 * 路径：/api/teacher/export
 * 角色约束：教师(2)/管理员(3)
 */
@RestController
@RequestMapping("/api/teacher/export")
@RequiredArgsConstructor
public class ExportController {

    private final ExportService exportService;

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
     * POST /teacher/export/tasks — 创建导出任务（同步生成 CSV）
     * body: { "type": "班级成绩", "scope": "all" | "班级ID" }
     */
    @PostMapping("/tasks")
    public ApiResponse<ExportJobVO> create(@RequestBody Map<String, Object> body, HttpServletRequest req) {
        String type = body.get("type") == null ? null : String.valueOf(body.get("type"));
        Object scopeObj = body.get("scope");
        String scope = scopeObj == null ? "all" : String.valueOf(scopeObj);
        ExportJobVO vo = exportService.create(type, scope, userId(req), role(req));
        return ApiResponse.success(vo, "导出成功");
    }

    /**
     * GET /teacher/export/tasks — 当前操作者导出任务列表
     */
    @GetMapping("/tasks")
    public ApiResponse<List<ExportJobVO>> list(HttpServletRequest req) {
        return ApiResponse.success(exportService.list(userId(req), role(req)));
    }

    /**
     * GET /teacher/export/tasks/{id} — 导出任务详情
     */
    @GetMapping("/tasks/{id}")
    public ApiResponse<ExportJobVO> detail(@PathVariable Long id, HttpServletRequest req) {
        return ApiResponse.success(exportService.detail(id, userId(req), role(req)));
    }

    /**
     * GET /teacher/export/download/{id} — 下载导出 CSV 文件流
     */
    @GetMapping("/download/{id}")
    public ResponseEntity<FileSystemResource> download(@PathVariable Long id, HttpServletRequest req) {
        File f = exportService.resolveFile(id, userId(req), role(req));
        String filename = encode(f.getName());
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(MediaType.parseMediaType("application/octet-stream"))
                .body(new FileSystemResource(f));
    }

    private String encode(String name) {
        try {
            return URLEncoder.encode(name, StandardCharsets.UTF_8.name()).replace("+", "%20");
        } catch (UnsupportedEncodingException e) {
            return name;
        }
    }
}