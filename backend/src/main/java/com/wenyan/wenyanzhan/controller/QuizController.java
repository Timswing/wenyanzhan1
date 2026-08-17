package com.wenyan.wenyanzhan.controller;

import com.wenyan.wenyanzhan.common.ApiResponse;
import com.wenyan.wenyanzhan.entity.QuestionOptions;
import com.wenyan.wenyanzhan.entity.Questions;
import com.wenyan.wenyanzhan.service.QuestionOptionsService;
import com.wenyan.wenyanzhan.service.QuestionsService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 单元闯关控制器
 * 前端：POST /quiz/sets, POST /quiz/sets/{id}/answers
 * 题组无状态生成：题目快照实时取自 Questions（按 unit_id），判分时按 question_id 回查标准答案。
 */
@RestController
@RequestMapping("/api/quiz")
@RequiredArgsConstructor
public class QuizController {

    private final QuestionsService questionsService;
    private final QuestionOptionsService questionOptionsService;

    private static final int DEFAULT_QUESTION_COUNT = 10;
    private static final double PASS_RATIO = 0.8;

    /**
     * 生成单元闯关题组
     * POST /quiz/sets
     * body: { unit_id, question_count? }
     * 返回: { id, unit_id, total, answered: 0, questions: [{ id, question_type, stem, options, answered }] }
     */
    @PostMapping("/sets")
    public ApiResponse<Map<String, Object>> createSet(@RequestBody Map<String, Object> body) {
        Object uid = body.get("unit_id");
        if (!(uid instanceof Number)) {
            return ApiResponse.error(400, "缺少 unit_id");
        }
        Long unitId = ((Number) uid).longValue();

        int questionCount = DEFAULT_QUESTION_COUNT;
        Object cnt = body.get("question_count");
        if (cnt instanceof Number n && n.intValue() > 0) {
            questionCount = n.intValue();
        }

        // 优先取该单元已发布题目；数据未按单元归档时回退到全量已发布题目随机抽取
        List<Questions> pool = questionsService.selectByUnitId(unitId).stream()
                .filter(q -> q.getStatus() == null || q.getStatus() == 1)
                .collect(Collectors.toList());
        if (pool.isEmpty()) {
            pool = questionsService.list().stream()
                    .filter(q -> q.getStatus() == null || q.getStatus() == 1)
                    .collect(Collectors.toList());
        }
        Collections.shuffle(pool);
        List<Questions> picked = pool.subList(0, Math.min(questionCount, pool.size()));

        List<Map<String, Object>> questions = new ArrayList<>();
        for (Questions q : picked) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", q.getId());
            item.put("question_type", q.getQuestionType());
            item.put("stem", q.getStem());
            item.put("answered", false);
            item.put("options", buildOptions(q.getId()));
            questions.add(item);
        }

        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("id", "quiz-" + unitId + "-" + System.currentTimeMillis());
        resp.put("unit_id", unitId);
        resp.put("total", questions.size());
        resp.put("answered", 0);
        resp.put("questions", questions);
        return ApiResponse.success(resp);
    }

    /**
     * 提交闯关答案（按题判分）
     * POST /quiz/sets/{id}/answers
     * body: { answers: { question_id: 答案 } }
     * 返回: { set_id, correct_count, total_count, accuracy, passed, results: [{ question_id, correct, answer, explanation }] }
     */
    @PostMapping("/sets/{id}/answers")
    @SuppressWarnings("unchecked")
    public ApiResponse<Map<String, Object>> submitAnswers(
            @PathVariable String id,
            @RequestBody Map<String, Object> body) {
        Object answersObj = body.get("answers");
        if (!(answersObj instanceof Map)) {
            return ApiResponse.error(400, "缺少 answers");
        }
        Map<String, Object> answers = (Map<String, Object>) answersObj;

        List<Map<String, Object>> results = new ArrayList<>();
        int correctCount = 0;
        for (Map.Entry<String, Object> e : answers.entrySet()) {
            Long questionId;
            try {
                questionId = Long.parseLong(e.getKey());
            } catch (NumberFormatException ex) {
                questionId = null;
            }
            Questions q = questionId == null ? null : questionsService.getById(questionId);
            String userAnswer = e.getValue() == null ? "" : String.valueOf(e.getValue());
            boolean correct = q != null && q.getAnswer() != null && q.getAnswer().equals(userAnswer);
            if (correct) correctCount++;

            Map<String, Object> item = new LinkedHashMap<>();
            item.put("question_id", questionId);
            item.put("correct", correct);
            item.put("answer", q != null ? q.getAnswer() : null);
            item.put("explanation", q != null ? q.getAnalysis() : null);
            results.add(item);
        }

        int totalCount = results.size();
        double accuracy = totalCount == 0 ? 0 : (double) correctCount / totalCount;

        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("set_id", id);
        resp.put("correct_count", correctCount);
        resp.put("total_count", totalCount);
        resp.put("accuracy", Math.round(accuracy * 100));
        resp.put("passed", accuracy >= PASS_RATIO);
        resp.put("results", results);
        return ApiResponse.success(resp);
    }

    /** 取题目选项，序号映射为 A/B/C/D */
    private List<Map<String, Object>> buildOptions(Long questionId) {
        List<QuestionOptions> opts = questionOptionsService.selectByQuestionIdOrderBySequence(questionId);
        List<Map<String, Object>> vos = new ArrayList<>();
        for (int i = 0; i < opts.size(); i++) {
            Map<String, Object> vo = new LinkedHashMap<>();
            vo.put("key", String.valueOf((char) ('A' + i)));
            vo.put("text", opts.get(i).getOptionText());
            vos.add(vo);
        }
        return vos;
    }
}