package com.wenyan.wenyanzhan.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.wenyan.wenyanzhan.entity.PracticeAttempts;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface PracticeAttemptsMapper extends BaseMapper<PracticeAttempts> {

    @Select("""
        <script>
        SELECT * FROM practice_attempts
        <where>
            <if test="sessionId != null">AND session_id = #{sessionId}</if>
            <if test="questionId != null">AND question_id = #{questionId}</if>
            <if test="isCorrect != null">AND is_correct = #{isCorrect}</if>
        </where>
        ORDER BY id DESC
        </script>
        """)
    IPage<PracticeAttempts> selectPageWithCondition(Page<PracticeAttempts> page,
                                                     @Param("sessionId") Long sessionId,
                                                     @Param("questionId") Long questionId,
                                                     @Param("isCorrect") Integer isCorrect);

    @Select("""
        <script>
        SELECT * FROM practice_attempts WHERE id IN
        <foreach collection="ids" item="id" open="(" separator="," close=")">
            #{id}
        </foreach>
        </script>
        """)
    List<PracticeAttempts> selectByIds(@Param("ids") List<Long> ids);

    @Select("SELECT * FROM practice_attempts WHERE session_id = #{sessionId}")
    List<PracticeAttempts> selectBySessionId(@Param("sessionId") Long sessionId);

    /**
     * 幂等查询：同一会话 + 快照行 + request_id 已作答
     */
    @Select("SELECT * FROM practice_attempts WHERE session_id = #{sessionId} AND session_item_id = #{sessionItemId} AND request_id = #{requestId} LIMIT 1")
    PracticeAttempts selectByIdem(@Param("sessionId") Long sessionId, @Param("sessionItemId") Long sessionItemId, @Param("requestId") String requestId);

    @Select("SELECT * FROM practice_attempts WHERE question_id = #{questionId}")
    List<PracticeAttempts> selectByQuestionId(@Param("questionId") Long questionId);

    /**
     * 统计会话总答题数
     */
    @Select("SELECT COUNT(*) FROM practice_attempts WHERE session_id = #{sessionId}")
    int countBySessionId(@Param("sessionId") Long sessionId);

    /**
     * 统计会话正确答题数
     */
    @Select("SELECT COUNT(*) FROM practice_attempts WHERE session_id = #{sessionId} AND is_correct = 1")
    int countCorrectBySessionId(@Param("sessionId") Long sessionId);

    /**
     * 删除会话下全部作答记录
     */
    @Delete("DELETE FROM practice_attempts WHERE session_id = #{sessionId}")
    int deleteBySessionId(@Param("sessionId") Long sessionId);

    /**
     * 批量插入作答记录
     */
    @Insert("""
        <script>
        INSERT INTO practice_attempts (session_id, session_item_id, question_id, user_answer, is_correct, duration_ms, feedback_at, request_id, created_at) VALUES
        <foreach collection="list" item="item" separator=",">(#{item.sessionId}, #{item.sessionItemId}, #{item.questionId}, #{item.userAnswer}, #{item.isCorrect}, #{item.durationMs}, #{item.feedbackAt}, #{item.requestId}, #{item.createdAt})</foreach>
        </script>
        """)
    int insertBatch(@Param("list") List<PracticeAttempts> list);
}
