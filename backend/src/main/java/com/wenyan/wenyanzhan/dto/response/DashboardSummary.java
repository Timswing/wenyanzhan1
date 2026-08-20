package com.wenyan.wenyanzhan.dto.response;

/**
 * 学生首页聚合指标。
 */
public record DashboardSummary(
        int todayDueCount,
        int todayLearnedWords,
        int masteredWords,
        int totalWords,
        int streakDays
) {
}
