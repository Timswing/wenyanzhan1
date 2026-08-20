package com.wenyan.wenyanzhan.dto.response;

import java.time.LocalDateTime;

/**
 * 复习作答后的掌握度摘要。
 */
public record ReviewAnswerResult(
        Long taskId,
        Integer mastery,
        LocalDateTime nextReviewAt,
        Integer isWeak
) {
}
