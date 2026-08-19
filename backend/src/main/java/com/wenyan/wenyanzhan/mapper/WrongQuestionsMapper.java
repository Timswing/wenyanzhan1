package com.wenyan.wenyanzhan.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.wenyan.wenyanzhan.entity.WrongQuestions;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface WrongQuestionsMapper extends BaseMapper<WrongQuestions> {

    @Select("""
        <script>
        SELECT * FROM wrong_questions
        <where>
            <if test="userId != null">AND user_id = #{userId}</if>
            <if test="isConsolidated != null">AND is_consolidated = #{isConsolidated}</if>
        </where>
        ORDER BY last_wrong_at DESC
        </script>
        """)
    IPage<WrongQuestions> selectPageWithCondition(Page<WrongQuestions> page,
                                                  @Param("userId") Long userId,
                                                  @Param("isConsolidated") Integer isConsolidated);

    @Select("""
        <script>
        SELECT * FROM wrong_questions WHERE id IN
        <foreach collection="ids" item="id" open="(" separator="," close=")">
            #{id}
        </foreach>
        </script>
        """)
    List<WrongQuestions> selectByIds(@Param("ids") List<Long> ids);

    @Select("SELECT * FROM wrong_questions WHERE user_id = #{userId}")
    List<WrongQuestions> selectByUserId(@Param("userId") Long userId);

    @Select("SELECT * FROM wrong_questions WHERE user_id = #{userId} ORDER BY last_wrong_at DESC")
    List<WrongQuestions> selectByUserIdOrderByLastWrongAtDesc(@Param("userId") Long userId);

    /**
     * 查询单条错题记录（upsert 判断用）
     */
    @Select("SELECT * FROM wrong_questions WHERE user_id = #{userId} AND question_id = #{questionId}")
    WrongQuestions selectByUserIdAndQuestionId(@Param("userId") Long userId, @Param("questionId") Long questionId);

    /**
     * 错误次数+1 并更新最后错误时间（同时重置巩固期连对计数）
     */
    @Update("UPDATE wrong_questions SET wrong_count = wrong_count + 1, correct_count = 0, last_wrong_at = #{lastWrongAt}, is_consolidated = 0 WHERE user_id = #{userId} AND question_id = #{questionId}")
    int incrementWrongCount(@Param("userId") Long userId, @Param("questionId") Long questionId,
                            @Param("lastWrongAt") LocalDateTime lastWrongAt);

    /**
     * 巩固期连续答对次数+1（答对时调用，累计到阈值后由服务层置巩固）
     */
    @Update("UPDATE wrong_questions SET correct_count = correct_count + 1 WHERE user_id = #{userId} AND question_id = #{questionId}")
    int incrementCorrectCount(@Param("userId") Long userId, @Param("questionId") Long questionId);

    /**
     * 标记错题为已巩固/未巩固
     */
    @Update("UPDATE wrong_questions SET is_consolidated = #{isConsolidated} WHERE id = #{id}")
    int updateConsolidatedStatus(@Param("id") Long id, @Param("isConsolidated") Integer isConsolidated);

    @Select("SELECT COUNT(*) FROM wrong_questions WHERE user_id = #{userId}")
    int countByUserId(@Param("userId") Long userId);

    /**
     * 根据用户ID删除全部错题（用户注销时用）
     */
    @Delete("DELETE FROM wrong_questions WHERE user_id = #{userId}")
    int deleteByUserId(@Param("userId") Long userId);

    /**
     * 根据题目ID删除全部错题记录（题目删除时清理）
     */
    @Delete("DELETE FROM wrong_questions WHERE question_id = #{questionId}")
    int deleteByQuestionId(@Param("questionId") Long questionId);
}
