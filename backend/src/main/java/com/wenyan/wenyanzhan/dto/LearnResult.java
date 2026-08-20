package com.wenyan.wenyanzhan.dto;

import java.time.LocalDateTime;

/**
 * 标记"已学"接口的返回结果
 */
public record LearnResult(
        Long wordId,
        Integer mastery,
        Integer learnCount,
        LocalDateTime nextReviewAt
) {
}
