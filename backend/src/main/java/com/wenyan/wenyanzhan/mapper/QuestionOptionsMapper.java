package com.wenyan.wenyanzhan.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.wenyan.wenyanzhan.entity.QuestionOptions;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface QuestionOptionsMapper extends BaseMapper<QuestionOptions> {

    @Select("""
        <script>
        SELECT * FROM question_options
        <where>
            <if test="questionId != null">AND question_id = #{questionId}</if>
            <if test="isCorrect != null">AND is_correct = #{isCorrect}</if>
        </where>
        ORDER BY sequence ASC
        </script>
        """)
    IPage<QuestionOptions> selectPageWithCondition(Page<QuestionOptions> page,
                                                   @Param("questionId") Long questionId,
                                                   @Param("isCorrect") Integer isCorrect);

    @Select("""
        <script>
        SELECT * FROM question_options WHERE id IN
        <foreach collection="ids" item="id" open="(" separator="," close=")">
            #{id}
        </foreach>
        </script>
        """)
    List<QuestionOptions> selectByIds(@Param("ids") List<Long> ids);

    @Select("SELECT * FROM question_options WHERE question_id = #{questionId}")
    List<QuestionOptions> selectByQuestionId(@Param("questionId") Long questionId);

    @Select("SELECT * FROM question_options WHERE question_id = #{questionId} ORDER BY sequence ASC")
    List<QuestionOptions> selectByQuestionIdOrderBySequence(@Param("questionId") Long questionId);

    /**
     * 根据题目ID删除全部选项（重建选项时用）
     */
    @Delete("DELETE FROM question_options WHERE question_id = #{questionId}")
    int deleteByQuestionId(@Param("questionId") Long questionId);

    @Select("SELECT COUNT(*) FROM question_options WHERE question_id = #{questionId}")
    int countByQuestionId(@Param("questionId") Long questionId);

    @Insert("""
        <script>
        INSERT INTO question_options (question_id, sequence, option_text, is_correct, content_version, created_at) VALUES
        <foreach collection="list" item="item" separator=",">(#{item.questionId}, #{item.sequence}, #{item.optionText}, #{item.isCorrect}, #{item.contentVersion}, #{item.createdAt})</foreach>
        </script>
        """)
    int insertBatch(@Param("list") List<QuestionOptions> list);
}
