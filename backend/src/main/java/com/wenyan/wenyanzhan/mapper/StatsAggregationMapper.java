package com.wenyan.wenyanzhan.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Mapper
public interface StatsAggregationMapper {

    @Select("""
        <script>
        SELECT c.id AS class_id,
               c.name AS class_name,
               COUNT(pa.id) AS question_count,
               COALESCE(ROUND(100.0 * SUM(pa.is_correct) / NULLIF(COUNT(pa.id), 0), 2), 0) AS correct_rate,
               COALESCE(ROUND(SUM(COALESCE(pa.duration_ms, 0)) / 60000.0 /
                   NULLIF(COUNT(DISTINCT CASE WHEN pa.id IS NOT NULL THEN ps.user_id END), 0), 2), 0)
                   AS avg_minutes
        FROM classes c
        LEFT JOIN class_members cm ON cm.class_id = c.id AND cm.left_at IS NULL
        LEFT JOIN practice_sessions ps ON ps.user_id = cm.user_id
        LEFT JOIN practice_attempts pa ON pa.session_id = ps.id
             AND pa.created_at &gt;= #{startAt} AND pa.created_at &lt; #{endAt}
        GROUP BY c.id, c.name
        ORDER BY c.id
        </script>
        """)
    List<Map<String, Object>> selectClassDailyMetrics(
            @Param("startAt") LocalDateTime startAt,
            @Param("endAt") LocalDateTime endAt);

    @Select("""
        SELECT uwp.word_id AS word_id,
               w.word AS word,
               COUNT(*) AS weak_user_count,
               ROUND(AVG(uwp.mastery), 2) AS avg_mastery
        FROM user_word_progress uwp
        LEFT JOIN words w ON w.id = uwp.word_id
        WHERE uwp.is_weak = 1
        GROUP BY uwp.word_id, w.word
        ORDER BY weak_user_count DESC, uwp.word_id ASC
        LIMIT 20
        """)
    List<Map<String, Object>> selectWeakWordsTop20();
}
