package com.wenyan.wenyanzhan.service.impl;

import com.wenyan.wenyanzhan.dto.LearnResult;
import com.wenyan.wenyanzhan.dto.MasteryResult;
import com.wenyan.wenyanzhan.entity.UserWordProgress;
import com.wenyan.wenyanzhan.service.LearningEventsService;
import com.wenyan.wenyanzhan.service.LearningFlowService;
import com.wenyan.wenyanzhan.service.MasteryService;
import com.wenyan.wenyanzhan.service.UserWordProgressService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Map;

/**
 * 学习流程编排服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class LearningFlowServiceImpl implements LearningFlowService {

    private final MasteryService masteryService;
    private final UserWordProgressService userWordProgressService;
    private final LearningEventsService learningEventsService;

    @Override
    @Transactional
    public LearnResult learnWord(Long userId, Long wordId, String requestId) {
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);

        UserWordProgress existing = userWordProgressService.selectByUserIdAndWordId(userId, wordId);

        final Integer mastery;
        final Integer learnCount;
        final LocalDateTime nextReviewAt;

        if (existing == null) {
            // 首次学习：调用掌握度算法初始化（mastery=20, is_weak=0, interval=1天, learn_count=1 等）
            MasteryResult mr = masteryService.onFirstLearn(userId, wordId);
            mastery = mr.mastery();
            nextReviewAt = mr.nextReviewAt();
            learnCount = 1;
            log.debug("learnWord: first learn, userId={}, wordId={}, mastery={}", userId, wordId, mastery);
        } else {
            // 已存在：仅增加学习次数并刷新最后学习时间，不改变掌握度/间隔等
            userWordProgressService.incrementLearnCount(userId, wordId, now);
            UserWordProgress updated = userWordProgressService.selectByUserIdAndWordId(userId, wordId);
            if (updated == null) {
                throw new IllegalStateException("学习进度更新后未能读取");
            }
            mastery = updated.getMastery();
            learnCount = updated.getLearnCount();
            nextReviewAt = updated.getNextReviewAt();
            log.debug("learnWord: re-learn, userId={}, wordId={}, learnCount={}", userId, wordId, learnCount);
        }

        // 埋点（best-effort：失败仅 log.warn，不阻断主业务）
        learningEventsService.record(userId, "word_learn", "word", wordId,
                Map.of("source", "manual"), requestId);

        return new LearnResult(wordId, mastery, learnCount, nextReviewAt);
    }
}
