package com.wenyan.wenyanzhan.service;

import com.wenyan.wenyanzhan.dto.response.ReportDtos;

/**
 * 统计报表聚合服务
 */
public interface ReportService {

    /**
     * 学生训练报告（总览 + 四维度对比）
     */
    ReportDtos.PracticeReport practiceReport(Long userId);

    /**
     * 学生背诵报告（篇目信息 + 核心统计 + 易错句 + 复习建议）
     */
    ReportDtos.RecitationReport recitationReport(Long userId, Long articleId);

    /**
     * 教师 · 班级薄弱分析（薄弱词 / 易错句 / 高频错题）
     */
    ReportDtos.WeakAnalysis weakAnalysis(Long classId, Long operatorId, Integer operatorRole);

    /**
     * 教师 · 班级学生详情
     */
    ReportDtos.StudentDetail studentDetail(Long classId, Long studentId, Long operatorId, Integer operatorRole);

    /**
     * 教师 · 学生详情（按学生解析其当前班级后再校验归属）
     */
    ReportDtos.StudentDetail studentDetailByStudent(Long studentId, Long operatorId, Integer operatorRole);

    /**
     * 教师 · 名下全部班级看板概览（学生数 / 近7日活跃 / 平均正确率 / 累计作答 / 近7日趋势）
     */
    java.util.List<ReportDtos.ClassOverview> classOverviews(Long operatorId, Integer operatorRole);
}