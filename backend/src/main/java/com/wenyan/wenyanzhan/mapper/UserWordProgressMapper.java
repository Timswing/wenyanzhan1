package com.wenyan.wenyanzhan.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.wenyan.wenyanzhan.entity.UserWordProgress;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface UserWordProgressMapper extends BaseMapper<UserWordProgress> {

    @Select("""
        <script>
        SELECT * FROM user_word_progress
        <where>
            <if test="userId != null">AND user_id = #{userId}</if>
            <if test="isWeak != null">AND is_weak = #{isWeak}</if>
            <if test="status != null">AND status = #{status}</if>
        </where>
        ORDER BY id DESC
        </script>
        """)
    IPage<UserWordProgress> selectPageWithCondition(Page<UserWordProgress> page,
                                                     @Param("userId") Long userId,
                                                     @Param("isWeak") Integer isWeak,
                                                     @Param("status") Integer status);

    @Select("""
        <script>
        SELECT * FROM user_word_progress WHERE id IN
        <foreach collection="ids" item="id" open="(" separator="," close=")">
            #{id}
        </foreach>
        </script>
        """)
    List<UserWordProgress> selectByIds(@Param("ids") List<Long> ids);

    @Select("SELECT * FROM user_word_progress WHERE user_id = #{userId}")
    List<UserWordProgress> selectByUserId(@Param("userId") Long userId);

    @Select("SELECT * FROM user_word_progress WHERE user_id = #{userId} AND is_weak = 1")
    List<UserWordProgress> selectWeakByUserId(@Param("userId") Long userId);

    /**
     * 查询单条进度（upsert 判断用）
     */
    @Select("SELECT * FROM user_word_progress WHERE user_id = #{userId} AND word_id = #{wordId}")
    UserWordProgress selectByUserIdAndWordId(@Param("userId") Long userId, @Param("wordId") Long wordId);

    /**
     * 查询到期需复习的词条（next_review_at <= 指定时间 且 status=1 进行中）
     */
    @Select("""
        <script>
        SELECT * FROM user_word_progress WHERE user_id = #{userId} AND status = 1 AND next_review_at &lt;= #{beforeTime} ORDER BY next_review_at ASC
        </script>
        """)
    List<UserWordProgress> selectDueReviewByUserId(@Param("userId") Long userId,
                                                    @Param("beforeTime") LocalDateTime beforeTime);

    /**
     * 统计用户已掌握词条数（status=2）
     */
    @Select("SELECT COUNT(*) FROM user_word_progress WHERE user_id = #{userId} AND status = 2")
    int countMasteredByUserId(@Param("userId") Long userId);

    @Select("SELECT COUNT(*) FROM user_word_progress WHERE user_id = #{userId} AND mastery >= #{threshold}")
    int countByUserIdAndMasteryAtLeast(@Param("userId") Long userId,
                                       @Param("threshold") Integer threshold);

    @Select("SELECT DISTINCT user_id FROM user_word_progress " +
            "WHERE status = 1 AND next_review_at IS NOT NULL AND next_review_at &lt;= #{beforeTime}")
    List<Long> selectDistinctDueUserIds(@Param("beforeTime") LocalDateTime beforeTime);

    /**
     * 统计用户词条进度总数
     */
    @Select("SELECT COUNT(*) FROM user_word_progress WHERE user_id = #{userId}")
    int countByUserId(@Param("userId") Long userId);

    /**
     * 单条更新掌握度、复习间隔与薄弱状态。
     */
    @Update("UPDATE user_word_progress SET mastery = #{mastery}, is_weak = #{isWeak}, " +
            "error_count = #{errorCount}, streak = #{streak}, " +
            "last_learned_at = #{lastLearnedAt}, next_review_at = #{nextReviewAt}, " +
            "review_interval_days = #{reviewIntervalDays}, status = #{status}, updated_at = #{lastLearnedAt} " +
            "WHERE user_id = #{userId} AND word_id = #{wordId}")
    int updateProgress(@Param("userId") Long userId, @Param("wordId") Long wordId,
                       @Param("mastery") Integer mastery, @Param("isWeak") Integer isWeak,
                       @Param("errorCount") Integer errorCount, @Param("streak") Integer streak,
                       @Param("lastLearnedAt") LocalDateTime lastLearnedAt,
                       @Param("nextReviewAt") LocalDateTime nextReviewAt,
                       @Param("reviewIntervalDays") Integer reviewIntervalDays,
                       @Param("status") Integer status);

    /**
     * 仅增加学习次数并刷新最后学习时间（不改变掌握度、间隔等）——用于"标记已学"接口
     */
    @Update("UPDATE user_word_progress SET learn_count = learn_count + 1, " +
            "last_learned_at = #{now}, updated_at = #{now} " +
            "WHERE user_id = #{userId} AND word_id = #{wordId}")
    int incrementLearnCount(@Param("userId") Long userId, @Param("wordId") Long wordId,
                            @Param("now") LocalDateTime now);

    /**
     * 根据用户ID删除全部进度（用户注销时用）
     */
    @Delete("DELETE FROM user_word_progress WHERE user_id = #{userId}")
    int deleteByUserId(@Param("userId") Long userId);

    /**
     * 根据词条ID删除全部进度（词条删除时清理）
     */
    @Delete("DELETE FROM user_word_progress WHERE word_id = #{wordId}")
    int deleteByWordId(@Param("wordId") Long wordId);
}
