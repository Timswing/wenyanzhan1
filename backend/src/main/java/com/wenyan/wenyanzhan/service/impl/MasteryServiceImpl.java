package com.wenyan.wenyanzhan.service.impl;

import com.wenyan.wenyanzhan.config.MasteryProperties;
import com.wenyan.wenyanzhan.dto.MasteryResult;
import com.wenyan.wenyanzhan.entity.UserWordProgress;
import com.wenyan.wenyanzhan.mapper.UserWordProgressMapper;
import com.wenyan.wenyanzhan.service.MasteryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * SM-2 改进版掌握度算法引擎实现
 * 严格遵循 mastery-algorithm.md 伪代码与数学定义
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MasteryServiceImpl implements MasteryService {

    private final UserWordProgressMapper userWordProgressMapper;
    private final MasteryProperties props;

    private static final double LN2 = Math.log(2);

    @Override
    public MasteryResult onFirstLearn(Long userId, Long wordId) {
        validateIds(userId, wordId);
        List<Integer> intervals = validatedIntervals();

        // 幂等：若已存在则直接返回当前记录
        UserWordProgress existing = userWordProgressMapper.selectByUserIdAndWordId(userId, wordId);
        if (existing != null) {
            return toResult(existing, 0.0);
        }

        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        int firstMastery = props.getFirstMastery();
        int firstIntervalDays = intervals.get(0);
        LocalDateTime nextReviewAt = now.plusDays(firstIntervalDays);

        UserWordProgress progress = new UserWordProgress();
        progress.setUserId(userId);
        progress.setWordId(wordId);
        progress.setMastery(firstMastery);
        progress.setIsWeak(0);
        progress.setLearnCount(1);
        progress.setErrorCount(0);
        progress.setStreak(0);
        progress.setLastLearnedAt(now);
        progress.setNextReviewAt(nextReviewAt);
        progress.setReviewIntervalDays(firstIntervalDays);
        progress.setStatus(1);
        progress.setCreatedAt(now);
        progress.setUpdatedAt(now);

        userWordProgressMapper.insert(progress);

        log.debug("onFirstLearn: userId={}, wordId={}, mastery={}, interval=1天", userId, wordId, firstMastery);
        return new MasteryResult(firstMastery, nextReviewAt, 0, 0, 0, 0, firstIntervalDays, 0.0);
    }

    @Override
    public MasteryResult onAnswer(Long userId, Long wordId, boolean isCorrect, Integer difficulty) {
        validateIds(userId, wordId);
        validateDifficulty(difficulty);

        // 1. 读取现有进度
        UserWordProgress progress = userWordProgressMapper.selectByUserIdAndWordId(userId, wordId);
        if (progress == null) {
            throw new IllegalStateException(
                    String.format("用户 %d 对词条 %d 尚未初始化学习进度，请先调用 onFirstLearn", userId, wordId));
        }

        List<Integer> intervals = validatedIntervals();
        int maxIndex = intervals.size() - 1;
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);

        // 2. 读取当前状态
        double currentMastery = progress.getMastery() != null ? progress.getMastery() : 0.0;
        int currentStreak = progress.getStreak() != null ? progress.getStreak() : 0;
        int currentErrorCount = progress.getErrorCount() != null ? progress.getErrorCount() : 0;
        int currentIntervalIndex = intervalIndexOf(progress.getReviewIntervalDays(), intervals);
        int currentIsWeak = progress.getIsWeak() != null ? progress.getIsWeak() : 0;
        LocalDateTime lastLearnedAt = progress.getLastLearnedAt();

        // 防御性：确保 intervalIndex 在合法范围内
        if (currentIntervalIndex < 0) {
            currentIntervalIndex = 0;
        }
        if (currentIntervalIndex > maxIndex) {
            currentIntervalIndex = maxIndex;
        }

        // 3. 时间衰减（§1.6.3）：答题前先扣
        double timeDecay = 0.0;
        double masteryAfterDecay = currentMastery;
        if (lastLearnedAt != null) {
            long daysSinceLast = ChronoUnit.DAYS.between(lastLearnedAt.toLocalDate(), now.toLocalDate());
            int expectedDays = intervals.get(currentIntervalIndex);
            long overdueDays = Math.max(0, daysSinceLast - expectedDays);
            timeDecay = overdueDays * props.getTimeDecayPerDay();
            masteryAfterDecay = Math.max(0.0, currentMastery - timeDecay);
        }

        // 4. 答对/答错升降（§1.6.4 / §1.6.5）
        double newMastery;
        int newStreak;
        int newErrorCount;
        int newIntervalIndex;

        if (isCorrect) {
            // 答对：g = G * (d/3) * (1 + log2(s+1))
            double difficultyWeight = difficulty / 3.0;
            double streakWeight = 1.0 + (Math.log(currentStreak + 1) / LN2);
            double gain = props.getBaseGain() * difficultyWeight * streakWeight;
            newMastery = Math.min(100.0, masteryAfterDecay + gain);
            newStreak = currentStreak + 1;
            newErrorCount = currentErrorCount;
            // 间隔前进一步，封顶
            newIntervalIndex = Math.min(currentIntervalIndex + 1, maxIndex);
        } else {
            // 答错：ℓ = Λ * ((6-d)/3)
            double lossDifficultyWeight = (6.0 - difficulty) / 3.0;
            double loss = props.getWrongDecay() * lossDifficultyWeight;
            newMastery = Math.max(0.0, masteryAfterDecay - loss);
            // streak 减 1，不小于 0（§1.5）
            newStreak = Math.max(0, currentStreak - 1);
            newErrorCount = currentErrorCount + 1;
            // 间隔回退（§2.2）
            newIntervalIndex = Math.max(0, currentIntervalIndex - props.getRollbackSteps());
        }

        // round to 2 decimal places then store as integer (DB TINYINT)
        double roundedMastery = BigDecimal.valueOf(newMastery).setScale(2, RoundingMode.HALF_UP).doubleValue();
        int finalMastery = (int) Math.round(roundedMastery);
        // clamp [0, 100]
        finalMastery = Math.max(0, Math.min(100, finalMastery));

        int newIntervalDays = intervals.get(newIntervalIndex);
        LocalDateTime nextReviewAt = now.plusDays(newIntervalDays);

        // 5. 薄弱标识判定（§3，方案B：先解除后触发）
        int newIsWeak;
        if (currentIsWeak == 1 && finalMastery >= props.getWeakReleaseThreshold()) {
            // 4a. 解除：当前薄弱 且 掌握度达标 → 解除 + 重置错误计数
            newIsWeak = 0;
            newErrorCount = 0;
        } else {
            // 4b. 触发检查
            if (newErrorCount >= props.getWeakErrorThreshold()) {
                newIsWeak = 1;
            } else if (finalMastery < props.getWeakMasteryThreshold()) {
                newIsWeak = 1;
            } else {
                // 4c. 保持现状
                newIsWeak = currentIsWeak;
            }
        }

        // 6. 状态判定：达到掌握阈值则标记已掌握
        int newStatus = finalMastery >= props.getMasteredThreshold() ? 2 : 1;

        // 7. 持久化（单条 UPDATE）
        userWordProgressMapper.updateProgress(
                userId, wordId,
                finalMastery, newIsWeak,
                newErrorCount, newStreak,
                now, nextReviewAt,
                newIntervalDays, newStatus
        );

        double timeDecayApplied = BigDecimal.valueOf(timeDecay).setScale(2, RoundingMode.HALF_UP).doubleValue();

        log.debug("onAnswer: userId={}, wordId={}, correct={}, difficulty={}, mastery={}->{} (decay={}), " +
                        "streak={}->{}, error={}->{}, intervalIndex={}->{}, isWeak={}",
                userId, wordId, isCorrect, difficulty,
                currentMastery, finalMastery, timeDecayApplied,
                currentStreak, newStreak, currentErrorCount, newErrorCount,
                currentIntervalIndex, newIntervalIndex, newIsWeak);

        return new MasteryResult(finalMastery, nextReviewAt, newIsWeak,
                newStreak, newErrorCount, newIntervalIndex, newIntervalDays, timeDecayApplied);
    }

    private MasteryResult toResult(UserWordProgress p, double timeDecay) {
        return new MasteryResult(
                p.getMastery(),
                p.getNextReviewAt(),
                p.getIsWeak(),
                p.getStreak(),
                p.getErrorCount(),
                intervalIndexOf(p.getReviewIntervalDays(), validatedIntervals()),
                p.getReviewIntervalDays(),
                timeDecay
        );
    }

    private void validateIds(Long userId, Long wordId) {
        if (userId == null || userId <= 0) {
            throw new IllegalArgumentException("userId 必须为正整数");
        }
        if (wordId == null || wordId <= 0) {
            throw new IllegalArgumentException("wordId 必须为正整数");
        }
    }

    private void validateDifficulty(Integer difficulty) {
        if (difficulty == null || difficulty < 1 || difficulty > 5) {
            throw new IllegalArgumentException("difficulty 必须在 1 到 5 之间");
        }
    }

    private List<Integer> validatedIntervals() {
        List<Integer> intervals = props.getIntervals();
        if (intervals == null || intervals.isEmpty()) {
            throw new IllegalStateException("mastery.intervals 不能为空");
        }
        int previous = 0;
        for (Integer interval : intervals) {
            if (interval == null || interval <= 0 || interval <= previous) {
                throw new IllegalStateException("mastery.intervals 必须是严格递增的正整数列表");
            }
            previous = interval;
        }
        return intervals;
    }

    private int intervalIndexOf(Integer intervalDays, List<Integer> intervals) {
        if (intervalDays == null) {
            return 0;
        }
        int exact = intervals.indexOf(intervalDays);
        if (exact >= 0) {
            return exact;
        }
        int closest = 0;
        for (int i = 0; i < intervals.size(); i++) {
            if (intervals.get(i) <= intervalDays) {
                closest = i;
            } else {
                break;
            }
        }
        return closest;
    }
}
