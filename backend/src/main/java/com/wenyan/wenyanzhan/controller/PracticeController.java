package com.wenyan.wenyanzhan.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.wenyan.wenyanzhan.common.ApiResponse;
import com.wenyan.wenyanzhan.dto.request.BaseRequest;
import com.wenyan.wenyanzhan.dto.response.PageResult;
import com.wenyan.wenyanzhan.dto.response.PracticeQuestionDTO;
import com.wenyan.wenyanzhan.entity.PracticeAttempts;
import com.wenyan.wenyanzhan.entity.PracticeSessions;
import com.wenyan.wenyanzhan.entity.QuestionOptions;
import com.wenyan.wenyanzhan.entity.Questions;
import com.wenyan.wenyanzhan.entity.WrongQuestions;
import com.wenyan.wenyanzhan.service.PracticeAttemptsService;
import com.wenyan.wenyanzhan.service.PracticeSessionsService;
import com.wenyan.wenyanzhan.service.QuestionOptionsService;
import com.wenyan.wenyanzhan.service.QuestionsService;
import com.wenyan.wenyanzhan.service.WrongQuestionsService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.*;

/**
 * 练习控制器
 * 前端：POST /practice/sessions, GET /sessions/{id}/questions, POST /sessions/{id}/answers, POST /sessions/{id}/submit
 */
@RestController
@RequestMapping("/api/practice")
@RequiredArgsConstructor
public class PracticeController {

    private final PracticeSessionsService practiceSessionsService;
    private final PracticeAttemptsService practiceAttemptsService;
    private final QuestionsService questionsService;
    private final WrongQuestionsService wrongQuestionsService;
    private final QuestionOptionsService questionOptionsService;

    /* ============ 联调接口（前端调用）============ */

    @PostMapping("/sessions")
    public ApiResponse<PracticeSessions> createSession(@RequestBody PracticeSessions session, HttpServletRequest httpRequest) {
        Long userId = (Long) httpRequest.getAttribute("userId");
        if (userId == null) userId = 1L;
        session.setUserId(userId);
        if (session.getCreatedAt() == null) session.setCreatedAt(LocalDateTime.now());
        session.setUpdatedAt(LocalDateTime.now());
        practiceSessionsService.save(session);
        return ApiResponse.success(session);
    }

    /**
     * 获取练习会话题目列表（骨架：不从 config 生成快照，直接按 bankId 随机 LIMIT 10 条）
     * 返回结构：{ id, stem, question_type, options: [{ key, text }] }
     * 前端：GET /practice/sessions/{id}/questions
     */
    @GetMapping("/sessions/{id}/questions")
    public ApiResponse<List<PracticeQuestionDTO>> getSessionQuestions(@PathVariable Long id) {
        PracticeSessions sess = practiceSessionsService.getById(id);
        Long bankId = (sess != null && sess.getBankId() != null) ? sess.getBankId() : null;
        List<Questions> all = (bankId != null)
                ? questionsService.selectByBankId(bankId)
                : questionsService.list();
        Collections.shuffle(all);
        int limit = Math.min(10, all.size());
        List<Questions> picked = all.subList(0, limit);

        List<PracticeQuestionDTO> result = new ArrayList<>();
        for (Questions q : picked) {
            PracticeQuestionDTO dto = new PracticeQuestionDTO();
            dto.setId(q.getId());
            dto.setStem(q.getStem());
            dto.setQuestionType(q.getQuestionType());
            List<QuestionOptions> opts = questionOptionsService.selectByQuestionIdOrderBySequence(q.getId());
            List<PracticeQuestionDTO.OptionVO> vos = new ArrayList<>();
            for (int i = 0; i < opts.size(); i++) {
                PracticeQuestionDTO.OptionVO vo = new PracticeQuestionDTO.OptionVO();
                vo.setKey(String.valueOf((char) ('A' + i)));
                vo.setText(opts.get(i).getOptionText());
                vos.add(vo);
            }
            dto.setOptions(vos);
            result.add(dto);
        }
        return ApiResponse.success(result);
    }

    /**
     * 提交单题作答 — 返回判定结果 + 正确答案 + 解析
     * 前端：POST /practice/sessions/{id}/answers
     * 返回：{ question_id, is_correct, correct_answer, analysis }
     */
    @PostMapping("/sessions/{sessionId}/answers")
    public ApiResponse<Map<String, Object>> submitAnswer(
            @PathVariable Long sessionId,
            @RequestBody PracticeAttempts attempt,
            HttpServletRequest httpRequest) {
        Long userId = (Long) httpRequest.getAttribute("userId");
        if (userId == null) userId = 1L;
        attempt.setSessionId(sessionId);
        attempt.setUserId(userId);
        if (attempt.getSessionItemId() == null) attempt.setSessionItemId(0L); // 骨架未生成快照，占位
        if (attempt.getRequestId() == null) attempt.setRequestId("req-" + System.currentTimeMillis());
        if (attempt.getCreatedAt() == null) attempt.setCreatedAt(LocalDateTime.now());

        Questions q = questionsService.getById(attempt.getQuestionId());
        boolean correct = false;
        String correctAnswer = null;
        String analysis = null;
        if (q != null) {
            correctAnswer = q.getAnswer();
            analysis = q.getAnalysis();
            boolean objective = Integer.valueOf(1).equals(q.getAnswerType());
            if (objective) {
                // 客观题：基于 question_options.is_correct 推断正确选项（A/B/C/D），与用户所选字母比对
                List<QuestionOptions> options = questionOptionsService
                        .selectByQuestionIdOrderBySequence(q.getId());
                QuestionOptions correctOpt = null;
                for (QuestionOptions o : options) {
                    if (Integer.valueOf(1).equals(o.getIsCorrect())) {
                        correctOpt = o;
                        break;
                    }
                }
                if (correctOpt != null) {
                    int seq = correctOpt.getSequence() == null ? 0 : correctOpt.getSequence();
                    correctAnswer = String.valueOf((char) ('A' + Math.max(0, seq)));
                }
                String userKey = attempt.getUserAnswer() != null
                        ? attempt.getUserAnswer().trim().toUpperCase()
                        : null;
                correct = correctAnswer != null && correctAnswer.equals(userKey);
            } else {
                // 主观题：直接比对答案文本（非空即视为作答，此处做宽松匹配）
                correct = (attempt.getUserAnswer() != null && !attempt.getUserAnswer().isBlank())
                        && (attempt.getUserAnswer().trim().equalsIgnoreCase(
                                correctAnswer == null ? "" : correctAnswer));
            }
        }
        attempt.setIsCorrect(correct ? 1 : 0);
        practiceAttemptsService.save(attempt);

        // 答错自动写入错题本
        if (!correct && attempt.getQuestionId() != null) {
            WrongQuestions exist = wrongQuestionsService.selectByUserIdAndQuestionId(userId, attempt.getQuestionId());
            if (exist == null) {
                WrongQuestions wq = new WrongQuestions();
                wq.setUserId(userId);
                wq.setQuestionId(attempt.getQuestionId());
                wq.setWrongCount(1);
                wq.setCorrectCount(0);
                wq.setIsConsolidated(0);
                wq.setLastWrongAt(LocalDateTime.now());
                wq.setCreatedAt(LocalDateTime.now());
                wq.setUpdatedAt(LocalDateTime.now());
                wrongQuestionsService.save(wq);
            } else {
                exist.setWrongCount((exist.getWrongCount() == null ? 0 : exist.getWrongCount()) + 1);
                exist.setLastWrongAt(LocalDateTime.now());
                exist.setIsConsolidated(0);
                exist.setUpdatedAt(LocalDateTime.now());
                wrongQuestionsService.updateById(exist);
            }
        }

        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("question_id", attempt.getQuestionId());
        resp.put("is_correct", correct);
        resp.put("correct_answer", correctAnswer);
        resp.put("analysis", analysis);
        return ApiResponse.success(resp);
    }

    /**
     * 交卷
     * 前端：POST /practice/sessions/{id}/submit
     */
    @PostMapping("/sessions/{id}/submit")
    public ApiResponse<Void> submitSession(@PathVariable Long id) {
        practiceSessionsService.updateStatusById(id, 1); // 1 = submitted
        return ApiResponse.success(null, "已交卷");
    }

    @GetMapping("/sessions/{id}/result")
    public ApiResponse<Map<String, Object>> getSessionResult(@PathVariable Long id) {
        int total = practiceAttemptsService.countBySessionId(id);
        int correct = practiceAttemptsService.countCorrectBySessionId(id);
        return ApiResponse.success(Map.of("total", total, "correct", correct));
    }

    /* ============ 原有接口保留（Result→ApiResponse）============ */

    @Deprecated
    @GetMapping("/sessions/page")
    public ApiResponse<PageResult<PracticeSessions>> sessionsPage(
            BaseRequest request, Long bankId, Integer mode, Integer status, HttpServletRequest httpRequest) {
        Long userId = (Long) httpRequest.getAttribute("userId");
        if (userId == null) userId = 1L;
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
        Long userId = (Long) httpRequest.getAttribute("userId");
        if (userId == null) userId = 1L;
        return ApiResponse.success(practiceSessionsService.selectByUserId(userId));
    }

    /** 旧路径 PUT /sessions/{id}/status/{status} 保留兼容 */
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

    /** 旧路径 POST /practice/attempts 兼容 */
    @Deprecated
    @PostMapping("/attempts")
    public ApiResponse<Map<String, Object>> submitAttemptOld(
            @RequestBody PracticeAttempts attempt, HttpServletRequest httpRequest) {
        Long sid = attempt.getSessionId();
        if (sid == null) sid = 0L;
        return submitAnswer(sid, attempt, httpRequest);
    }

    @DeleteMapping("/sessions/{id}")
    public ApiResponse<Void> deleteSession(@PathVariable Long id) {
        practiceSessionsService.softDeleteById(id);
        return ApiResponse.success();
    }
}
