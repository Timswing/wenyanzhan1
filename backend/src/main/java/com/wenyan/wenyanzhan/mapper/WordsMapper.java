package com.wenyan.wenyanzhan.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.wenyan.wenyanzhan.entity.Words;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface WordsMapper extends BaseMapper<Words> {

    @Select("""
            <script>
            SELECT * FROM words
            <where>
                <if test="wordType != null">AND word_type = #{wordType}</if>
                <if test="unitId != null">AND unit_id = #{unitId}</if>
                <if test="status != null">AND status = #{status}</if>
                <if test="keyword != null and keyword != ''">AND word LIKE CONCAT('%', #{keyword}, '%')</if>
            </where>
            ORDER BY id DESC
            </script>
            """)
    IPage<Words> selectPageWithCondition(Page<Words> page,
                                         @Param("wordType") Integer wordType,
                                         @Param("unitId") Long unitId,
                                         @Param("status") Integer status,
                                         @Param("keyword") String keyword);

    @Select("""
            <script>
            SELECT * FROM words WHERE id IN
            <foreach collection="ids" item="id" open="(" separator="," close=")">
                #{id}
            </foreach>
            </script>
            """)
    List<Words> selectByIds(@Param("ids") List<Long> ids);

    @Select("SELECT * FROM words WHERE word_type = #{wordType} AND status = 1")
    List<Words> selectByWordType(@Param("wordType") Integer wordType);

    @Select("SELECT * FROM words WHERE unit_id = #{unitId} AND status = 1")
    List<Words> selectByUnitId(@Param("unitId") Long unitId);

    @Select("SELECT COUNT(*) FROM words WHERE unit_id = #{unitId} AND status != 2")
    int countByUnitId(@Param("unitId") Long unitId);

    @Select("SELECT COUNT(*) FROM words WHERE status = 1")
    int countPublished();

    @Update("UPDATE words SET status = 2 WHERE id = #{id}")
    int softDeleteById(@Param("id") Long id);

    @Update("""
            <script>
            UPDATE words SET status = 2 WHERE id IN
            <foreach collection="ids" item="id" open="(" separator="," close=")">
                #{id}
            </foreach>
            </script>
            """)
    int softDeleteByIds(@Param("ids") List<Long> ids);
}
