package com.wenyan.wenyanzhan.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

/**
 * 教师端数据导出聚合 SQL。
 * 归属安全：classId 非空则仅导该班级；classId 为空则限定为 operatorId 名下的全部班级，
 * 防止越权导出其他教师班级。left_at IS NULL 仅统计在籍学生。
 */
@Mapper
public interface ExportMapper {

    /** 班级成绩：每位在籍学生的作答数 / 正确率 / 练习分钟 / 词汇掌握数 */
    @Select("""
            SELECT u.student_number, u.student_name,
                   (SELECT COUNT(*) FROM practice_sessions ps WHERE ps.user_id = u.id) AS sessions,
                   (SELECT COUNT(*) FROM practice_attempts pa
                      JOIN practice_sessions ps2 ON ps2.id = pa.session_id
                     WHERE ps2.user_id = u.id) AS attempts,
                   (SELECT ROUND(COALESCE(AVG(pa.is_correct) * 100, 0))
                      FROM practice_attempts pa
                      JOIN practice_sessions ps3 ON ps3.id = pa.session_id
                     WHERE ps3.user_id = u.id) AS accuracy,
                   (SELECT ROUND(COALESCE(SUM(pa.duration_ms), 0) / 60000)
                      FROM practice_attempts pa
                      JOIN practice_sessions ps4 ON ps4.id = pa.session_id
                     WHERE ps4.user_id = u.id) AS minutes,
                   (SELECT COUNT(*) FROM user_word_progress uwp WHERE uwp.user_id = u.id AND uwp.mastery >= 80) AS vocab_mastered
            FROM class_members cm
            JOIN users u ON u.id = cm.user_id
            JOIN classes c ON c.id = cm.class_id
            WHERE cm.left_at IS NULL
              AND (#{classId} IS NULL OR cm.class_id = #{classId})
              AND (#{classId} IS NOT NULL OR c.teacher_id = #{operatorId})
            ORDER BY u.student_number
            """)
    List<Map<String, Object>> gradeByClass(@Param("classId") Long classId, @Param("operatorId") Long operatorId);

    /** 错题汇总：每位学生逐题错题明细 */
    @Select("""
            SELECT u.student_number, u.student_name, q.stem, q.answer AS correct_answer,
                   wq.wrong_count, DATE_FORMAT(wq.last_wrong_at, '%Y-%m-%d %H:%i') AS last_wrong_at
            FROM wrong_questions wq
            JOIN users u ON u.id = wq.user_id
            JOIN questions q ON q.id = wq.question_id
            JOIN class_members cm ON cm.user_id = wq.user_id
            LEFT JOIN classes c ON c.id = cm.class_id
            WHERE cm.left_at IS NULL
              AND (#{classId} IS NULL OR cm.class_id = #{classId})
              AND (#{classId} IS NOT NULL OR c.teacher_id = #{operatorId})
            ORDER BY u.student_number, wq.wrong_count DESC
            """)
    List<Map<String, Object>> wrongByClass(@Param("classId") Long classId, @Param("operatorId") Long operatorId);

    /**
     * 错题(做题)分析：按题目聚合，展示每题的作答/答错人次、错误率与答错学生名单。
     * 供老师定位"哪些题目错误率最高、都有哪些人错"。
     */
    @Select("""
            SELECT q.stem AS stem,
                   q.question_type AS question_type,
                   COUNT(DISTINCT pa.id) AS total_attempts,
                   COALESCE(SUM(CASE WHEN pa.is_correct = 0 THEN 1 ELSE 0 END), 0) AS wrong_attempts,
                   ROUND(COALESCE(SUM(CASE WHEN pa.is_correct = 0 THEN 1 ELSE 0 END), 0)
                           / COUNT(DISTINCT pa.id) * 100) AS error_rate,
                   MAX(DATE_FORMAT(pa.created_at, '%Y-%m-%d %H:%i')) AS last_wrong_at,
                   (SELECT GROUP_CONCAT(DISTINCT uu.student_name SEPARATOR '；')
                      FROM practice_attempts pa2
                      JOIN practice_sessions ps2 ON ps2.id = pa2.session_id
                      JOIN users uu ON uu.id = ps2.user_id
                      JOIN class_members cm2 ON cm2.user_id = uu.id
                      LEFT JOIN classes cc ON cc.id = cm2.class_id
                     WHERE pa2.question_id = q.id
                       AND pa2.is_correct = 0
                       AND cm2.left_at IS NULL
                       AND (#{classId} IS NULL OR cm2.class_id = #{classId})
                       AND (#{classId} IS NOT NULL OR cc.teacher_id = #{operatorId})) AS wrong_names
            FROM practice_attempts pa
            JOIN practice_sessions ps ON ps.id = pa.session_id
            JOIN users u ON u.id = ps.user_id
            JOIN class_members cm ON cm.user_id = u.id
            LEFT JOIN classes c ON c.id = cm.class_id
            JOIN questions q ON q.id = pa.question_id
            WHERE cm.left_at IS NULL
              AND (#{classId} IS NULL OR cm.class_id = #{classId})
              AND (#{classId} IS NOT NULL OR c.teacher_id = #{operatorId})
            GROUP BY q.id, q.stem, q.question_type
            ORDER BY error_rate DESC, wrong_attempts DESC
            """)
    List<Map<String, Object>> wrongQuestionStats(@Param("classId") Long classId, @Param("operatorId") Long operatorId);

    /** 学习时长：每位在籍学生的会话数 / 累计练习分钟 / 首次与最近训练时间 */
    @Select("""
            SELECT u.student_number, u.student_name,
                   COUNT(DISTINCT ps.id) AS sessions,
                   ROUND(COALESCE(SUM(pa.duration_ms), 0) / 60000) AS minutes,
                   MIN(DATE_FORMAT(pa.created_at, '%Y-%m-%d')) AS first_day,
                   MAX(DATE_FORMAT(pa.created_at, '%Y-%m-%d')) AS last_day
            FROM class_members cm
            JOIN users u ON u.id = cm.user_id
            JOIN classes c ON c.id = cm.class_id
            LEFT JOIN practice_sessions ps ON ps.user_id = u.id
            LEFT JOIN practice_attempts pa ON pa.session_id = ps.id
            WHERE cm.left_at IS NULL
              AND (#{classId} IS NULL OR cm.class_id = #{classId})
              AND (#{classId} IS NOT NULL OR c.teacher_id = #{operatorId})
            GROUP BY u.id, u.student_number, u.student_name
            ORDER BY u.student_number
            """)
    List<Map<String, Object>> minutesByClass(@Param("classId") Long classId, @Param("operatorId") Long operatorId);

    /** 词汇掌握：每位在籍学生的词条总数 / 已掌握数 / 薄弱词数 / 累计答错 */
    @Select("""
            SELECT u.student_number, u.student_name,
                   COUNT(uwp.id) AS vocab_total,
                   COALESCE(SUM(CASE WHEN uwp.mastery >= 80 THEN 1 ELSE 0 END), 0) AS vocab_mastered,
                   COALESCE(SUM(uwp.is_weak), 0) AS vocab_weak,
                   COALESCE(SUM(uwp.learn_count), 0) AS total_learns
            FROM class_members cm
            JOIN users u ON u.id = cm.user_id
            JOIN classes c ON c.id = cm.class_id
            LEFT JOIN user_word_progress uwp ON uwp.user_id = u.id
            WHERE cm.left_at IS NULL
              AND (#{classId} IS NULL OR cm.class_id = #{classId})
              AND (#{classId} IS NOT NULL OR c.teacher_id = #{operatorId})
            GROUP BY u.id, u.student_number, u.student_name
            ORDER BY u.student_number
            """)
    List<Map<String, Object>> vocabByClass(@Param("classId") Long classId, @Param("operatorId") Long operatorId);
}