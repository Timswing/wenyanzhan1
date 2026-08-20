package com.wenyan.wenyanzhan.dto.response;

/**
 * 全量复习任务生成摘要，用于定时任务执行记录。
 */
public record ReviewGenerationSummary(
        int userCount,
        int generatedCount,
        int pendingCount
) {
}
