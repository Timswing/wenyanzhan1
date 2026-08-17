package com.wenyan.wenyanzhan.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.wenyan.wenyanzhan.common.ApiResponse;
import com.wenyan.wenyanzhan.dto.request.BaseRequest;
import com.wenyan.wenyanzhan.dto.response.PageResult;
import com.wenyan.wenyanzhan.entity.ReviewTasks;
import com.wenyan.wenyanzhan.entity.UserWordProgress;
import com.wenyan.wenyanzhan.service.ReviewTasksService;
import com.wenyan.wenyanzhan.service.UserWordProgressService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 复习控制器
 * 前端：GET /review/tasks, POST /tasks/{id}/answer, POST /tasks/refresh
 */
@RestController
@RequestMapping("/api/review")
@RequiredArgsConstructor
public class ReviewController {

    private final ReviewTasksService reviewTasksService;
    private final UserWordProgressService userWordProgressService;

    /* ---------- status 枚举映射：Integer -> String ---------- */
    private static final String[] STATUS_STR = {"pending", "completed", "expired", "cancelled"};

    private ReviewTasks mapStatus(ReviewTasks t) {
        if (t == null) return null;
        Integer s = t.getStatus();
        String str = (s != null && s >= 0 && s < STATUS_STR.length) ? STATUS_STR[s] : "pending";
        t.setStatusStr(str);
        return t;
    }

    private List<ReviewTasks> mapStatusList(List<ReviewTasks> list) {
        list.forEach(this::mapStatus);
        return list;
    }

    /**
     * 今日复习任务列表（按到期时间排序）
     * 前端：GET /review/tasks
     */
    @GetMapping("/tasks")
    public ApiResponse<List<ReviewTasks>> listTasks(HttpServletRequest httpRequest) {
        Long userId = (Long) httpRequest.getAttribute("userId");
        if (userId == null) userId = 1L;
        return ApiResponse.success(mapStatusList(reviewTasksService.selectPendingByUserIdOrderByDueAt(userId)));
    }

    /**
     * 答题/完成任务（骨架：只改 status=completed，不调掌握度算法）
     * 前端：POST /review/tasks/{id}/answer
     */
    @PostMapping("/tasks/{id}/answer")
    public ApiResponse<Void> answerTask(@PathVariable Long id,
                                        @RequestBody(required = false) Map<String, Object> body) {
        // TODO: 接入掌握度算法（答错降级、答对升级）+ 事务
        reviewTasksService.updateStatusById(id, 1); // 1 = completed
        return ApiResponse.success(null, "已更新任务状态");
    }

    /**
     * 手动刷新任务（骨架：从 user_word_progress 取 10 条包装成 ReviewTask 返回，不写 DB）
     * 前端：POST /review/tasks/refresh
     */
    @PostMapping("/tasks/refresh")
    public ApiResponse<List<ReviewTasks>> refreshTasks(HttpServletRequest httpRequest) {
        Long userId = (Long) httpRequest.getAttribute("userId");
        if (userId == null) userId = 1L;
        // TODO: 接入复习任务生成算法
        List<UserWordProgress> progresses = userWordProgressService.selectDueReviewByUserId(userId, LocalDateTime.now());
        List<ReviewTasks> result = new ArrayList<>();
        int limit = Math.min(10, progresses.size());
        for (int i = 0; i < limit; i++) {
            UserWordProgress up = progresses.get(i);
            ReviewTasks rt = new ReviewTasks();
            rt.setId(-1L - i);
            rt.setUserId(userId);
            rt.setObjectType("word");
            rt.setObjectId(up.getWordId());
            rt.setPriority(100 - i);
            rt.setStatus(0);
            rt.setDueAt(up.getNextReviewAt());
            rt.setSource("refresh_placeholder");
            rt.setCreatedAt(LocalDateTime.now());
            result.add(rt);
        }
        return ApiResponse.success(mapStatusList(result));
    }

    /* ============ 原有接口保留 ============ */

    @Deprecated
    @GetMapping("/tasks/page")
    public ApiResponse<PageResult<ReviewTasks>> tasksPage(
            BaseRequest request, Integer status, String objectType, HttpServletRequest httpRequest) {
        Long userId = (Long) httpRequest.getAttribute("userId");
        if (userId == null) userId = 1L;
        Page<ReviewTasks> p = new Page<>(request.getPage(), request.getPageSize());
        IPage<ReviewTasks> r = reviewTasksService.selectPageWithCondition(p, userId, status, objectType);
        r.getRecords().forEach(this::mapStatus);
        return ApiResponse.success(PageResult.fromPage(r));
    }

    @Deprecated
    @GetMapping("/tasks/pending")
    public ApiResponse<List<ReviewTasks>> listPendingTasksOld(HttpServletRequest httpRequest) {
        return listTasks(httpRequest);
    }

    @GetMapping("/tasks/count/{status}")
    public ApiResponse<Integer> countTasksByStatus(@PathVariable Integer status, HttpServletRequest httpRequest) {
        Long userId = (Long) httpRequest.getAttribute("userId");
        if (userId == null) userId = 1L;
        return ApiResponse.success(reviewTasksService.countByUserIdAndStatus(userId, status));
    }

    @Deprecated
    @PutMapping("/tasks/{id}/status/{status}")
    public ApiResponse<Void> updateTaskStatusOld(@PathVariable Long id, @PathVariable Integer status) {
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
        Long userId = (Long) httpRequest.getAttribute("userId");
        if (userId == null) userId = 1L;
        Page<UserWordProgress> p = new Page<>(request.getPage(), request.getPageSize());
        IPage<UserWordProgress> r = userWordProgressService.selectPageWithCondition(p, userId, isWeak, status);
        return ApiResponse.success(PageResult.fromPage(r));
    }

    @GetMapping("/progress/weak")
    public ApiResponse<List<UserWordProgress>> listWeakProgress(HttpServletRequest httpRequest) {
        Long userId = (Long) httpRequest.getAttribute("userId");
        if (userId == null) userId = 1L;
        return ApiResponse.success(userWordProgressService.selectWeakByUserId(userId));
    }

    @GetMapping("/progress/due")
    public ApiResponse<List<UserWordProgress>> listDueProgress(HttpServletRequest httpRequest) {
        Long userId = (Long) httpRequest.getAttribute("userId");
        if (userId == null) userId = 1L;
        return ApiResponse.success(userWordProgressService.selectDueReviewByUserId(userId, LocalDateTime.now()));
    }

    @GetMapping("/progress/stats")
    public ApiResponse<Map<String, Object>> progressStats(HttpServletRequest httpRequest) {
        Long userId = (Long) httpRequest.getAttribute("userId");
        if (userId == null) userId = 1L;
        int mastered = userWordProgressService.countMasteredByUserId(userId);
        int total = userWordProgressService.countByUserId(userId);
        return ApiResponse.success(Map.of("mastered", mastered, "total", total));
    }

    @GetMapping("/progress/word/{wordId}")
    public ApiResponse<UserWordProgress> getProgressByWord(@PathVariable Long wordId, HttpServletRequest httpRequest) {
        Long userId = (Long) httpRequest.getAttribute("userId");
        if (userId == null) userId = 1L;
        return ApiResponse.success(userWordProgressService.selectByUserIdAndWordId(userId, wordId));
    }

    @PostMapping("/progress")
    public ApiResponse<Void> saveProgress(@RequestBody UserWordProgress progress, HttpServletRequest httpRequest) {
        Long userId = (Long) httpRequest.getAttribute("userId");
        if (userId == null) userId = 1L;
        progress.setUserId(userId);
        userWordProgressService.save(progress);
        return ApiResponse.success();
    }
}
