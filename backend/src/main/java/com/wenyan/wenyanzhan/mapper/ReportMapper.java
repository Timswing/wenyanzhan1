package com.wenyan.wenyanzhan.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

/**
 * 统计报表聚合检索（原生 SQL）。
 * 返回 List<Map> 行结构，由服务层组装为前端同构 DTO。
 * 注意：practice_attempts 无 user_id 列，作答归属需 join practice_sessions。
 */
@Mapper
public interface ReportMapper {

    /** 学生累计刷题数 + 平均正确率(0-100) + 累计练习分钟 */
    @Select("""
            SELECT COUNT(*) AS total,
                   ROUND(COALESCE(AVG(pa.is_correct) * 100, 0)) AS accuracy,
                   ROUND(COALESCE(SUM(pa.duration_ms), 0) / 60000) AS minutes
            FROM practice_attempts pa
            JOIN practice_sessions ps ON ps.id = pa.session_id
            WHERE ps.user_id = #{userId} AND ps.mode < 5
            """)
    Map<String, Object> practiceOverview(@Param("userId") Long userId);

    /** 按题型聚合作答正确率 */
    @Select("""
            SELECT q.question_type AS label,
                   COUNT(*) AS cnt,
                   ROUND(COALESCE(AVG(pa.is_correct) * 100, 0)) AS acc
            FROM practice_attempts pa
            JOIN practice_sessions ps ON ps.id = pa.session_id
            JOIN questions q ON q.id = pa.question_id
            WHERE ps.user_id = #{userId} AND ps.mode < 5
            GROUP BY q.question_type
            """)
    List<Map<String, Object>> accuracyByType(@Param("userId") Long userId);

    /** 按知识点聚合作答正确率 */
    @Select("""
            SELECT COALESCE(kp.name, '未分类') AS label,
                   COUNT(*) AS cnt,
                   ROUND(COALESCE(AVG(pa.is_correct) * 100, 0)) AS acc
            FROM practice_attempts pa
            JOIN practice_sessions ps ON ps.id = pa.session_id
            JOIN questions q ON q.id = pa.question_id
            LEFT JOIN knowledge_points kp ON kp.id = q.knowledge_point_id
            WHERE ps.user_id = #{userId} AND ps.mode < 5
            GROUP BY kp.name
            """)
    List<Map<String, Object>> accuracyByKnowledge(@Param("userId") Long userId);

    /** 按篇目聚合作答正确率 */
    @Select("""
            SELECT COALESCE(a.title, '未关联篇目') AS label,
                   COUNT(*) AS cnt,
                   ROUND(COALESCE(AVG(pa.is_correct) * 100, 0)) AS acc
            FROM practice_attempts pa
            JOIN practice_sessions ps ON ps.id = pa.session_id
            JOIN questions q ON q.id = pa.question_id
            LEFT JOIN articles a ON a.id = q.article_id
            WHERE ps.user_id = #{userId} AND ps.mode < 5
            GROUP BY a.title
            """)
    List<Map<String, Object>> accuracyByArticle(@Param("userId") Long userId);

    /** 按作答日期统计正确/总数（用于按时间规整 + 连续天数） */
    @Select("""
            SELECT DATE(pa.created_at) AS day, COUNT(*) AS cnt, SUM(pa.is_correct) AS correct
            FROM practice_attempts pa
            JOIN practice_sessions ps ON ps.id = pa.session_id
            WHERE ps.user_id = #{userId} AND ps.mode < 5
            GROUP BY DATE(pa.created_at)
            ORDER BY day
            """)
    List<Map<String, Object>> attemptsByDate(@Param("userId") Long userId);

    /* ============ 教师 · 班级聚合 ============ */

    /** 薄弱词排行：跨班内学生汇总 user_word_progress 中 is_weak=1 的词条 */
    @Select("""
            SELECT w.id AS word_id, w.word, w.unit_id, u.name AS unit_name,
                   ROUND(AVG(100 - uwp.mastery)) AS error_rate,
                   COUNT(uwp.id) AS cnt,
                   MAX(uwp.last_learned_at) AS last_wrong_at
            FROM user_word_progress uwp
            JOIN words w ON w.id = uwp.word_id
            LEFT JOIN units u ON u.id = w.unit_id
            JOIN class_members cm ON cm.user_id = uwp.user_id
            WHERE cm.class_id = #{classId} AND cm.active_flag = 1 AND uwp.is_weak = 1
            GROUP BY w.id, w.word, w.unit_id, u.name
            ORDER BY error_rate DESC
            LIMIT #{limit}
            """)
    List<Map<String, Object>> weakWordsByClass(@Param("classId") Long classId, @Param("limit") int limit);

    /** 高频错题排行：班内学生 + 题目维度汇总错题 */
    @Select("""
            SELECT q.id AS question_id, q.stem, q.unit_id, u.name AS unit_name,
                   SUM(wq.wrong_count) AS wrong_count,
                   MAX(wq.last_wrong_at) AS last_wrong_at,
                   (SELECT COUNT(*)
                    FROM practice_attempts pa2
                    JOIN practice_sessions ps2 ON ps2.id = pa2.session_id
                    JOIN class_members cm2 ON cm2.user_id = ps2.user_id
                        AND cm2.class_id = #{classId} AND cm2.active_flag = 1
                    WHERE pa2.question_id = q.id AND ps2.mode < 5) AS attempts
            FROM wrong_questions wq
            JOIN questions q ON q.id = wq.question_id
            JOIN class_members cm ON cm.user_id = wq.user_id
            LEFT JOIN units u ON u.id = q.unit_id
            WHERE cm.class_id = #{classId} AND cm.active_flag = 1
            GROUP BY q.id, q.stem, q.unit_id, u.name
            ORDER BY wrong_count DESC
            LIMIT #{limit}
            """)
    List<Map<String, Object>> highFreqWrongByClass(@Param("classId") Long classId, @Param("limit") int limit);

    /** 易错句排行：班内学生背诵挖空作答按句子聚合 */
    @Select("""
            SELECT ra.sentence_id AS id, s.original_text AS sentence,
                   a.id AS article_id, a.title,
                   COUNT(*) AS err_cnt,
                   ROUND(100 * SUM(CASE WHEN ra.is_correct = 0 THEN 1 ELSE 0 END) / COUNT(*)) AS err_rate,
                   MAX(ra.created_at) AS last_wrong_at
            FROM recitation_attempts ra
            JOIN article_sentences s ON s.id = ra.sentence_id
            JOIN articles a ON a.id = s.article_id
            JOIN practice_sessions ps ON ps.id = ra.session_id
            JOIN class_members cm ON cm.user_id = ps.user_id
            WHERE cm.class_id = #{classId} AND cm.active_flag = 1
            GROUP BY ra.sentence_id, s.original_text, a.id, a.title
            ORDER BY err_cnt DESC
            LIMIT #{limit}
            """)
    List<Map<String, Object>> errorSentencesByClass(@Param("classId") Long classId, @Param("limit") int limit);

    /* ============ 教师 · 学生详情 ============ */

    /** 学生错题列表（含题干/标准答案/我的作答） */
    @Select("""
            SELECT wq.question_id AS id, q.stem,
                   q.answer AS correct_answer,
                   SUM(wq.wrong_count) AS wrong_count,
                   MAX(wq.last_wrong_at) AS time
            FROM wrong_questions wq
            JOIN questions q ON q.id = wq.question_id
            WHERE wq.user_id = #{userId}
            GROUP BY wq.question_id, q.stem, q.answer
            ORDER BY time DESC
            LIMIT #{limit}
            """)
    List<Map<String, Object>> studentWrong(@Param("userId") Long userId, @Param("limit") int limit);

    /** 学生学习轨迹：learning_events 倒序 */
    @Select("""
            SELECT id, event_type, object_type, object_id, payload, created_at
            FROM learning_events
            WHERE user_id = #{userId}
            ORDER BY created_at DESC
            LIMIT #{limit}
            """)
    List<Map<String, Object>> trajectory(@Param("userId") Long userId, @Param("limit") int limit);

    /** 学生词汇掌握统计 */
    @Select("""
            SELECT COUNT(*) AS vocab_total,
                   COALESCE(SUM(mastery >= 80), 0) AS vocab_mastered
            FROM user_word_progress
            WHERE user_id = #{userId}
            """)
    Map<String, Object> vocabularyStats(@Param("userId") Long userId);

    /** 学生错题总数 */
    @Select("""
            SELECT COUNT(*) AS cnt
            FROM wrong_questions
            WHERE user_id = #{userId}
            """)
    int countWrongByUser(@Param("userId") Long userId);

    /* ============ 学生 · 背诵报告 ============ */

    /** 篇目正文字数（段落原文求和） */
    @Select("""
            SELECT COALESCE(SUM(CHAR_LENGTH(original_text)), 0) AS chars
            FROM article_sentences
            WHERE article_id = #{articleId}
            """)
    Map<String, Object> articleCharCount(@Param("articleId") Long articleId);

    /** 学生某篇目挖空作答汇总：总数/答对数/用时分钟/会话数 */
    @Select("""
            SELECT COUNT(*) AS total,
                   SUM(ra.is_correct) AS correct,
                   ROUND(COALESCE(SUM(ra.duration_ms), 0) / 60000) AS minutes,
                   COUNT(DISTINCT ps.id) AS sessions
            FROM recitation_attempts ra
            JOIN article_sentences s ON s.id = ra.sentence_id
            JOIN practice_sessions ps ON ps.id = ra.session_id
            WHERE ps.user_id = #{userId} AND s.article_id = #{articleId}
            """)
    Map<String, Object> recitationStats(@Param("userId") Long userId, @Param("articleId") Long articleId);

    /** 学生某篇目易错句（答错作答按句子聚合） */
    @Select("""
            SELECT ra.sentence_id AS id, s.original_text AS sentence,
                   MAX(ra.answer) AS error_blank,
                   (SELECT cr.answer FROM article_cloze_rules cr
                    WHERE cr.sentence_id = ra.sentence_id ORDER BY cr.id LIMIT 1) AS correct_answer,
                   COUNT(*) AS error_count,
                   MAX(ra.created_at) AS last_wrong_at
            FROM recitation_attempts ra
            JOIN article_sentences s ON s.id = ra.sentence_id
            JOIN practice_sessions ps ON ps.id = ra.session_id
            WHERE ps.user_id = #{userId} AND s.article_id = #{articleId} AND ra.is_correct = 0
            GROUP BY ra.sentence_id, s.original_text
            ORDER BY error_count DESC
            LIMIT #{limit}
            """)
    List<Map<String, Object>> errorSentencesForUser(@Param("userId") Long userId,
                                                    @Param("articleId") Long articleId,
                                                    @Param("limit") int limit);

    /** 班级看板统计：在籍学生数 / 近7日活跃学生数 / 累计作答数 / 累计答对数 */
    @Select("""
            SELECT
              (SELECT COUNT(*) FROM class_members
                WHERE class_id = #{classId} AND left_at IS NULL) AS student_count,
              (SELECT COUNT(DISTINCT ps.user_id)
                 FROM practice_sessions ps
                 JOIN practice_attempts pa ON pa.session_id = ps.id
                 JOIN class_members cm ON cm.user_id = ps.user_id
                      AND cm.class_id = #{classId} AND cm.left_at IS NULL
                WHERE pa.created_at >= DATE_SUB(NOW(), INTERVAL 7 DAY) AND ps.mode < 5) AS active_count,
              (SELECT COUNT(*) FROM practice_attempts pa
                 JOIN practice_sessions ps ON ps.id = pa.session_id AND ps.mode < 5
                 JOIN class_members cm ON cm.user_id = ps.user_id
                      AND cm.class_id = #{classId} AND cm.left_at IS NULL) AS total_attempts,
              (SELECT COALESCE(SUM(pa.is_correct), 0) FROM practice_attempts pa
                 JOIN practice_sessions ps ON ps.id = pa.session_id AND ps.mode < 5
                 JOIN class_members cm ON cm.user_id = ps.user_id
                      AND cm.class_id = #{classId} AND cm.left_at IS NULL) AS correct
            """)
    Map<String, Object> classOverviewStats(@Param("classId") Long classId);

    /** 班级近 7 日每日作答量 */
    @Select("""
            SELECT DATE(pa.created_at) AS day, COUNT(*) AS cnt
            FROM practice_attempts pa
            JOIN practice_sessions ps ON ps.id = pa.session_id
            JOIN class_members cm ON cm.user_id = ps.user_id
                 AND cm.class_id = #{classId} AND cm.left_at IS NULL
            WHERE pa.created_at >= DATE_SUB(CURDATE(), INTERVAL 6 DAY) AND ps.mode < 5
            GROUP BY DATE(pa.created_at)
            ORDER BY day
            """)
    List<Map<String, Object>> classDailyAttempts(@Param("classId") Long classId);
}