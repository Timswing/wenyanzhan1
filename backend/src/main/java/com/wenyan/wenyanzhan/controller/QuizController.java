package com.wenyan.wenyanzhan.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.wenyan.wenyanzhan.common.ApiResponse;
import com.wenyan.wenyanzhan.common.ApiResultCode;
import com.wenyan.wenyanzhan.common.BusinessException;
import com.wenyan.wenyanzhan.dto.response.PracticeQuestionDTO;
import com.wenyan.wenyanzhan.entity.PracticeSessionItems;
import com.wenyan.wenyanzhan.entity.PracticeSessions;
import com.wenyan.wenyanzhan.entity.Questions;
import com.wenyan.wenyanzhan.entity.UnitProgress;
import com.wenyan.wenyanzhan.mapper.PracticeSessionItemsMapper;
import com.wenyan.wenyanzhan.service.PracticeAttemptsService;
import com.wenyan.wenyanzhan.service.PracticeFlowService;
import com.wenyan.wenyanzhan.service.PracticeSessionsService;
import com.wenyan.wenyanzhan.service.QuestionsService;
import com.wenyan.wenyanzhan.service.UnitProgressService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 单元闯关控制器（状态化）：会话落库 mode=5 + 题目快照 + 复用统一判分 + unit_progress 落库。
 */
@RestController
@RequestMapping("/api/quiz")
@RequiredArgsConstructor
public class QuizController {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private static final int DEFAULT_QUESTION_COUNT = 10;

    private final QuestionsService questionsService;
    private final PracticeFlowService practiceFlowService;
    private final PracticeSessionsService practiceSessionsService;
    private final PracticeAttemptsService practiceAttemptsService;
    private final UnitProgressService unitProgressService;
    private final PracticeSessionItemsMapper practiceSessionItemsMapper;

    @Value("${quiz.pass-ratio:0.8}")
    private double passRatio;

    /**
     * 生成单元闯关题组（抽题 + 快照落库）。
     */
    @PostMapping("/sets")
    public ApiResponse<Map<String, Object>> createSet(@RequestBody Map<String, Object> body,
                                                      HttpServletRequest httpRequest) {
        Long userId = resolveUserId(httpRequest);
        Object uid = body.get("unit_id");
        if (!(uid instanceof Number)) {
            throw new BusinessException(ApiResultCode.PARAM_INVALID.getCode(), "缺少 unit_id");
        }
        Long unitId = ((Number) uid).longValue();

        int questionCount = DEFAULT_QUESTION_COUNT;
        Object cnt = body.get("question_count");
        if (cnt instanceof Number n && n.intValue() > 0) {
            questionCount = n.intValue();
        }

        List<Questions> pool = questionsService.selectByUnitId(unitId).stream()
                .filter(q -> q.getStatus() == null || q.getStatus() == 1)
                .collect(Collectors.toList());
        boolean fallback = pool.isEmpty();
        if (fallback) {
            pool = questionsService.list().stream()
                    .filter(q -> q.getStatus() == null || q.getStatus() == 1)
                    .collect(Collectors.toList());
        }
        Collections.shuffle(pool);
        List<Questions> picked = pool.subList(0, Math.min(questionCount, pool.size()));

        PracticeSessions s = new PracticeSessions();
        s.setUserId(userId);
        s.setMode(5);
        s.setStatus(0);
        s.setConfig("{\"unit_id\":" + unitId + "}");
        s.setStartedAt(LocalDateTime.now());
        s.setCreatedAt(LocalDateTime.now());
        practiceSessionsService.save(s);
        practiceFlowService.persistSnapshot(s.getId(), picked);

        List<PracticeQuestionDTO> questions = practiceFlowService.listQuestions(s.getId(), userId);
        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("id", s.getId());
        resp.put("unit_id", unitId);
        resp.put("total", questions.size());
        resp.put("fallback", fallback);
        resp.put("answered", 0);
        resp.put("questions", questions);
        return ApiResponse.success(resp);
    }

    /**
     * 提交单题作答（复用练习统一判分 + 幂等）。
     */
    @PostMapping("/sets/{id}/answers")
    public ApiResponse<Map<String, Object>> submitAnswer(@PathVariable Long id,
                                                         @RequestBody Map<String, Object> body,
                                                         HttpServletRequest httpRequest) {
        Long userId = resolveUserId(httpRequest);
        Long sessionItemId = toLong(body.get("session_item_id"));
        String userAnswer = body.get("user_answer") == null ? null : String.valueOf(body.get("user_answer"));
        String requestId = body.get("request_id") == null ? null : String.valueOf(body.get("request_id"));
        Integer durationMs = toInt(body.get("duration_ms"));
        return ApiResponse.success(practiceFlowService.submitAnswer(
                id, sessionItemId, userAnswer, requestId, durationMs, userId));
    }

    /**
     * 结算：准确率 ≥ 阈值判定通过，写入 unit_progress。
     */
    @PostMapping("/sets/{id}/submit")
    public ApiResponse<Map<String, Object>> submitSet(@PathVariable Long id, HttpServletRequest httpRequest) {
        Long userId = resolveUserId(httpRequest);
        PracticeSessions s = practiceSessionsService.getById(id);
        if (s == null) {
            throw new BusinessException(ApiResultCode.NOT_FOUND);
        }
        Long unitId = resolveUnitId(s);
        int total = practiceAttemptsService.countBySessionId(id);
        int correct = practiceAttemptsService.countCorrectBySessionId(id);
        double accuracy = total == 0 ? 0 : (double) correct / total;
        boolean passed = total > 0 && accuracy >= passRatio;
        BigDecimal score = BigDecimal.valueOf(Math.round(accuracy * 100));

        if (unitId != null) {
            unitProgressService.upsert(userId, unitId, id, score, passed);
        }

        s.setScore(score);
        s.setSubmittedAt(LocalDateTime.now());
        s.setStatus(1);
        practiceSessionsService.updateById(s);

        BigDecimal best = null;
        if (unitId != null) {
            UnitProgress up = unitProgressService.getByUserAndUnit(userId, unitId);
            best = up == null ? null : up.getBestScore();
        }

        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("unit_id", unitId);
        resp.put("total", total);
        resp.put("correct_count", correct);
        resp.put("accuracy", score);
        resp.put("passed", passed);
        resp.put("best_score", best);
        return ApiResponse.success(resp);
    }

    private Long resolveUnitId(PracticeSessions s) {
        Long fromConfig = parseUnitIdFromConfig(s.getConfig());
        if (fromConfig != null) {
            return fromConfig;
        }
        List<PracticeSessionItems> items = practiceSessionItemsMapper.selectBySessionIdOrderBySequence(s.getId());
        if (items != null && !items.isEmpty()) {
            Questions q = questionsService.getById(items.get(0).getQuestionId());
            if (q != null && q.getUnitId() != null) {
                return q.getUnitId();
            }
        }
        return null;
    }

    private Long parseUnitIdFromConfig(String config) {
        if (config == null || config.isBlank()) {
            return null;
        }
        try {
            JsonNode node = MAPPER.readTree(config);
            JsonNode u = node.get("unit_id");
            return (u == null || u.isNull()) ? null : u.asLong();
        } catch (Exception e) {
            return null;
        }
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