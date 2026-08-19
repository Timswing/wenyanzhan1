package com.wenyan.wenyanzhan.service.impl;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.wenyan.wenyanzhan.common.ApiResultCode;
import com.wenyan.wenyanzhan.common.BusinessException;
import com.wenyan.wenyanzhan.dto.request.PracticeCreateRequest;
import com.wenyan.wenyanzhan.dto.response.PracticeQuestionDTO;
import com.wenyan.wenyanzhan.entity.PracticeAttempts;
import com.wenyan.wenyanzhan.entity.PracticeSessionItems;
import com.wenyan.wenyanzhan.entity.PracticeSessions;
import com.wenyan.wenyanzhan.entity.QuestionOptions;
import com.wenyan.wenyanzhan.entity.Questions;
import com.wenyan.wenyanzhan.entity.WrongQuestions;
import com.wenyan.wenyanzhan.mapper.PracticeAttemptsMapper;
import com.wenyan.wenyanzhan.mapper.PracticeSessionItemsMapper;
import com.wenyan.wenyanzhan.service.AnswerJudgeService;
import com.wenyan.wenyanzhan.service.PracticeAttemptsService;
import com.wenyan.wenyanzhan.service.PracticeFlowService;
import com.wenyan.wenyanzhan.service.PracticeSessionsService;
import com.wenyan.wenyanzhan.service.QuestionOptionsService;
import com.wenyan.wenyanzhan.service.QuestionsService;
import com.wenyan.wenyanzhan.service.WrongQuestionsService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 练习四模式抽题 + 题目快照 + 幂等判分 + 错题本联动编排实现。
 */
@Service
@RequiredArgsConstructor
public class PracticeFlowServiceImpl implements PracticeFlowService {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private static final int DEFAULT_LIMIT = 10;
    private static final int MAX_LIMIT = 50;

    private final PracticeSessionsService practiceSessionsService;
    private final PracticeSessionItemsMapper practiceSessionItemsMapper;
    private final PracticeAttemptsService practiceAttemptsService;
    private final PracticeAttemptsMapper practiceAttemptsMapper;
    private final QuestionsService questionsService;
    private final QuestionOptionsService questionOptionsService;
    private final WrongQuestionsService wrongQuestionsService;
    private final AnswerJudgeService answerJudgeService;

    @Value("${wrong.consolidate-threshold:2}")
    private int consolidateThreshold;

    @Override
    @Transactional
    public PracticeSessions createSession(PracticeCreateRequest req, Long userId) {
        Integer mode = req.getMode();
        if (mode == null || mode < 1 || mode > 4) {
            throw new BusinessException(ApiResultCode.PARAM_INVALID);
        }
        int limit = (req.getLimit() == null || req.getLimit() <= 0)
                ? DEFAULT_LIMIT : Math.min(req.getLimit(), MAX_LIMIT);

        List<Questions> picked = pickQuestions(req, userId, limit);
        if (picked.isEmpty()) {
            throw new BusinessException(ApiResultCode.NOT_FOUND.getCode(), "该筛选条件下无可用题目");
        }

        PracticeSessions s = new PracticeSessions();
        s.setUserId(userId);
        s.setMode(mode);
        s.setBankId(req.getBankId());
        s.setStatus(0);
        s.setStartedAt(LocalDateTime.now());
        s.setCreatedAt(LocalDateTime.now());
        practiceSessionsService.save(s);
        persistSnapshot(s.getId(), picked);
        return s;
    }

    @Override
    public List<PracticeQuestionDTO> listQuestions(Long sessionId, Long userId) {
        List<PracticeSessionItems> items = practiceSessionItemsMapper.selectBySessionIdOrderBySequence(sessionId);
        Set<Long> answeredItemIds = new HashSet<>();
        for (PracticeAttempts a : practiceAttemptsService.selectBySessionId(sessionId)) {
            if (a.getSessionItemId() != null) {
                answeredItemIds.add(a.getSessionItemId());
            }
        }
        List<PracticeQuestionDTO> result = new ArrayList<>();
        for (PracticeSessionItems item : items) {
            PracticeQuestionDTO dto = new PracticeQuestionDTO();
            dto.setId(item.getQuestionId());
            dto.setSessionItemId(item.getId());
            dto.setStem(item.getStem());
            dto.setQuestionType(item.getQuestionType());
            dto.setAnswerType(item.getAnswerType());
            dto.setOptions(parseOptionVos(item.getOptionsJson()));
            boolean answered = answeredItemIds.contains(item.getId());
            dto.setAnswered(answered);
            if (answered) {
                dto.setAnswer(item.getAnswer());
                dto.setAnalysis(item.getAnalysis());
            }
            result.add(dto);
        }
        return result;
    }

    @Override
    @Transactional
    public Map<String, Object> submitAnswer(Long sessionId, Long sessionItemId,
                                            String userAnswer, String requestId,
                                            Integer durationMs, Long userId) {
        if (requestId == null || requestId.isBlank()) {
            throw new BusinessException(ApiResultCode.PARAM_INVALID.getCode(), "缺少 request_id");
        }
        PracticeSessionItems item = practiceSessionItemsMapper.selectByIdAndSession(sessionItemId, sessionId);
        if (item == null) {
            throw new BusinessException(ApiResultCode.PARAM_INVALID.getCode(), "会话题目不存在");
        }

        PracticeAttempts existing = practiceAttemptsMapper.selectByIdem(sessionId, sessionItemId, requestId);
        if (existing != null) {
            AnswerJudgeService.JudgeResult rr = answerJudgeService.judge(item, existing.getUserAnswer());
            return resultMap(item, Integer.valueOf(1).equals(existing.getIsCorrect()), rr.getStandardAnswer());
        }

        AnswerJudgeService.JudgeResult r = answerJudgeService.judge(item, userAnswer);
        PracticeAttempts a = new PracticeAttempts();
        a.setSessionId(sessionId);
        a.setSessionItemId(sessionItemId);
        a.setQuestionId(item.getQuestionId());
        a.setUserAnswer(userAnswer);
        a.setIsCorrect(r.isCorrect() ? 1 : 0);
        a.setDurationMs(durationMs);
        a.setFeedbackAt(LocalDateTime.now());
        a.setRequestId(requestId);
        a.setCreatedAt(LocalDateTime.now());
        try {
            practiceAttemptsService.save(a);
        } catch (DuplicateKeyException e) {
            PracticeAttempts dup = practiceAttemptsMapper.selectByIdem(sessionId, sessionItemId, requestId);
            if (dup != null) {
                AnswerJudgeService.JudgeResult rr = answerJudgeService.judge(item, dup.getUserAnswer());
                return resultMap(item, Integer.valueOf(1).equals(dup.getIsCorrect()), rr.getStandardAnswer());
            }
            throw e;
        }

        handleWrongQuestion(userId, item.getQuestionId(), r.isCorrect());
        // TODO LearningEventsService.record(userId, "practice_answer", "question", item.getQuestionId(), payload, requestId)

        return resultMap(item, r.isCorrect(), r.getStandardAnswer());
    }

    @Override
    @Transactional
    public void submitSession(Long sessionId, Long userId) {
        PracticeSessions s = practiceSessionsService.getById(sessionId);
        if (s == null) {
            throw new BusinessException(ApiResultCode.NOT_FOUND);
        }
        int total = practiceAttemptsService.countBySessionId(sessionId);
        int correct = practiceAttemptsService.countCorrectBySessionId(sessionId);
        int score = total == 0 ? 0 : (int) Math.round(correct * 100.0 / total);
        s.setScore(BigDecimal.valueOf(score));
        s.setSubmittedAt(LocalDateTime.now());
        s.setStatus(1);
        practiceSessionsService.updateById(s);
    }

    @Override
    @Transactional
    public void persistSnapshot(Long sessionId, List<Questions> questions) {
        if (questions == null) {
            return;
        }
        int seq = 0;
        for (Questions q : questions) {
            PracticeSessionItems item = new PracticeSessionItems();
            item.setSessionId(sessionId);
            item.setSequence(seq++);
            item.setQuestionId(q.getId());
            item.setStem(q.getStem());
            item.setQuestionType(q.getQuestionType());
            item.setAnswerType(q.getAnswerType());
            item.setDifficulty(q.getDifficulty());
            item.setContentVersion(q.getContentVersion());
            item.setAnswer(q.getAnswer());
            item.setAnswerRegex(q.getAnswerRegex());
            item.setAnswerKey(q.getAnswerKey());
            item.setAnalysis(q.getAnalysis());
            item.setOptionsJson(serializeOptions(
                    questionOptionsService.selectByQuestionIdOrderBySequence(q.getId())));
            item.setCreatedAt(LocalDateTime.now());
            practiceSessionItemsMapper.insert(item);
        }
    }

    /* ==================== 私有：抽题 ==================== */

    private List<Questions> pickQuestions(PracticeCreateRequest req, Long userId, int limit) {
        switch (req.getMode()) {
            case 1: {
                List<Questions> list = filterPublished(req.getBankId() != null
                        ? questionsService.selectByBankId(req.getBankId())
                        : questionsService.list());
                list.sort(Comparator.comparing(Questions::getId, Comparator.nullsLast(Comparator.naturalOrder())));
                return list.subList(0, Math.min(limit, list.size()));
            }
            case 2: {
                List<Questions> list = filterPublished(req.getBankId() != null
                        ? questionsService.selectByBankId(req.getBankId())
                        : questionsService.list());
                Collections.shuffle(list);
                return list.subList(0, Math.min(limit, list.size()));
            }
            case 3: {
                List<Questions> list = selectSpecial(req);
                if (list.isEmpty()) {
                    throw new BusinessException(ApiResultCode.NOT_FOUND.getCode(), "该筛选条件下无可用题目");
                }
                Collections.shuffle(list);
                return list.subList(0, Math.min(limit, list.size()));
            }
            case 4:
                return pickWrongRetry(userId, req, limit);
            default:
                throw new BusinessException(ApiResultCode.PARAM_INVALID);
        }
    }

    private List<Questions> selectSpecial(PracticeCreateRequest req) {
        Map<Long, Questions> byId = new LinkedHashMap<>();
        if (req.getUnitId() != null) {
            for (Questions q : filterPublished(questionsService.selectByUnitId(req.getUnitId()))) {
                if (q.getId() != null) byId.put(q.getId(), q);
            }
        }
        if (req.getQuestionType() != null && !req.getQuestionType().isBlank()) {
            for (Questions q : filterPublished(questionsService.selectByQuestionType(req.getQuestionType()))) {
                if (q.getId() != null) byId.put(q.getId(), q);
            }
        }
        if (byId.isEmpty() && req.getBankId() != null) {
            for (Questions q : filterPublished(questionsService.selectByBankId(req.getBankId()))) {
                if (q.getId() != null) byId.put(q.getId(), q);
            }
        }
        return new ArrayList<>(byId.values());
    }

    private List<Questions> pickWrongRetry(Long userId, PracticeCreateRequest req, int limit) {
        List<Long> notConsolidated = new ArrayList<>();
        for (WrongQuestions w : wrongQuestionsService.selectByUserId(userId)) {
            if (w.getQuestionId() != null && !Integer.valueOf(1).equals(w.getIsConsolidated())) {
                notConsolidated.add(w.getQuestionId());
            }
        }
        List<Questions> result = new ArrayList<>();
        if (!notConsolidated.isEmpty()) {
            List<Questions> qs = filterPublished(questionsService.selectByIds(notConsolidated));
            qs.sort(Comparator.comparing(Questions::getId, Comparator.nullsLast(Comparator.naturalOrder())));
            result.addAll(qs);
        }
        if (result.size() < limit) {
            Set<Long> existing = result.stream().map(Questions::getId)
                    .filter(Objects::nonNull).collect(Collectors.toSet());
            List<Questions> full = filterPublished(req.getBankId() != null
                    ? questionsService.selectByBankId(req.getBankId())
                    : questionsService.list());
            full.sort(Comparator.comparing(Questions::getId, Comparator.nullsLast(Comparator.naturalOrder())));
            for (Questions q : full) {
                if (result.size() >= limit) break;
                if (q.getId() != null && !existing.contains(q.getId())) {
                    result.add(q);
                }
            }
        }
        return result;
    }

    private List<Questions> filterPublished(List<Questions> list) {
        if (list == null) {
            return new ArrayList<>();
        }
        return list.stream()
                .filter(q -> q.getStatus() == null || q.getStatus() == 1)
                .collect(Collectors.toList());
    }

    /* ==================== 私有：快照 JSON ==================== */

    private String serializeOptions(List<QuestionOptions> opts) {
        List<Map<String, Object>> list = new ArrayList<>();
        if (opts != null) {
            for (int i = 0; i < opts.size(); i++) {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("key", String.valueOf((char) ('A' + i)));
                m.put("text", opts.get(i).getOptionText());
                m.put("is_correct", opts.get(i).getIsCorrect());
                list.add(m);
            }
        }
        try {
            return MAPPER.writeValueAsString(list);
        } catch (Exception e) {
            return "[]";
        }
    }

    private List<PracticeQuestionDTO.OptionVO> parseOptionVos(String optionsJson) {
        List<PracticeQuestionDTO.OptionVO> result = new ArrayList<>();
        if (optionsJson == null || optionsJson.isBlank()) {
            return result;
        }
        try {
            OptionVoJson[] arr = MAPPER.readValue(optionsJson, OptionVoJson[].class);
            for (OptionVoJson o : arr) {
                PracticeQuestionDTO.OptionVO vo = new PracticeQuestionDTO.OptionVO();
                vo.setKey(o.key);
                vo.setText(o.text);
                result.add(vo);
            }
        } catch (Exception ignored) {
            // options_json 非法时返回空选项
        }
        return result;
    }

    /* ==================== 私有：结果/错题 ==================== */

    private Map<String, Object> resultMap(PracticeSessionItems item, boolean isCorrect, String standardAnswer) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("question_id", item.getQuestionId());
        m.put("session_item_id", item.getId());
        m.put("is_correct", isCorrect);
        m.put("correct_answer", standardAnswer);
        m.put("analysis", item.getAnalysis());
        return m;
    }

    private void handleWrongQuestion(Long userId, Long questionId, boolean correct) {
        if (questionId == null) {
            return;
        }
        WrongQuestions wrong = wrongQuestionsService.selectByUserIdAndQuestionId(userId, questionId);
        if (!correct) {
            if (wrong == null) {
                WrongQuestions wq = new WrongQuestions();
                wq.setUserId(userId);
                wq.setQuestionId(questionId);
                wq.setWrongCount(1);
                wq.setCorrectCount(0);
                wq.setIsConsolidated(0);
                wq.setLastWrongAt(LocalDateTime.now());
                wq.setCreatedAt(LocalDateTime.now());
                wq.setUpdatedAt(LocalDateTime.now());
                wrongQuestionsService.save(wq);
            } else {
                wrongQuestionsService.incrementWrongCount(userId, questionId, LocalDateTime.now());
            }
        } else if (wrong != null) {
            wrongQuestionsService.incrementCorrectCount(userId, questionId);
            WrongQuestions updated = wrongQuestionsService.selectByUserIdAndQuestionId(userId, questionId);
            if (updated != null && updated.getCorrectCount() != null
                    && updated.getCorrectCount() >= consolidateThreshold) {
                wrongQuestionsService.updateConsolidatedStatus(updated.getId(), 1);
            }
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private static class OptionVoJson {
        @JsonProperty("key")
        String key;
        @JsonProperty("text")
        String text;
    }
}