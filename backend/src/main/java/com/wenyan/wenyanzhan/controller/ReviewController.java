package com.wenyan.wenyanzhan.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.wenyan.wenyanzhan.common.ApiResponse;
import com.wenyan.wenyanzhan.dto.request.BaseRequest;
import com.wenyan.wenyanzhan.dto.request.ReviewAnswerRequest;
import com.wenyan.wenyanzhan.dto.response.PageResult;
import com.wenyan.wenyanzhan.dto.response.ReviewAnswerResult;
import com.wenyan.wenyanzhan.entity.ReviewTasks;
import com.wenyan.wenyanzhan.entity.UserWordProgress;
import com.wenyan.wenyanzhan.service.ReviewTaskFlowService;
import com.wenyan.wenyanzhan.service.ReviewTasksService;
import com.wenyan.wenyanzhan.service.UserWordProgressService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/review")
@RequiredArgsConstructor
public class ReviewController {

    private static final String[] STATUS_STR = {"pending", "completed", "expired", "cancelled"};

    private final ReviewTasksService reviewTasksService;
    private final UserWordProgressService userWordProgressService;
    private final ReviewTaskFlowService reviewTaskFlowService;

    @GetMapping("/tasks")
    public ApiResponse<List<ReviewTasks>> listTasks(HttpServletRequest request) {
        return ApiResponse.success(mapStatusList(
                reviewTasksService.selectPendingByUserIdOrderByDueAt(resolveUserId(request))));
    }

    @PostMapping("/tasks/{id}/answer")
    public ApiResponse<ReviewAnswerResult> answerTask(
            @PathVariable Long id,
            @RequestBody ReviewAnswerRequest body,
            HttpServletRequest request) {
        return ApiResponse.success(
                reviewTaskFlowService.answerTask(resolveUserId(request), id, body),
                "复习结果已记录");
    }

    @PostMapping("/tasks/refresh")
    public ApiResponse<List<ReviewTasks>> refreshTasks(HttpServletRequest request) {
        return ApiResponse.success(mapStatusList(
                reviewTaskFlowService.refreshTasks(resolveUserId(request))));
    }

    @Deprecated
    @GetMapping("/tasks/page")
    public ApiResponse<PageResult<ReviewTasks>> tasksPage(
            BaseRequest request, Integer status, String objectType, HttpServletRequest httpRequest) {
        Long userId = resolveUserId(httpRequest);
        Page<ReviewTasks> page = new Page<>(request.getPage(), request.getPageSize());
        IPage<ReviewTasks> result = reviewTasksService.selectPageWithCondition(
                page, userId, status, objectType);
        result.getRecords().forEach(this::mapStatus);
        return ApiResponse.success(PageResult.fromPage(result));
    }

    @Deprecated
    @GetMapping("/tasks/pending")
    public ApiResponse<List<ReviewTasks>> listPendingTasksOld(HttpServletRequest request) {
        return listTasks(request);
    }

    @GetMapping("/tasks/count/{status}")
    public ApiResponse<Integer> countTasksByStatus(
            @PathVariable Integer status, HttpServletRequest request) {
        return ApiResponse.success(
                reviewTasksService.countByUserIdAndStatus(resolveUserId(request), status));
    }

    @Deprecated
    @PutMapping("/tasks/{id}/status/{status}")
    public ApiResponse<Void> updateTaskStatusOld(
            @PathVariable Long id, @PathVariable Integer status) {
        reviewTasksService.updateStatusById(id, status);
        return ApiResponse.success();
    }

    @PostMapping("/tasks")
    public ApiResponse<Void> createTask(@RequestBody ReviewTasks task) {
        reviewTasksService.save(task);
        return ApiResponse.success();
    }

    @GetMapping("/progress/page")
    public ApiResponse<PageResult<UserWordProgress>> progressPage(
            BaseRequest request, Integer isWeak, Integer status, HttpServletRequest httpRequest) {
        Page<UserWordProgress> page = new Page<>(request.getPage(), request.getPageSize());
        IPage<UserWordProgress> result = userWordProgressService.selectPageWithCondition(
                page, resolveUserId(httpRequest), isWeak, status);
        return ApiResponse.success(PageResult.fromPage(result));
    }

    @GetMapping("/progress/weak")
    public ApiResponse<List<UserWordProgress>> listWeakProgress(HttpServletRequest request) {
        return ApiResponse.success(
                userWordProgressService.selectWeakByUserId(resolveUserId(request)));
    }

    @GetMapping("/progress/due")
    public ApiResponse<List<UserWordProgress>> listDueProgress(HttpServletRequest request) {
        return ApiResponse.success(userWordProgressService.selectDueReviewByUserId(
                resolveUserId(request), LocalDateTime.now(ZoneOffset.UTC)));
    }

    @GetMapping("/progress/stats")
    public ApiResponse<Map<String, Object>> progressStats(HttpServletRequest request) {
        Long userId = resolveUserId(request);
        int mastered = userWordProgressService.countMasteredByUserId(userId);
        int total = userWordProgressService.countByUserId(userId);
        return ApiResponse.success(Map.of("mastered", mastered, "total", total));
    }

    @GetMapping("/progress/word/{wordId}")
    public ApiResponse<UserWordProgress> getProgressByWord(
            @PathVariable Long wordId, HttpServletRequest request) {
        return ApiResponse.success(userWordProgressService.selectByUserIdAndWordId(
                resolveUserId(request), wordId));
    }

    @PostMapping("/progress")
    public ApiResponse<Void> saveProgress(
            @RequestBody UserWordProgress progress, HttpServletRequest request) {
        progress.setUserId(resolveUserId(request));
        userWordProgressService.save(progress);
        return ApiResponse.success();
    }

    private ReviewTasks mapStatus(ReviewTasks task) {
        if (task == null) {
            return null;
        }
        Integer status = task.getStatus();
        task.setStatusStr(status != null && status >= 0 && status < STATUS_STR.length
                ? STATUS_STR[status] : STATUS_STR[0]);
        return task;
    }

    private List<ReviewTasks> mapStatusList(List<ReviewTasks> tasks) {
        tasks.forEach(this::mapStatus);
        return tasks;
    }

    private Long resolveUserId(HttpServletRequest request) {
        Object value = request.getAttribute("userId");
        return value instanceof Number number ? number.longValue() : 1L;
    }
}
