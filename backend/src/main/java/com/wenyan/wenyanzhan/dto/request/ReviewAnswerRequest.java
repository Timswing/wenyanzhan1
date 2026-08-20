package com.wenyan.wenyanzhan.dto.request;

/**
 * 复习任务作答请求。
 */
public record ReviewAnswerRequest(
        Boolean isCorrect,
        String requestId,
        Integer difficulty
) {
}
