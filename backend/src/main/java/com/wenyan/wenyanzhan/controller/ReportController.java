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
 * 学生端统计报表控制器（训练报告 / 背诵报告）
 * 路径：/api/report*
 */
@RestController
@RequestMapping("/api/report")
@RequiredArgsConstructor
public class ReportController {

    private final ReportService reportService;

    private Long userId(HttpServletRequest req) {
        Object v = req.getAttribute("userId");
        if (v instanceof Long l) return l;
        if (v instanceof Integer i) return i.longValue();
        if (v instanceof Number n) return n.longValue();
        return null;
    }

    private Long requireUserId(HttpServletRequest req) {
        Long id = userId(req);
        if (id == null) {
            throw new BusinessException(ApiResultCode.UNAUTHORIZED);
        }
        return id;
    }

    /**
     * GET /report/practice — 当前用户训练报告（总览 + 四维度对比）
     */
    @GetMapping("/practice")
    public ApiResponse<ReportDtos.PracticeReport> practice(HttpServletRequest req) {
        return ApiResponse.success(reportService.practiceReport(requireUserId(req)));
    }

    /**
     * GET /report/recitation/{articleId} — 当前用户某篇目背诵报告
     */
    @GetMapping("/recitation/{articleId}")
    public ApiResponse<ReportDtos.RecitationReport> recitation(@PathVariable Long articleId,
                                                              HttpServletRequest req) {
        return ApiResponse.success(reportService.recitationReport(requireUserId(req), articleId));
    }
}