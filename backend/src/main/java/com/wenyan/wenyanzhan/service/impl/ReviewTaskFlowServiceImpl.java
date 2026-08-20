package com.wenyan.wenyanzhan.service.impl;

import com.wenyan.wenyanzhan.common.ApiResultCode;
import com.wenyan.wenyanzhan.common.BusinessException;
import com.wenyan.wenyanzhan.config.MasteryProperties;
import com.wenyan.wenyanzhan.dto.MasteryResult;
import com.wenyan.wenyanzhan.dto.request.ReviewAnswerRequest;
import com.wenyan.wenyanzhan.dto.response.ReviewAnswerResult;
import com.wenyan.wenyanzhan.dto.response.ReviewGenerationSummary;
import com.wenyan.wenyanzhan.entity.ReviewTasks;
import com.wenyan.wenyanzhan.entity.UserWordProgress;
import com.wenyan.wenyanzhan.entity.WrongQuestions;
import com.wenyan.wenyanzhan.mapper.ReviewTasksMapper;
import com.wenyan.wenyanzhan.mapper.UserWordProgressMapper;
import com.wenyan.wenyanzhan.mapper.WrongQuestionsMapper;
import com.wenyan.wenyanzhan.service.LearningEventsService;
import com.wenyan.wenyanzhan.service.MasteryService;
import com.wenyan.wenyanzhan.service.ReviewTaskFlowService;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class ReviewTaskFlowServiceImpl implements ReviewTaskFlowService {

    private static final String OBJECT_TYPE_WORD = "word";
    private static final int DEFAULT_DIFFICULTY = 3;

    private final ReviewTasksMapper reviewTasksMapper;
    private final UserWordProgressMapper userWordProgressMapper;
    private final WrongQuestionsMapper wrongQuestionsMapper;
    private final MasteryService masteryService;
    private final LearningEventsService learningEventsService;
    private final MasteryProperties properties;

    @Override
    @Transactional
    public List<ReviewTasks> refreshTasks(Long userId) {
        validatePositive(userId, "userId");
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        reviewTasksMapper.updateExpiredStatus(now.toLocalDate().atStartOfDay());
        return generateForUser(userId, now).pendingTasks();
    }

    @Override
    @Transactional
    public ReviewGenerationSummary generateTasksForAllDueUsers() {
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        reviewTasksMapper.updateExpiredStatus(now.toLocalDate().atStartOfDay());
        List<Long> userIds = userWordProgressMapper.selectDistinctDueUserIds(now);
        int generated = 0;
        int pending = 0;
        for (Long userId : userIds) {
            GenerationResult result = generateForUser(userId, now);
            generated += result.generatedCount();
            pending += result.pendingTasks().size();
        }
        return new ReviewGenerationSummary(userIds.size(), generated, pending);
    }

    @Override
    @Transactional
    public ReviewAnswerResult answerTask(Long userId, Long taskId, ReviewAnswerRequest request) {
        validatePositive(userId, "userId");
        validatePositive(taskId, "taskId");
        validateAnswerRequest(request);

        ReviewTasks task = reviewTasksMapper.selectByIdAndUserIdForUpdate(taskId, userId);
        if (task == null) {
            throw new BusinessException(ApiResultCode.FORBIDDEN);
        }
        if (Objects.equals(task.getStatus(), 1)) {
            if (Objects.equals(task.getRequestId(), request.requestId())) {
                return currentResult(task);
            }
            throw new BusinessException(ApiResultCode.DUPLICATE_OPERATION);
        }
        if (!Objects.equals(task.getStatus(), 0)) {
            throw new BusinessException(ApiResultCode.FORBIDDEN.getCode(), "该复习任务已不可作答");
        }
        if (!OBJECT_TYPE_WORD.equals(task.getObjectType())) {
            throw new BusinessException(ApiResultCode.PARAM_INVALID.getCode(), "当前仅支持词条复习任务");
        }

        UserWordProgress oldProgress = userWordProgressMapper.selectByUserIdAndWordId(userId, task.getObjectId());
        if (oldProgress == null) {
            throw new BusinessException(ApiResultCode.NOT_FOUND.getCode(), "词条学习进度不存在");
        }
        int oldMastery = defaultInt(oldProgress.getMastery());
        int difficulty = request.difficulty() == null ? DEFAULT_DIFFICULTY : request.difficulty();
        MasteryResult masteryResult = masteryService.onAnswer(
                userId, task.getObjectId(), request.isCorrect(), difficulty);

        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        if (!request.isCorrect()) {
            upsertWrongQuestion(userId, task.getObjectId(), now);
        }
        if (reviewTasksMapper.completeTask(taskId, userId, now, request.requestId()) != 1) {
            throw new BusinessException(ApiResultCode.DUPLICATE_OPERATION);
        }

        learningEventsService.record(
                userId,
                "review_answer",
                OBJECT_TYPE_WORD,
                task.getObjectId(),
                Map.of(
                        "isCorrect", request.isCorrect(),
                        "oldMastery", oldMastery,
                        "mastery", masteryResult.mastery(),
                        "nextReviewAt", masteryResult.nextReviewAt().toString(),
                        "isWeak", masteryResult.isWeak()),
                request.requestId());

        return new ReviewAnswerResult(
                taskId,
                masteryResult.mastery(),
                masteryResult.nextReviewAt(),
                masteryResult.isWeak());
    }

    private GenerationResult generateForUser(Long userId, LocalDateTime now) {
        List<UserWordProgress> dueProgress = userWordProgressMapper.selectDueReviewByUserId(userId, now);
        List<Candidate> candidates = new ArrayList<>();
        LocalDate today = now.toLocalDate();
        for (UserWordProgress progress : dueProgress) {
            if (progress.getWordId() == null || progress.getNextReviewAt() == null) {
                continue;
            }
            if (reviewTasksMapper.countPendingByObject(userId, OBJECT_TYPE_WORD, progress.getWordId()) > 0) {
                continue;
            }
            long overdueDays = Math.max(0,
                    ChronoUnit.DAYS.between(progress.getNextReviewAt().toLocalDate(), today));
            double rawPriority = properties.getPriorityW1() * overdueDays
                    + properties.getPriorityW2() * Math.log(1.0 + defaultInt(progress.getErrorCount()))
                    + properties.getPriorityW3() * (100 - clampMastery(progress.getMastery()));
            long roundedPriority = Math.round(rawPriority);
            // review_tasks.priority is a signed TINYINT in the baseline schema.
            int safePriority = (int) Math.max(0, Math.min(127, roundedPriority));
            candidates.add(new Candidate(progress, safePriority));
        }

        candidates.sort(Comparator.comparingInt(Candidate::priority).reversed());
        int limit = Math.min(Math.max(0, properties.getDailyTaskLimit()), candidates.size());
        int generated = 0;
        for (Candidate candidate : candidates.subList(0, limit)) {
            ReviewTasks task = new ReviewTasks();
            task.setUserId(userId);
            task.setObjectType(OBJECT_TYPE_WORD);
            task.setObjectId(candidate.progress().getWordId());
            task.setDueAt(candidate.progress().getNextReviewAt());
            task.setPriority(candidate.priority());
            task.setStatus(0);
            task.setSource("system_scheduled");
            task.setCreatedAt(now);
            task.setUpdatedAt(now);
            try {
                generated += reviewTasksMapper.insert(task);
            } catch (DuplicateKeyException ignored) {
                // 并发刷新由 uk_task_pending 作最后一道幂等保障。
            }
        }
        return new GenerationResult(generated,
                reviewTasksMapper.selectPendingByUserIdOrderByDueAt(userId));
    }

    private ReviewAnswerResult currentResult(ReviewTasks task) {
        UserWordProgress progress = userWordProgressMapper.selectByUserIdAndWordId(
                task.getUserId(), task.getObjectId());
        if (progress == null) {
            throw new BusinessException(ApiResultCode.NOT_FOUND.getCode(), "词条学习进度不存在");
        }
        return new ReviewAnswerResult(
                task.getId(),
                defaultInt(progress.getMastery()),
                progress.getNextReviewAt(),
                defaultInt(progress.getIsWeak()));
    }

    private void upsertWrongQuestion(Long userId, Long objectId, LocalDateTime now) {
        WrongQuestions existing = wrongQuestionsMapper.selectByUserIdAndQuestionId(userId, objectId);
        if (existing == null) {
            WrongQuestions wrong = new WrongQuestions();
            wrong.setUserId(userId);
            wrong.setQuestionId(objectId);
            wrong.setWrongCount(1);
            wrong.setIsConsolidated(0);
            wrong.setLastWrongAt(now);
            wrong.setCreatedAt(now);
            wrong.setUpdatedAt(now);
            try {
                wrongQuestionsMapper.insert(wrong);
            } catch (DuplicateKeyException ignored) {
                wrongQuestionsMapper.incrementWrongCount(userId, objectId, now);
            }
        } else {
            wrongQuestionsMapper.incrementWrongCount(userId, objectId, now);
        }
    }

    private void validateAnswerRequest(ReviewAnswerRequest request) {
        if (request == null || request.isCorrect() == null) {
            throw new BusinessException(ApiResultCode.PARAM_INVALID.getCode(), "is_correct 不能为空");
        }
        if (request.requestId() == null || request.requestId().isBlank()
                || request.requestId().length() > 64) {
            throw new BusinessException(ApiResultCode.PARAM_INVALID.getCode(), "request_id 不能为空且长度不超过 64");
        }
        if (request.difficulty() != null
                && (request.difficulty() < 1 || request.difficulty() > 5)) {
            throw new BusinessException(ApiResultCode.PARAM_INVALID.getCode(), "difficulty 必须在 1 到 5 之间");
        }
    }

    private void validatePositive(Long value, String name) {
        if (value == null || value <= 0) {
            throw new BusinessException(ApiResultCode.PARAM_INVALID.getCode(), name + " 必须为正整数");
        }
    }

    private int clampMastery(Integer mastery) {
        return Math.max(0, Math.min(100, defaultInt(mastery)));
    }

    private int defaultInt(Integer value) {
        return value == null ? 0 : value;
    }

    private record Candidate(UserWordProgress progress, int priority) {
    }

    private record GenerationResult(int generatedCount, List<ReviewTasks> pendingTasks) {
    }
}
