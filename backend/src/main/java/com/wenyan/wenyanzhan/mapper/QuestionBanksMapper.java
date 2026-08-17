package com.wenyan.wenyanzhan.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.wenyan.wenyanzhan.entity.QuestionBanks;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface QuestionBanksMapper extends BaseMapper<QuestionBanks> {

    @Select("""
        <script>
        SELECT * FROM question_banks
        <where>
            <if test="bankType != null">AND bank_type = #{bankType}</if>
            <if test="unitId != null">AND unit_id = #{unitId}</if>
            <if test="status != null">AND status = #{status}</if>
        </where>
        ORDER BY id DESC
        </script>
        """)
    IPage<QuestionBanks> selectPageWithCondition(Page<QuestionBanks> page,
                                                  @Param("bankType") Integer bankType,
                                                  @Param("unitId") Long unitId,
                                                  @Param("status") Integer status);

    @Select("""
        <script>
        SELECT * FROM question_banks WHERE id IN
        <foreach collection="ids" item="id" open="(" separator="," close=")">
            #{id}
        </foreach>
        </script>
        """)
    List<QuestionBanks> selectByIds(@Param("ids") List<Long> ids);

    @Select("SELECT * FROM question_banks WHERE unit_id = #{unitId} AND status = 1")
    List<QuestionBanks> selectByUnitId(@Param("unitId") Long unitId);

    @Select("SELECT * FROM question_banks WHERE bank_type = #{bankType} AND status = 1")
    List<QuestionBanks> selectByBankType(@Param("bankType") Integer bankType);

    @Select("SELECT COUNT(*) FROM question_banks WHERE unit_id = #{unitId} AND status != 2")
    int countByUnitId(@Param("unitId") Long unitId);

    @Update("UPDATE question_banks SET status = 2 WHERE id = #{id}")
    int softDeleteById(@Param("id") Long id);

    @Update("""
        <script>
        UPDATE question_banks SET status = 2 WHERE id IN
        <foreach collection="ids" item="id" open="(" separator="," close=")">
            #{id}
        </foreach>
        </script>
        """)
    int softDeleteByIds(@Param("ids") List<Long> ids);
}
