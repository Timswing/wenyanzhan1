package com.wenyan.wenyanzhan.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.wenyan.wenyanzhan.entity.Questions;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface QuestionsMapper extends BaseMapper<Questions> {

    @Select("""
        <script>
        SELECT * FROM questions
        <where>
            <if test="bankId != null">AND bank_id = #{bankId}</if>
            <if test="unitId != null">AND unit_id = #{unitId}</if>
            <if test="questionType != null and questionType != ''">AND question_type = #{questionType}</if>
            <if test="difficulty != null">AND difficulty = #{difficulty}</if>
            <if test="status != null">AND status = #{status}</if>
        </where>
        ORDER BY id DESC
        </script>
        """)
    IPage<Questions> selectPageWithCondition(Page<Questions> page, @Param("bankId") Long bankId,
                                             @Param("unitId") Long unitId,
                                             @Param("questionType") String questionType,
                                             @Param("difficulty") Integer difficulty,
                                             @Param("status") Integer status);

    @Select("""
        <script>
        SELECT * FROM questions WHERE id IN
        <foreach collection="ids" item="id" open="(" separator="," close=")">
            #{id}
        </foreach>
        </script>
        """)
    List<Questions> selectByIds(@Param("ids") List<Long> ids);

    @Select("SELECT * FROM questions WHERE bank_id = #{bankId} AND status = 1")
    List<Questions> selectByBankId(@Param("bankId") Long bankId);

    @Select("SELECT * FROM questions WHERE question_type = #{questionType} AND status = 1")
    List<Questions> selectByQuestionType(@Param("questionType") String questionType);

    @Select("SELECT * FROM questions WHERE bank_id = #{bankId} AND status = 1 ORDER BY difficulty ASC")
    List<Questions> selectByBankIdOrderByDifficulty(@Param("bankId") Long bankId);

    /**
     * 根据知识点查询题目
     */
    @Select("SELECT * FROM questions WHERE knowledge_point_id = #{knowledgePointId} AND status = 1")
    List<Questions> selectByKnowledgePointId(@Param("knowledgePointId") Long knowledgePointId);

    /**
     * 根据单元查询题目
     */
    @Select("SELECT * FROM questions WHERE unit_id = #{unitId} AND status = 1")
    List<Questions> selectByUnitId(@Param("unitId") Long unitId);

    @Select("SELECT COUNT(*) FROM questions WHERE bank_id = #{bankId} AND status != 2")
    int countByBankId(@Param("bankId") Long bankId);

    /**
     * 删除题库下全部题目（删除题库前清理用）
     */
    @Delete("DELETE FROM questions WHERE bank_id = #{bankId}")
    int deleteByBankId(@Param("bankId") Long bankId);

    @Update("UPDATE questions SET status = 2 WHERE id = #{id}")
    int softDeleteById(@Param("id") Long id);

    @Update("""
        <script>
        UPDATE questions SET status = 2 WHERE id IN
        <foreach collection="ids" item="id" open="(" separator="," close=")">
            #{id}
        </foreach>
        </script>
        """)
    int softDeleteByIds(@Param("ids") List<Long> ids);

    @Insert("""
        <script>
        INSERT INTO questions (bank_id, unit_id, article_id, knowledge_point_id, question_type, answer_type, stem, answer, answer_regex, answer_key, analysis, difficulty, status, content_version, request_id, created_at, updated_at) VALUES
        <foreach collection="list" item="item" separator=",">(#{item.bankId}, #{item.unitId}, #{item.articleId}, #{item.knowledgePointId}, #{item.questionType}, #{item.answerType}, #{item.stem}, #{item.answer}, #{item.answerRegex}, #{item.answerKey}, #{item.analysis}, #{item.difficulty}, #{item.status}, #{item.contentVersion}, #{item.requestId}, #{item.createdAt}, #{item.updatedAt})</foreach>
        </script>
        """)
    int insertBatch(@Param("list") List<Questions> list);
}
