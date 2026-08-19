package com.wenyan.wenyanzhan.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.wenyan.wenyanzhan.common.ApiResponse;
import com.wenyan.wenyanzhan.common.ApiResultCode;
import com.wenyan.wenyanzhan.dto.request.BaseRequest;
import com.wenyan.wenyanzhan.dto.request.PracticeCreateRequest;
import com.wenyan.wenyanzhan.dto.response.PageResult;
import com.wenyan.wenyanzhan.dto.response.PracticeQuestionDTO;
import com.wenyan.wenyanzhan.entity.PracticeAttempts;
import com.wenyan.wenyanzhan.entity.PracticeSessions;
import com.wenyan.wenyanzhan.service.PracticeAttemptsService;
import com.wenyan.wenyanzhan.service.PracticeFlowService;
import com.wenyan.wenyanzhan.service.PracticeSessionsService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 练习控制器：抽题、快照读取、判分提交、交卷均下沉到 PracticeFlowService。
 */
@RestController
@RequestMapping("/api/practice")
@RequiredArgsConstructor
public class PracticeController {

    private final PracticeSessionsService practiceSessionsService;
    private final PracticeAttemptsService practiceAttemptsService;
    private final PracticeFlowService practiceFlowService;

    /* ============ 核心接口 ============ */

    @PostMapping("/sessions")
    public ApiResponse<PracticeSessions> createSession(@RequestBody PracticeCreateRequest req,
                                                       HttpServletRequest httpRequest) {
        return ApiResponse.success(practiceFlowService.createSession(req, resolveUserId(httpRequest)));
    }

    @GetMapping("/sessions/{id}/questions")
    public ApiResponse<List<PracticeQuestionDTO>> getSessionQuestions(@PathVariable Long id,
                                                                      HttpServletRequest httpRequest) {
        return ApiResponse.success(practiceFlowService.listQuestions(id, resolveUserId(httpRequest)));
    }

    @PostMapping("/sessions/{sessionId}/answers")
    public ApiResponse<Map<String, Object>> submitAnswer(@PathVariable Long sessionId,
                                                         @RequestBody Map<String, Object> body,
                                                         HttpServletRequest httpRequest) {
        Long userId = resolveUserId(httpRequest);
        Long sessionItemId = toLong(body.get("session_item_id"));
        String userAnswer = body.get("user_answer") == null ? null : String.valueOf(body.get("user_answer"));
        String requestId = body.get("request_id") == null ? null : String.valueOf(body.get("request_id"));
        Integer durationMs = toInt(body.get("duration_ms"));
        return ApiResponse.success(practiceFlowService.submitAnswer(
                sessionId, sessionItemId, userAnswer, requestId, durationMs, userId));
    }

    @PostMapping("/sessions/{id}/submit")
    public ApiResponse<Void> submitSession(@PathVariable Long id, HttpServletRequest httpRequest) {
        practiceFlowService.submitSession(id, resolveUserId(httpRequest));
        return ApiResponse.success(null, "已交卷");
    }

    @GetMapping("/sessions/{id}/result")
    public ApiResponse<Map<String, Object>> getSessionResult(@PathVariable Long id) {
        int total = practiceAttemptsService.countBySessionId(id);
        int correct = practiceAttemptsService.countCorrectBySessionId(id);
        return ApiResponse.success(Map.of("total", total, "correct", correct));
    }

    /* ============ 原有接口保留 ============ */

    @Deprecated
    @GetMapping("/sessions/page")
    public ApiResponse<PageResult<PracticeSessions>> sessionsPage(
            BaseRequest request, Long bankId, Integer mode, Integer status, HttpServletRequest httpRequest) {
        Long userId = resolveUserId(httpRequest);
        Page<PracticeSessions> p = new Page<>(request.getPage(), request.getPageSize());
        IPage<PracticeSessions> r = practiceSessionsService.selectPageWithCondition(p, userId, bankId, mode, status);
        return ApiResponse.success(PageResult.fromPage(r));
    }

    @GetMapping("/sessions/{id}")
    public ApiResponse<PracticeSessions> getSessionById(@PathVariable Long id) {
        return ApiResponse.success(practiceSessionsService.getById(id));
    }

    @GetMapping("/sessions/user")
    public ApiResponse<List<PracticeSessions>> listUserSessions(HttpServletRequest httpRequest) {
        return ApiResponse.success(practiceSessionsService.selectByUserId(resolveUserId(httpRequest)));
    }

    @Deprecated
    @PutMapping("/sessions/{id}/status/{status}")
    public ApiResponse<Void> updateSessionStatusOld(@PathVariable Long id, @PathVariable Integer status) {
        practiceSessionsService.updateStatusById(id, status);
        return ApiResponse.success();
    }

    @GetMapping("/attempts/session/{sessionId}")
    public ApiResponse<List<PracticeAttempts>> listAttemptsBySession(@PathVariable Long sessionId) {
        return ApiResponse.success(practiceAttemptsService.selectBySessionId(sessionId));
    }

    /** 旧路径 POST /practice/attempts 兼容（内部转调，缺 session_item_id 时 40002）。 */
    @Deprecated
    @PostMapping("/attempts")
    public ApiResponse<Map<String, Object>> submitAttemptOld(@RequestBody PracticeAttempts attempt,
                                                             HttpServletRequest httpRequest) {
        Long sessionId = attempt.getSessionId();
        Long sessionItemId = attempt.getSessionItemId();
        if (sessionId == null || sessionItemId == null) {
            return ApiResponse.error(ApiResultCode.PARAM_INVALID.getCode(), "缺少 session_item_id");
        }
        return ApiResponse.success(practiceFlowService.submitAnswer(
                sessionId, sessionItemId, attempt.getUserAnswer(), attempt.getRequestId(),
                attempt.getDurationMs(), resolveUserId(httpRequest)));
    }

    @DeleteMapping("/sessions/{id}")
    public ApiResponse<Void> deleteSession(@PathVariable Long id) {
        practiceSessionsService.softDeleteById(id);
        return ApiResponse.success();
    }

    private Long resolveUserId(HttpServletRequest httpRequest) {
        Long userId = (Long) httpRequest.getAttribute("userId");
        return userId == null ? 1L : userId;
    }

    private Long toLong(Object o) {
        return o instanceof Number n ? n.longValue() : null;
    }

    private Integer toInt(Object o) {
        return o instanceof Number n ? n.intValue() : null;
    }
}