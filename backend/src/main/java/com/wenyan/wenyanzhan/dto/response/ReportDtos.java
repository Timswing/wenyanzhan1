package com.wenyan.wenyanzhan.dto.response;

import java.util.List;

/**
 * 统计报表 DTO 容器。
 * 各 record 字段名与前端 mock/data 中的报表结构对齐（jackson SNAKE_CASE 序列化）。
 */
public final class ReportDtos {

    private ReportDtos() {
    }

    /* ============ 训练报告 ============ */

    /** 训练报告总览 */
    public record PracticeOverview(int totalQuestions, int avgAccuracy, int totalMinutes, int streakDays) {
    }

    /** 条形图数据项 */
    public record BarItem(String label, int value, int count) {
    }

    public record PracticeReport(PracticeOverview overview,
                                 List<BarItem> byType,
                                 List<BarItem> byKnowledge,
                                 List<BarItem> byArticle,
                                 List<BarItem> byTime) {
    }

    /* ============ 背诵报告 ============ */

    public record RecitationStats(int completion, int blankAccuracy, int readingMinutes, int practiceCount) {
    }

    public record RecitationError(int id, String sentence, String errorBlank, String correctAnswer, int errorCount) {
    }

    public record RecitationSuggestion(int id, String type, String title, String reason) {
    }

    public record RecitationReport(Long articleId, String title, String author, String dynasty, int totalChars,
                                   RecitationStats stats,
                                   List<RecitationError> errorSentences,
                                   List<RecitationSuggestion> suggestions) {
    }

    /* ============ 薄弱分析（教师） ============ */

    public record WeakWord(int rank, String word, Long unitId, String unitName,
                           int errorCount, int errorRate, String trend, String lastWrongAt) {
    }

    public record ErrorSentence(int rank, String sentence, String source, Long articleId,
                                int errorCount, int errorRate, String lastWrongAt) {
    }

    public record HighFreqWrong(int rank, String stem, Long unitId, String unitName,
                                int wrongCount, int wrongRate, String lastWrongAt) {
    }

    public record WeakAnalysis(List<WeakWord> weakWords,
                               List<ErrorSentence> errorSentences,
                               List<HighFreqWrong> highFreqWrong) {
    }

    /* ============ 班级看板（教师） ============ */

    /** 近 7 日每日作答量 */
    public record DailyCount(String date, long attempts) {
    }

    /** 单个班级看板概览 */
    public record ClassOverview(Long classId, String className, String classCode, String status,
                                int studentCount, int activeCount, int avgAccuracy, long totalAttempts,
                                List<DailyCount> daily) {
    }

    /* ============ 学生详情（教师） ============ */

    public record StudentProgress(int vocabMastered, int vocabTotal,
                                  int reciteCompleted, int reciteTotal,
                                  int accuracy, int wrongCount, int streakDays) {
    }

    public record StudentTrajectory(long id, String time, String action, String detail) {
    }

    public record StudentWrong(long id, String stem, String myAnswer, String correctAnswer,
                               int wrongCount, String time) {
    }

    public record StudentDetail(Long studentId, String name, String studentNumber, String className, Long classId,
                                StudentProgress progress,
                                List<StudentTrajectory> trajectory,
                                List<StudentWrong> wrongQuestions) {
    }
}