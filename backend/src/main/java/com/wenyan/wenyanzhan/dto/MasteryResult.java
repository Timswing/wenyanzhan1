package com.wenyan.wenyanzhan.dto;

import java.time.LocalDateTime;

/**
 * 掌握度算法计算结果
 */
public record MasteryResult(
        Integer mastery,
        LocalDateTime nextReviewAt,
        Integer isWeak,
        Integer streak,
        Integer errorCount,
        Integer intervalIndex,
        Integer reviewIntervalDays,
        Double timeDecayApplied
) {
}
