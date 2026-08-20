package com.wenyan.wenyanzhan.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.wenyan.wenyanzhan.entity.LearningEvents;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface LearningEventsMapper extends BaseMapper<LearningEvents> {

    /**
     * 按 request_id 查询事件（幂等查重用）
     * 注意：分区表索引为 (request_id, created_at)，此查询走索引前缀，跨分区扫描但可命中索引
     */
    @Select("SELECT * FROM learning_events WHERE request_id = #{requestId} LIMIT 1")
    LearningEvents selectByRequestId(@Param("requestId") String requestId);

    @Select("""
        <script>
        SELECT COUNT(DISTINCT object_id) FROM learning_events
        WHERE user_id = #{userId} AND event_type = 'word_learn'
          AND created_at &gt;= #{startAt} AND created_at &lt; #{endAt}
        </script>
        """)
    int countDistinctLearnedWords(@Param("userId") Long userId,
                                  @Param("startAt") LocalDateTime startAt,
                                  @Param("endAt") LocalDateTime endAt);

    @Select("""
        <script>
        SELECT DATE(created_at) AS active_date FROM learning_events
        WHERE user_id = #{userId} AND created_at &gt;= #{startAt}
        GROUP BY DATE(created_at)
        ORDER BY active_date DESC
        </script>
        """)
    List<LocalDate> selectActiveDates(@Param("userId") Long userId,
                                      @Param("startAt") LocalDateTime startAt);
}
